package ru.daniel.boom.model;

import java.util.List;

public record GameState(String id, String createdAt, String updatedAt, int fate,
                        int currentSeat, int direction, boolean finished,
                        List<Player> players) {
    public GameState { players = List.copyOf(players); }
    public Integer winnerSeat() {
        var alive = players.stream().filter(Player::alive).toList();
        return alive.size() == 1 ? alive.getFirst().seat() : null;
    }
}
