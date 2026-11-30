package ru.daniel.boom.service;

import ru.daniel.boom.model.*;
import ru.daniel.boom.service.boom.*;
import java.time.Instant;
import java.util.*;

// Игровая логика не зависит от Spring, HTTP и базы данных.
public final class GameEngine {
    private final CharacterAssigner assigner;
    private final Random random;
    private final BoomEffect standardBoom = new StandardBoomEffect();
    private final BoomEffect roninBoom = new RoninBoomEffect();
    public GameEngine(CharacterAssigner assigner, Random random) {
        this.assigner = assigner; this.random = random;
    }
    public GameState create(List<String> names, List<GameCharacter> characters, Integer firstSeat) {
        return create(names, characters, firstSeat, null);
    }
    public GameState create(List<String> names, List<GameCharacter> characters, Integer firstSeat, List<String> characterIds) {
        if (names == null || names.size() < 3 || names.size() > 8)
            throw new IllegalArgumentException("Количество игроков должно быть от 3 до 8.");
        var selected = assigner.assign(characters, names.size(), random, characterIds);
        var players = new ArrayList<Player>();
        for (int i=0; i<names.size(); i++) {
            String name = names.get(i);
            if (name == null || name.isBlank() || name.strip().length() > 40)
                throw new IllegalArgumentException("Имя игрока: от 1 до 40 символов.");
            var character = selected.get(i);
            // Начальное число нот можно выставить по физической карте.
            players.add(new Player(i, name.strip(), character, 20, character.id().equals("bard") ? 0 : null));
        }
        int first = firstSeat == null ? random.nextInt(players.size()) : firstSeat;
        if (first < 0 || first >= players.size()) throw new IllegalArgumentException("Некорректный первый игрок.");
        String now = Instant.now().toString();
        return new GameState(UUID.randomUUID().toString(), now, now, 1, first, 1, false, players);
    }
    public ActionResult apply(GameState game, GameAction action) {
        if (action == null || action.type() == null) throw new IllegalArgumentException("Не указано действие.");
        if (game.finished() && !action.type().equals("REOPEN"))
            throw new IllegalArgumentException("Партия завершена. Сначала возобновите её для исправления.");
        var players = new ArrayList<>(game.players());
        int fate = game.fate(), current = game.currentSeat(), direction = game.direction();
        boolean finished = game.finished(), triggered = false;
        String notice = "";
        switch (action.type()) {
            case "HEALTH" -> {
                var p = player(players, action.seat());
                players.set(p.seat(), p.withHealth(changeHealth(p.health(), number(action.amount(), -1000, 1000))));
            }
            case "DRAW" -> {
                var p = livingPlayer(players, action.seat());
                int count = number(action.amount(), 1, 1000);
                int damage = action.damage() == null ? count : number(action.damage(), 0, 1000);
                String source = action.source() == null ? "NORMAL" : action.source();
                if (!Set.of("NORMAL", "BOOM", "FATE").contains(source)) throw new IllegalArgumentException("Неизвестный источник добора.");
                players.set(p.seat(), p.withHealth(changeHealth(p.health(), -damage)));
                if (source.equals("NORMAL")) { triggered = fate == 3; fate = nextFate(fate); }
                notice = "Добор: " + count + ", урон: " + damage + ".";
            }
            case "FATE" -> { triggered = fate == 3; fate = nextFate(fate); }
            case "SET_FATE" -> fate = number(action.amount(), 1, 3);
            case "BOOM" -> {
                var p = livingPlayer(players, action.seat());
                BoomEffect effect = p.character().id().equals("ronin") ? roninBoom : standardBoom;
                notice = effect.apply(players, p, action.amount(), action.damage());
            }
            case "NOTES" -> {
                var p = player(players, action.seat());
                if (!p.character().id().equals("bard")) throw new IllegalArgumentException("Ноты есть только у Барда.");
                players.set(p.seat(), p.withNotes(number(action.amount(), 0, 8)));
            }
            case "NOTES_DELTA" -> {
                var p = player(players, action.seat());
                if (!p.character().id().equals("bard")) throw new IllegalArgumentException("Ноты есть только у Барда.");
                int delta = number(action.amount(), -8, 8);
                int value = p.notes() == null ? 0 : p.notes();
                players.set(p.seat(), p.withNotes(Math.max(0, Math.min(8, value + delta))));
            }
            case "NEXT" -> current = nextAlive(players, current, direction);
            case "REVERSE" -> direction = -direction;
            case "SET_TURN" -> current = livingPlayer(players, action.seat()).seat();
            case "FINISH" -> {
                if (players.stream().filter(Player::alive).count() != 1)
                    throw new IllegalArgumentException("Для завершения должен остаться один живой игрок.");
                finished = true;
            }
            case "REOPEN" -> finished = false;
            default -> throw new IllegalArgumentException("Неизвестное действие.");
        }
        if (current >= 0 && !players.get(current).alive()) current = nextAlive(players, current, direction);
        if (current == -1 && players.stream().anyMatch(Player::alive)) current = nextAlive(players, -1, 1);
        if (triggered) notice = (notice.isEmpty() ? "" : notice + " ") + "Возьмите карту судьбы!";
        var state = new GameState(game.id(), game.createdAt(), Instant.now().toString(), fate, current, direction, finished, players);
        return new ActionResult(state, notice, triggered, state.winnerSeat());
    }
    public static int nextFate(int value) { return value == 3 ? 1 : value + 1; }
    public static int changeHealth(int health, int delta) {
        return (int)Math.min(20L, Math.max(0L, (long)health + delta));
    }
    public static int nextAlive(List<Player> players, int current, int direction) {
        for (int step=1; step<=players.size(); step++) {
            int index = Math.floorMod(current + step * direction, players.size());
            if (players.get(index).alive()) return index;
        }
        return -1;
    }
    // Места нумеруются по направлению вправо. При равенстве выбирается ближайшее справа место.
    public static Optional<Player> extremeHealth(List<Player> players, int from, boolean maximum) {
        Player best = null;
        for (int step=1; step<players.size(); step++) {
            var p = players.get(Math.floorMod(from + step, players.size()));
            if (p.alive() && (best == null || (maximum ? p.health() > best.health() : p.health() < best.health()))) best = p;
        }
        return Optional.ofNullable(best);
    }
    private static Player player(List<Player> players, Integer seat) {
        if (seat == null || seat < 0 || seat >= players.size()) throw new IllegalArgumentException("Игрок не найден.");
        return players.get(seat);
    }
    private static Player livingPlayer(List<Player> players, Integer seat) {
        var p = player(players, seat);
        if (!p.alive()) throw new IllegalArgumentException("Игрок выбыл. Для воскрешения измените здоровье вручную.");
        return p;
    }
    private static int number(Integer n, int min, int max) {
        if (n == null || n < min || n > max) throw new IllegalArgumentException("Допустимое значение: от " + min + " до " + max + ".");
        return n;
    }
}
