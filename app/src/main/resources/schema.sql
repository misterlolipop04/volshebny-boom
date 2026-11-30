CREATE TABLE IF NOT EXISTS game_character (
    id TEXT PRIMARY KEY,
    name TEXT NOT NULL UNIQUE,
    color TEXT NOT NULL
);
CREATE TABLE IF NOT EXISTS game_session (
    id TEXT PRIMARY KEY,
    created_at TEXT NOT NULL,
    updated_at TEXT NOT NULL,
    fate INTEGER NOT NULL CHECK (fate BETWEEN 1 AND 3),
    current_seat INTEGER NOT NULL CHECK (current_seat BETWEEN -1 AND 7),
    direction INTEGER NOT NULL CHECK (direction IN (-1, 1)),
    finished INTEGER NOT NULL CHECK (finished IN (0, 1)),
    owner_hash TEXT CHECK (owner_hash IS NULL OR length(owner_hash) = 64)
);
CREATE TABLE IF NOT EXISTS game_player (
    game_id TEXT NOT NULL REFERENCES game_session(id) ON DELETE CASCADE,
    seat INTEGER NOT NULL CHECK (seat BETWEEN 0 AND 7),
    name TEXT NOT NULL,
    character_id TEXT NOT NULL REFERENCES game_character(id),
    health INTEGER NOT NULL CHECK (health BETWEEN 0 AND 20),
    notes INTEGER CHECK (notes BETWEEN 0 AND 8),
    PRIMARY KEY (game_id, seat),
    UNIQUE (game_id, character_id)
);
INSERT OR IGNORE INTO game_character (id, name, color) VALUES
    ('rogue','Воровка','#c44b75'),
    ('gunslinger','Стрелок','#e1d6cc'),
    ('cardman','Картёжник','#799be0'),
    ('gambler','Азарт','#d7b35a'),
    ('cat','Котофея','#ad75dd'),
    ('bard','Бард','#59c6c5'),
    ('mage','Волшебница','#8275eb'),
    ('ronin','Ронин','#e87da9'),
    ('necromancer','Некромант','#78bb83'),
    ('sumrak','Сумрак','#9c98b6');

-- Обновление существующей базы без удаления сохранённых партий.
UPDATE game_player SET health = 20 WHERE health > 20;
DELETE FROM game_character WHERE id = 'hunter' AND NOT EXISTS (SELECT 1 FROM game_player WHERE character_id = 'hunter');

CREATE INDEX IF NOT EXISTS game_session_owner ON game_session(owner_hash, updated_at);
UPDATE game_player SET notes=0 WHERE character_id='bard' AND notes IS NULL;
