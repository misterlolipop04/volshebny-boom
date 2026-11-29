package ru.daniel.boom.service;

import org.springframework.stereotype.Service;
import ru.daniel.boom.model.*;
import ru.daniel.boom.repository.GameRepository;
import java.util.*;

@Service
public class GameService {
    private final GameRepository repository;
    private final GameEngine engine = new GameEngine(new RandomCharacterAssigner(), new Random());
    public GameService(GameRepository repository) { this.repository = repository; }
    public synchronized List<GameState> list() { return repository.findAll(); }
    public synchronized GameState get(String id) { return repository.find(id).orElseThrow(() -> new NoSuchElementException("Партия не найдена.")); }
    public synchronized GameState create(CreateGameRequest request) {
        if (request == null) throw new IllegalArgumentException("Не указаны игроки.");
        var game = engine.create(request.names(),repository.characters(),request.firstSeat()); repository.save(game); return game;
    }
    public synchronized ActionResult apply(String id,GameAction action) {
        var result=engine.apply(get(id),action); repository.save(result.game()); return result;
    }
    public synchronized void delete(String id) { get(id); repository.delete(id); }
    public synchronized List<GameCharacter> characters() { return repository.characters(); }
}
