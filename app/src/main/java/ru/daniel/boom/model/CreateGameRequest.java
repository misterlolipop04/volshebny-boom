package ru.daniel.boom.model;

import java.util.List;

public record CreateGameRequest(List<String> names, Integer firstSeat, List<String> characterIds) {}
