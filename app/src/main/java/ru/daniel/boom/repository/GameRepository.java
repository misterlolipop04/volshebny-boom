package ru.daniel.boom.repository;

import ru.daniel.boom.model.*;
import java.util.List;
import java.util.Optional;

public interface GameRepository {
    List<GameCharacter> characters();
    List<GameState> findAll();
    Optional<GameState> find(String id);
    void save(GameState game);
    void delete(String id);
}
