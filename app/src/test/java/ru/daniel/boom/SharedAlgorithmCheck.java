package ru.daniel.boom;

import ru.daniel.boom.model.*;
import ru.daniel.boom.service.*;
import java.nio.file.*;
import java.util.*;
import java.util.stream.Collectors;

/** Общие сценарии для Java и Python; можно запустить без Spring и JUnit. */
public final class SharedAlgorithmCheck {
    private static final GameEngine ENGINE = new GameEngine(new RandomCharacterAssigner(), new Random(1));

    public static int verify(Path file) throws Exception {
        var lines = Files.readAllLines(file);
        int passed = 0;
        for (String line : lines.subList(1, lines.size())) {
            if (line.isBlank()) continue;
            String[] row = line.split("\t", -1);
            String actual = evaluate(row);
            if (!row[6].equals(actual))
                throw new AssertionError(row[0] + ": expected " + row[6] + ", got " + actual);
            passed++;
            System.out.println(row[0] + "\t" + actual);
        }
        return passed;
    }

    private static String evaluate(String[] row) {
        String operation = row[1];
        int[] health = Arrays.stream(row[2].split(",")).mapToInt(Integer::parseInt).toArray();
        int seat = Integer.parseInt(row[3]), a = Integer.parseInt(row[4]), b = Integer.parseInt(row[5]);
        var players = new ArrayList<Player>();
        for (int i = 0; i < health.length; i++) {
            var character = new GameCharacter(operation.equals("RONIN") && i == seat ? "ronin" : "other" + i, "Player " + i, "#aaa");
            players.add(new Player(i, "Player " + i, character, health[i], null));
        }
        int fate = operation.equals("FATE") ? a : 3;
        var state = new GameState("test", "", "", fate, seat, -1, false, players);
        return switch (operation) {
            case "HEALTH" -> String.valueOf(GameEngine.changeHealth(health[seat], a));
            case "FATE" -> {
                var result = ENGINE.apply(state, new GameAction("FATE", null, null, null, null));
                yield result.game().fate() + "," + result.fateTriggered();
            }
            case "NEXT" -> String.valueOf(GameEngine.nextAlive(players, seat, a));
            case "MAX", "MIN" -> GameEngine.extremeHealth(players, seat, operation.equals("MAX"))
                .map(p -> String.valueOf(p.seat())).orElse("none");
            case "WINNER" -> Objects.toString(state.winnerSeat(), "none");
            case "BOOM", "RONIN" -> {
                var result = ENGINE.apply(state, new GameAction("BOOM", seat, a, b, null));
                if (result.game().fate() != fate || result.fateTriggered())
                    throw new AssertionError("BOOM changed fate");
                int cards = result.notice().contains("4 карты из стопки без урона") ? 4 :
                            result.notice().contains("7 карт из стопки без урона") ? 7 : -1;
                if (result.notice().contains("карту судьбы")) throw new AssertionError("Unexpected fate card");
                yield result.game().players().stream().map(p -> String.valueOf(p.health()))
                    .collect(Collectors.joining(",")) + ";" + cards;
            }
            default -> throw new IllegalArgumentException(operation);
        };
    }

    public static void verifyAssignment() {
        var available = new ArrayList<GameCharacter>();
        for (int i = 0; i < 10; i++) available.add(new GameCharacter("c" + i, "C" + i, "#aaa"));
        var original = List.copyOf(available);
        var assigner = new RandomCharacterAssigner();
        for (int count = 3; count <= 8; count++) {
            for (int seed = 0; seed < 20; seed++) {
                var selected = assigner.assign(available, count, new Random(seed));
                if (selected.size() != count || new HashSet<>(selected).size() != count ||
                    !available.containsAll(selected) || !available.equals(original))
                    throw new AssertionError("Invalid character assignment");
                var choices = new ArrayList<String>(Collections.nCopies(count, null));
                choices.set(1, "c4"); choices.set(count - 1, "c7");
                var mixed = assigner.assign(available, count, new Random(seed), choices);
                if (!mixed.get(1).id().equals("c4") || !mixed.getLast().id().equals("c7") ||
                    mixed.size() != count || new HashSet<>(mixed).size() != count ||
                    !available.containsAll(mixed) || !available.equals(original))
                    throw new AssertionError("Invalid mixed character assignment");
            }
        }
        var fixed = assigner.assign(available, 3, new Random(1), List.of("c4", "c2", "c7"));
        if (!fixed.stream().map(GameCharacter::id).toList().equals(List.of("c4", "c2", "c7")))
            throw new AssertionError("Fixed choices changed");
        for (var choices : List.of(Arrays.asList("c1", "c1", null), Arrays.asList("unknown", null, null), List.of("c1"), List.of("c1", "c2", "c3", "c4"))) {
            try {
                assigner.assign(available, 3, new Random(1), choices);
                throw new AssertionError("Invalid choices accepted");
            } catch (IllegalArgumentException expected) { }
        }
    }

    public static void main(String[] args) throws Exception {
        int passed = verify(Path.of(args[0]));
        verifyAssignment();
        System.out.println("Passed: " + passed + " shared scenarios; 240 random/mixed assignment checks; fixed and invalid choices checked.");
    }
}
