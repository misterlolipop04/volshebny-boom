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
    public synchronized List<GameState> list(String ownerHash) { return repository.findAll(ownerHash); }
    public synchronized GameState get(String id, String ownerHash) { return repository.find(id,ownerHash).orElseThrow(() -> new NoSuchElementException("Партия не найдена.")); }
    public synchronized GameState create(CreateGameRequest request, String ownerHash) {
        if (request == null) throw new IllegalArgumentException("Не указаны игроки.");
        var game = engine.create(request.names(),repository.characters(),request.firstSeat(),request.characterIds()); repository.save(game,ownerHash); return game;
    }
    public synchronized ActionResult apply(String id,GameAction action, String ownerHash) {
        var result=engine.apply(get(id,ownerHash),action); repository.save(result.game(),ownerHash); return result;
    }
    public synchronized void delete(String id, String ownerHash) { get(id,ownerHash); repository.delete(id,ownerHash); }
    public synchronized List<GameCharacter> characters() { return repository.characters(); }
}
