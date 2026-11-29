package ru.daniel.boom.model;

public record ActionResult(GameState game, String notice, boolean fateTriggered, Integer winnerSeat) {}
