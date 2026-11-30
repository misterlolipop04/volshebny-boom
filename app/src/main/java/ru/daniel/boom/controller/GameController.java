package ru.daniel.boom.controller;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import ru.daniel.boom.model.*;
import ru.daniel.boom.service.GameService;
import java.util.*;

@RestController
@RequestMapping("/api")
public class GameController {
    private final GameService service;
    private final BrowserOwner owner;
    public GameController(GameService service, BrowserOwner owner) { this.service=service; this.owner=owner; }
    @GetMapping("/characters") public List<GameCharacter> characters() { return service.characters(); }
    @GetMapping("/games") public List<GameState> games(HttpServletRequest req, HttpServletResponse res) { return service.list(owner.resolve(req,res)); }
    @GetMapping("/games/{id}") public GameState game(@PathVariable("id") String id, HttpServletRequest req, HttpServletResponse res) { return service.get(id,owner.resolve(req,res)); }
    @PostMapping("/games") @ResponseStatus(HttpStatus.CREATED)
    public GameState create(@RequestBody CreateGameRequest request, HttpServletRequest req, HttpServletResponse res) { return service.create(request,owner.resolve(req,res)); }
    @PostMapping("/games/{id}/actions")
    public ActionResult action(@PathVariable("id") String id,@RequestBody GameAction action, HttpServletRequest req, HttpServletResponse res) { return service.apply(id,action,owner.resolve(req,res)); }
    @DeleteMapping("/games/{id}") @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable("id") String id, HttpServletRequest req, HttpServletResponse res) { service.delete(id,owner.resolve(req,res)); }
    @ExceptionHandler(IllegalArgumentException.class) @ResponseStatus(HttpStatus.BAD_REQUEST)
    public Map<String,String> invalid(IllegalArgumentException e) { return Map.of("message",e.getMessage()); }
    @ExceptionHandler(NoSuchElementException.class) @ResponseStatus(HttpStatus.NOT_FOUND)
    public Map<String,String> notFound(NoSuchElementException e) { return Map.of("message",e.getMessage()); }
}
