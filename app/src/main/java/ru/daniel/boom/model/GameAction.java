package ru.daniel.boom.model;

// amount: число карт, изменение здоровья или исцеление БУМа; damage: потеря здоровья при доборе или БУМе.
public record GameAction(String type, Integer seat, Integer amount, Integer damage, String source) {}
