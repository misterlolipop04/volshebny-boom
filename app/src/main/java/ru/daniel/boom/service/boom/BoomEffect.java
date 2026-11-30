package ru.daniel.boom.service.boom;

import ru.daniel.boom.model.Player;
import ru.daniel.boom.service.GameEngine;
import java.util.List;

/** Общий алгоритм БУМа; наследники определяют цели и параметры эффекта. */
public abstract class BoomEffect {
    protected abstract int defaultReduction();
    protected abstract int cardsToDraw();
    protected abstract List<Player> targets(List<Player> players, int seat);
    protected abstract String announcement(List<Player> targets, int reduction);

    public final String apply(List<Player> players, Player actor, Integer healingValue, Integer reductionValue) {
        int healing = checked(healingValue, 1);
        int reduction = checked(reductionValue, defaultReduction());
        var targets = targets(players, actor.seat());
        players.set(actor.seat(), actor.withHealth(GameEngine.changeHealth(actor.health(), healing)));
        for (var target : targets) {
            players.set(target.seat(), target.withHealth(GameEngine.changeHealth(target.health(), -reduction)));
        }
        int cards = cardsToDraw();
        return announcement(targets, reduction) + "Возьмите " + cards
            + (cards == 4 ? " карты" : " карт") + " из стопки без урона. Счётчик судьбы не изменён.";
    }

    private int checked(Integer value, int fallback) {
        if (value == null) return fallback;
        if (value < 0 || value > 20) throw new IllegalArgumentException("Допустимое значение: от 0 до 20.");
        return value;
    }
}
