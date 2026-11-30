package ru.daniel.boom.repository;

import ru.daniel.boom.model.*;
import java.util.List;
import java.util.Optional;

public interface GameRepository {
    List<GameCharacter> characters();
    List<GameState> findAll(String ownerHash);
    Optional<GameState> find(String id, String ownerHash);
    void save(GameState game, String ownerHash);
    void delete(String id, String ownerHash);
}
