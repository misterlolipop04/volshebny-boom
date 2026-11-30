# Волшебный БУМ

Веб-приложение для сопровождения настольной игры: правила, счётчики здоровья, судьбы и нот, управление ходами и сохранение партий.

## Установка и запуск

Необходимы Java 21 или новее, Git и Python 3 (для отдельных алгоритмов и тестов). Maven устанавливать отдельно не нужно.

```bash
git clone https://github.com/misterlolipop04/volshebny-boom.git
cd volshebny-boom/app
./mvnw spring-boot:run
```

Откройте http://localhost:8082. SQLite создаётся автоматически в `app/data/boom.db` при запуске из `app`. Сохранённые партии привязаны к браузеру с помощью cookie.

Тесты из корня репозитория:

```bash
python3 -m unittest discover -s python -v
cd app
./mvnw test
```

## Структура проекта

- `app/` — веб-приложение Spring Boot: контроллеры, модели, сервисы, репозиторий SQLite, HTML/CSS/JS и Java-тесты.
- `python/` — процедурные алгоритмы и тесты.
- `database/` — схема SQLite.
- `docs/` — документация.

Клиент → контроллер → сервис и игровой движок → репозиторий → SQLite.
