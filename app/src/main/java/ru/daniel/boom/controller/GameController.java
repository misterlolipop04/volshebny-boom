package ru.daniel.boom.controller;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import ru.daniel.boom.model.*;
import ru.daniel.boom.service.GameService;
import java.util.*;

@RestController
@RequestMapping("/api")
public class GameController {
    private final GameService service;
    public GameController(GameService service) { this.service=service; }
    @GetMapping("/characters") public List<GameCharacter> characters() { return service.characters(); }
    @GetMapping("/games") public List<GameState> games() { return service.list(); }
    @GetMapping("/games/{id}") public GameState game(@PathVariable("id") String id) { return service.get(id); }
    @PostMapping("/games") @ResponseStatus(HttpStatus.CREATED)
    public GameState create(@RequestBody CreateGameRequest request) { return service.create(request); }
    @PostMapping("/games/{id}/actions")
    public ActionResult action(@PathVariable("id") String id,@RequestBody GameAction action) { return service.apply(id,action); }
    @DeleteMapping("/games/{id}") @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable("id") String id) { service.delete(id); }
    @ExceptionHandler(IllegalArgumentException.class) @ResponseStatus(HttpStatus.BAD_REQUEST)
    public Map<String,String> invalid(IllegalArgumentException e) { return Map.of("message",e.getMessage()); }
    @ExceptionHandler(NoSuchElementException.class) @ResponseStatus(HttpStatus.NOT_FOUND)
    public Map<String,String> notFound(NoSuchElementException e) { return Map.of("message",e.getMessage()); }
}
