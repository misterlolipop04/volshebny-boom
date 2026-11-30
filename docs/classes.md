# Диаграмма классов

```mermaid
classDiagram
    direction TB

    class GameController {
        +create()
        +action()
        +game()
        +games()
        +delete()
    }
    class BrowserOwner {
        +resolve() String
    }
    class GameService {
        +create()
        +apply()
        +get()
        +list()
        +delete()
    }
    class GameEngine {
        +create(names, characters, firstSeat, characterIds) GameState
        +apply() ActionResult
        +nextAlive() int
        +changeHealth() int
    }
    class GameRepository {
        <<interface>>
        +characters()
        +findAll()
        +find()
        +save()
        +delete()
    }
    class SqliteGameRepository
    class CharacterAssigner {
        <<interface>>
        +assign(available, count, random, characterIds)
    }
    class RandomCharacterAssigner
    class BoomEffect {
        <<abstract>>
        +apply() String
        #defaultReduction() int
        #cardsToDraw() int
        #targets()
        #announcement() String
    }
    class StandardBoomEffect
    class RoninBoomEffect
    class GameState {
        +id
        +fate
        +currentSeat
        +direction
        +finished
        +winnerSeat()
    }
    class Player {
        +seat
        +name
        +health
        +notes
        +alive() boolean
    }
    class GameCharacter {
        +id
        +name
        +color
    }

    GameController --> GameService
    GameController --> BrowserOwner
    GameService --> GameEngine
    GameService --> GameRepository
    GameRepository <|.. SqliteGameRepository
    GameEngine --> CharacterAssigner
    CharacterAssigner <|.. RandomCharacterAssigner
    GameEngine --> BoomEffect
    BoomEffect <|-- StandardBoomEffect
    BoomEffect <|-- RoninBoomEffect
    GameEngine ..> GameState : обрабатывает
    GameState "1" --> "3..8" Player : содержит
    Player --> "1" GameCharacter : персонаж
```

Диаграмма показывает основные классы, их связи, наследование и реализацию интерфейсов. Для компактности параметры методов, часть атрибутов, вспомогательные классы и объекты передачи данных не показаны. В моделях `GameState`, `Player` и `GameCharacter` обозначены доступные через методы записи (`record`) свойства, а не публичные изменяемые поля. Кратность 3..8 относится к партиям, создаваемым игровым движком.
