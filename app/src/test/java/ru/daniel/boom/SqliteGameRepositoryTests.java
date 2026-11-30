package ru.daniel.boom;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import ru.daniel.boom.repository.SqliteGameRepository;
import ru.daniel.boom.service.*;
import ru.daniel.boom.model.GameAction;
import java.nio.file.Path;
import java.sql.DriverManager;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;

class SqliteGameRepositoryTests {
    @TempDir Path directory;
    private static final String OWNER = "a".repeat(64);
    private static final String OTHER = "b".repeat(64);
    @Test void persistsUpdatesAcrossInstancesAndDeletes() {
        String path=directory.resolve("test.db").toString();
        var repo=new SqliteGameRepository(path);
        var engine=new GameEngine(new RandomCharacterAssigner(),new Random(1));
        var state=engine.create(List.of("А","Б","В"),repo.characters(),0);
        repo.save(state,OWNER);
        var changed=engine.apply(state,new GameAction("DRAW",0,4,null,null)).game();repo.save(changed,OWNER);
        var reopened=new SqliteGameRepository(path);
        assertEquals(changed,reopened.find(state.id(),OWNER).orElseThrow());assertEquals(1,reopened.findAll(OWNER).size());
        reopened.delete(state.id(),OWNER);assertTrue(reopened.find(state.id(),OWNER).isEmpty());assertTrue(reopened.findAll(OWNER).isEmpty());
    }
    @Test void isolatesOwners() {
        var repo=new SqliteGameRepository(directory.resolve("owners.db").toString());
        var engine=new GameEngine(new RandomCharacterAssigner(),new Random(1));
        var game=engine.create(List.of("А","Б","В"),repo.characters(),0);
        repo.save(game,OWNER);
        assertTrue(repo.find(game.id(),OTHER).isEmpty());
        assertTrue(repo.findAll(OTHER).isEmpty());
        assertThrows(NoSuchElementException.class,()->repo.save(game,OTHER));
        repo.delete(game.id(),OTHER);
        assertEquals(game,repo.find(game.id(),OWNER).orElseThrow());
    }
    @Test void migratesLegacyPartyWithoutGivingItToAnyBrowser() throws Exception {
        String path=directory.resolve("legacy.db").toString();
        try (var c=DriverManager.getConnection("jdbc:sqlite:"+path); var s=c.createStatement()) {
            s.execute("CREATE TABLE game_character (id TEXT PRIMARY KEY, name TEXT NOT NULL UNIQUE, color TEXT NOT NULL)");
            s.execute("CREATE TABLE game_session (id TEXT PRIMARY KEY, created_at TEXT NOT NULL, updated_at TEXT NOT NULL, fate INTEGER NOT NULL, current_seat INTEGER NOT NULL, direction INTEGER NOT NULL, finished INTEGER NOT NULL)");
            s.execute("CREATE TABLE game_player (game_id TEXT REFERENCES game_session(id) ON DELETE CASCADE, seat INTEGER, name TEXT, character_id TEXT REFERENCES game_character(id), health INTEGER CHECK(health BETWEEN 0 AND 20), skills INTEGER CHECK(skills BETWEEN 0 AND 3), notes INTEGER, PRIMARY KEY(game_id,seat), UNIQUE(game_id,character_id))");
            s.execute("INSERT INTO game_character VALUES ('bard','Бард','#59c6c5')");
            s.execute("INSERT INTO game_session VALUES ('legacy','a','b',3,0,1,0)");
            s.execute("INSERT INTO game_player VALUES ('legacy',0,'Бард','bard',12,2,6)");
        }
        var repo=new SqliteGameRepository(path);
        assertTrue(repo.findAll(OWNER).isEmpty());
        assertTrue(repo.find("legacy",OWNER).isEmpty());
        try (var c=DriverManager.getConnection("jdbc:sqlite:"+path); var s=c.createStatement()) {
            try (var rows=s.executeQuery("PRAGMA table_info(game_player)")) {
                while(rows.next()) assertNotEquals("skills",rows.getString("name"));
            }
            try (var rows=s.executeQuery("SELECT owner_hash FROM game_session WHERE id='legacy'")) {
                assertTrue(rows.next()); assertNull(rows.getString(1));
            }
            s.execute("UPDATE game_session SET owner_hash='"+OWNER+"' WHERE id='legacy'");
        }
        var restored=new SqliteGameRepository(path).find("legacy",OWNER).orElseThrow();
        assertEquals(12,restored.players().getFirst().health());
        assertEquals(6,restored.players().getFirst().notes());
        assertEquals(3,restored.fate());
    }
    @Test void rosterHasTenCharactersAndNoHunter() {
        var repo=new SqliteGameRepository(directory.resolve("roster.db").toString());
        assertEquals(10,repo.characters().size());
        assertTrue(repo.characters().stream().noneMatch(c->c.id().equals("hunter")));
    }
}
