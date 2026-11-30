package ru.daniel.boom.repository;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Repository;
import ru.daniel.boom.model.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.sql.*;
import java.util.*;

@Repository
public class SqliteGameRepository implements GameRepository {
    private final String url;
    public SqliteGameRepository(@Value("${boom.database.path:./data/boom.db}") String path) {
        try {
            var file = Path.of(path).toAbsolutePath().normalize();
            Files.createDirectories(file.getParent());
            url = "jdbc:sqlite:" + file;
            try (var stream = Objects.requireNonNull(getClass().getResourceAsStream("/schema.sql"));
                 var connection = open(); var statement = connection.createStatement()) {
                String sql = new String(stream.readAllBytes(), StandardCharsets.UTF_8);
                connection.setAutoCommit(false);
                // Обновление прежних баз: старые партии сохраняются, но не выдаются случайному посетителю.
                if (hasColumn(connection, "game_session", "id") && !hasColumn(connection, "game_session", "owner_hash"))
                    statement.execute("ALTER TABLE game_session ADD COLUMN owner_hash TEXT CHECK (owner_hash IS NULL OR length(owner_hash) = 64)");
                if (hasColumn(connection, "game_player", "skills"))
                    statement.execute("ALTER TABLE game_player DROP COLUMN skills");
                for (String part : sql.split(";")) if (!part.isBlank()) statement.execute(part);
                // Для базы v0.1 с прежним CHECK: сохраняем партии, но ограничиваем здоровье.
                statement.execute("CREATE TRIGGER IF NOT EXISTS health_cap_insert BEFORE INSERT ON game_player WHEN NEW.health NOT BETWEEN 0 AND 20 BEGIN SELECT RAISE(ABORT, 'health must be 0..20'); END");
                statement.execute("CREATE TRIGGER IF NOT EXISTS health_cap_update BEFORE UPDATE OF health ON game_player WHEN NEW.health NOT BETWEEN 0 AND 20 BEGIN SELECT RAISE(ABORT, 'health must be 0..20'); END");
                connection.commit();
            }
        } catch (Exception e) { throw new IllegalStateException("Не удалось инициализировать SQLite", e); }
    }
    private boolean hasColumn(Connection connection, String table, String column) throws SQLException {
        try (var statement = connection.createStatement(); var rows = statement.executeQuery("PRAGMA table_info(" + table + ")")) {
            while (rows.next()) if (column.equals(rows.getString("name"))) return true;
            return false;
        }
    }
    private Connection open() throws SQLException {
        var c = DriverManager.getConnection(url);
        try (var s = c.createStatement()) {
            s.execute("PRAGMA foreign_keys = ON"); s.execute("PRAGMA busy_timeout = 5000");
        } catch (SQLException e) { c.close(); throw e; }
        return c;
    }
    @Override public List<GameCharacter> characters() {
        try (var c = open(); var s = c.createStatement(); var r = s.executeQuery("SELECT * FROM game_character WHERE id <> 'hunter' ORDER BY id")) {
            var result = new ArrayList<GameCharacter>();
            while (r.next()) result.add(new GameCharacter(r.getString("id"), r.getString("name"), r.getString("color")));
            return result;
        } catch (SQLException e) { throw failure(e); }
    }
    @Override public Optional<GameState> find(String id, String ownerHash) {
        try (var c = open(); var s = c.prepareStatement("SELECT * FROM game_session WHERE id=? AND owner_hash=?")) {
            s.setString(1,id); s.setString(2,ownerHash);
            try (var r = s.executeQuery()) { return r.next() ? Optional.of(readGame(c,r)) : Optional.empty(); }
        } catch (SQLException e) { throw failure(e); }
    }
    @Override public List<GameState> findAll(String ownerHash) {
        try (var c = open(); var s = c.prepareStatement("SELECT * FROM game_session WHERE owner_hash=? ORDER BY updated_at DESC")) {
            s.setString(1,ownerHash);
            try (var r = s.executeQuery()) {
                var games = new ArrayList<GameState>();
                while (r.next()) games.add(readGame(c,r));
                return games;
            }
        } catch (SQLException e) { throw failure(e); }
    }
    private GameState readGame(Connection c, ResultSet r) throws SQLException {
        String id = r.getString("id");
        var players = new ArrayList<Player>();
        try (var s = c.prepareStatement("SELECT p.*, ch.name AS character_name, ch.color FROM game_player p JOIN game_character ch ON ch.id=p.character_id WHERE p.game_id=? ORDER BY p.seat")) {
            s.setString(1,id);
            try (var p = s.executeQuery()) {
                while (p.next()) players.add(new Player(p.getInt("seat"),p.getString("name"),
                    new GameCharacter(p.getString("character_id"),p.getString("character_name"),p.getString("color")),
                    p.getInt("health"),nullableInt(p,"notes")));
            }
        }
        return new GameState(id,r.getString("created_at"),r.getString("updated_at"),r.getInt("fate"),r.getInt("current_seat"),r.getInt("direction"),r.getBoolean("finished"),players);
    }
    private Integer nullableInt(ResultSet r,String column) throws SQLException { int n=r.getInt(column); return r.wasNull()?null:n; }
    @Override public void save(GameState game, String ownerHash) {
        if (ownerHash == null || !ownerHash.matches("[a-f0-9]{64}")) throw new IllegalArgumentException("Некорректный идентификатор владельца.");
        try (var c = open()) {
            c.setAutoCommit(false);
            try (var s = c.prepareStatement("INSERT INTO game_session (id,created_at,updated_at,fate,current_seat,direction,finished,owner_hash) VALUES (?,?,?,?,?,?,?,?) ON CONFLICT(id) DO UPDATE SET updated_at=excluded.updated_at, fate=excluded.fate, current_seat=excluded.current_seat, direction=excluded.direction, finished=excluded.finished WHERE game_session.owner_hash=excluded.owner_hash");
                 var p = c.prepareStatement("INSERT INTO game_player (game_id,seat,name,character_id,health,notes) VALUES (?,?,?,?,?,?) ON CONFLICT(game_id,seat) DO UPDATE SET health=excluded.health, notes=excluded.notes")) {
                s.setString(1,game.id());s.setString(2,game.createdAt());s.setString(3,game.updatedAt());s.setInt(4,game.fate());s.setInt(5,game.currentSeat());s.setInt(6,game.direction());s.setBoolean(7,game.finished());s.setString(8,ownerHash);
                if (s.executeUpdate() != 1) throw new NoSuchElementException("Партия не найдена.");
                for (var player:game.players()) {
                    p.setString(1,game.id());p.setInt(2,player.seat());p.setString(3,player.name());p.setString(4,player.character().id());p.setInt(5,player.health());
                    if (player.notes()==null) p.setNull(6,Types.INTEGER); else p.setInt(6,player.notes());
                    p.addBatch();
                }
                p.executeBatch(); c.commit();
            } catch (SQLException | RuntimeException e) { c.rollback(); throw e; }
        } catch (SQLException e) { throw failure(e); }
    }
    @Override public void delete(String id, String ownerHash) {
        try (var c=open(); var s=c.prepareStatement("DELETE FROM game_session WHERE id=? AND owner_hash=?")) { s.setString(1,id); s.setString(2,ownerHash); s.executeUpdate(); }
        catch (SQLException e) { throw failure(e); }
    }
    private IllegalStateException failure(SQLException e) { return new IllegalStateException("Ошибка работы с базой данных",e); }
}
