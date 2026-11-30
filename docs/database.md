# Физическая модель данных

ER-диаграмма базы данных SQLite, построенная по `database/schema.sql`.

```mermaid
erDiagram
    direction LR
    game_session {
        TEXT id PK
        TEXT created_at
        TEXT updated_at
        INTEGER fate
        INTEGER current_seat
        INTEGER direction
        INTEGER finished
        TEXT owner_hash
    }

    game_player {
        TEXT game_id PK,FK
        INTEGER seat PK
        TEXT name
        TEXT character_id FK
        INTEGER health
        INTEGER notes
    }

    game_character {
        TEXT id PK
        TEXT name UK
        TEXT color
    }

    game_session ||--o{ game_player : "включает"
    game_player }o..|| game_character : "играет за"
```

- `game_player`: составной первичный ключ `(game_id, seat)`; уникальная пара `(game_id, character_id)` исключает повторение персонажа внутри партии.
- При удалении партии её участники удаляются каскадно.
- Ограничения `CHECK` задают допустимые значения счётчиков и других полей. Поля `notes` и `owner_hash` допускают `NULL`.
- Индекс `game_session_owner` построен по `(owner_hash, updated_at)`.
- В SQLite допустимо от 0 до 8 записей участников на партию; при создании партии Java проверяет наличие от 3 до 8 участников.

Рабочий файл SQLite в репозитории создаётся по единому пути `app/data/boom.db`. При развёртывании вне проекта путь задаётся через `BOOM_DATABASE_PATH`. Рабочие файлы БД исключены из Git.
