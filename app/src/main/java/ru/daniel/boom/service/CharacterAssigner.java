package ru.daniel.boom.service;

import ru.daniel.boom.model.GameCharacter;
import java.util.List;
import java.util.Random;

public interface CharacterAssigner {
    default List<GameCharacter> assign(List<GameCharacter> available, int count, Random random) {
        return assign(available, count, random, null);
    }
    List<GameCharacter> assign(List<GameCharacter> available, int count, Random random, List<String> characterIds);
}
