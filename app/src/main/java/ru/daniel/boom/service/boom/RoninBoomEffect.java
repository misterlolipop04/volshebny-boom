package ru.daniel.boom.service.boom;

import ru.daniel.boom.model.Player;
import ru.daniel.boom.service.GameEngine;
import java.util.List;

public final class RoninBoomEffect extends BoomEffect {
    @Override protected int defaultReduction() { return 5; }
    @Override protected int cardsToDraw() { return 4; }
    @Override protected List<Player> targets(List<Player> players, int seat) {
        return GameEngine.extremeHealth(players, seat, true).stream().toList();
    }
    @Override protected String announcement(List<Player> targets, int reduction) {
        return "БУМ Ронина! " + (targets.isEmpty() ? "" : targets.getFirst().name() + ": −" + reduction + " здоровья. ");
    }
}
