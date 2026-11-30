package ru.daniel.boom.service;

import ru.daniel.boom.model.GameCharacter;
import java.util.*;

public final class RandomCharacterAssigner implements CharacterAssigner {
    @Override
    public List<GameCharacter> assign(List<GameCharacter> available, int count, Random random, List<String> characterIds) {
        if (count < 3 || count > 8 || count > available.size())
            throw new IllegalArgumentException("Количество игроков должно быть от 3 до 8.");
        if (characterIds != null && characterIds.size() != count)
            throw new IllegalArgumentException("Количество выбранных персонажей не совпадает с количеством игроков.");
        var remaining = new LinkedHashMap<String, GameCharacter>();
        for (var character : available) remaining.put(character.id(), character);
        if (remaining.size() < count)
            throw new IllegalArgumentException("Недостаточно уникальных персонажей.");
        var selected = new ArrayList<GameCharacter>(Collections.nCopies(count, null));
        for (int i = 0; i < count; i++) {
            String id = characterIds == null ? null : characterIds.get(i);
            if (id == null) continue;
            var character = remaining.remove(id);
            if (character == null)
                throw new IllegalArgumentException("Неизвестный или повторно выбранный персонаж.");
            selected.set(i, character);
        }
        var shuffled = new ArrayList<>(remaining.values());
        Collections.shuffle(shuffled, random);
        int next = 0;
        for (int i = 0; i < count; i++) {
            if (selected.get(i) == null) selected.set(i, shuffled.get(next++));
        }
        return List.copyOf(selected);
    }
}
