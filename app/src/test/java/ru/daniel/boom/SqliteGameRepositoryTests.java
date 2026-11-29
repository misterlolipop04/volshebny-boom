package ru.daniel.boom;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import ru.daniel.boom.repository.SqliteGameRepository;
import ru.daniel.boom.service.*;
import ru.daniel.boom.model.GameAction;
import java.nio.file.Path;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;

class SqliteGameRepositoryTests {
    @TempDir Path directory;
    @Test void persistsUpdatesAcrossInstancesAndDeletes() {
        String path=directory.resolve("test.db").toString();
        var repo=new SqliteGameRepository(path);
        var engine=new GameEngine(new RandomCharacterAssigner(),new Random(1));
        var state=engine.create(List.of("А","Б","В"),repo.characters(),0);
        repo.save(state);
        var changed=engine.apply(state,new GameAction("DRAW",0,4,null,null)).game();repo.save(changed);
        var reopened=new SqliteGameRepository(path);
        assertEquals(changed,reopened.find(state.id()).orElseThrow());assertEquals(1,reopened.findAll().size());
        reopened.delete(state.id());assertTrue(reopened.find(state.id()).isEmpty());assertTrue(reopened.findAll().isEmpty());
    }
    @Test void rosterHasTenCharactersAndNoHunter() {
        var repo=new SqliteGameRepository(directory.resolve("roster.db").toString());
        assertEquals(10,repo.characters().size());
        assertTrue(repo.characters().stream().noneMatch(c->c.id().equals("hunter")));
    }
}
