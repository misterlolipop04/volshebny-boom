package ru.daniel.boom.service.boom;

import ru.daniel.boom.model.Player;
import java.util.List;

public final class StandardBoomEffect extends BoomEffect {
    @Override protected int defaultReduction() { return 2; }
    @Override protected int cardsToDraw() { return 7; }
    @Override protected List<Player> targets(List<Player> players, int seat) {
        return players.stream().filter(p -> p.alive() && p.seat() != seat).toList();
    }
    @Override protected String announcement(List<Player> targets, int reduction) { return "БУМ! "; }
}
