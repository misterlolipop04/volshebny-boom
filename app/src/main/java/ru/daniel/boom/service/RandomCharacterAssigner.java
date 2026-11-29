package ru.daniel.boom.service;

import ru.daniel.boom.model.GameCharacter;
import java.util.*;

public final class RandomCharacterAssigner implements CharacterAssigner {
    @Override
    public List<GameCharacter> assign(List<GameCharacter> available, int count, Random random) {
        if (count < 3 || count > 8 || count > available.size())
            throw new IllegalArgumentException("Количество игроков должно быть от 3 до 8.");
        var shuffled = new ArrayList<>(available);
        Collections.shuffle(shuffled, random);
        return List.copyOf(shuffled.subList(0, count));
    }
}
