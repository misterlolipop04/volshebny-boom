package ru.daniel.boom.service;

import ru.daniel.boom.model.GameCharacter;
import java.util.List;
import java.util.Random;

public interface CharacterAssigner {
    List<GameCharacter> assign(List<GameCharacter> available, int count, Random random);
}
