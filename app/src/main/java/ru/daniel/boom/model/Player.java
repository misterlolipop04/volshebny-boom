package ru.daniel.boom.model;

public record Player(int seat, String name, GameCharacter character, int health,
                     Integer skills, Integer notes) {
    public boolean alive() { return health > 0; }
    public Player withHealth(int value) { return new Player(seat, name, character, value, skills, notes); }
    public Player withSkills(int value) { return new Player(seat, name, character, health, value, notes); }
    public Player withNotes(int value) { return new Player(seat, name, character, health, skills, value); }
}
