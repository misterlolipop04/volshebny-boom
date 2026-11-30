package ru.daniel.boom.repository;

import java.nio.file.Files;
import java.nio.file.Path;

/** Resolves the default database independently of the working directory inside the checkout. */
public final class DatabasePath {
    private DatabasePath() { }

    public static Path resolve(String configured, Path workingDirectory) {
        Path cwd = workingDirectory.toAbsolutePath().normalize();
        if (!"auto".equals(configured)) {
            return cwd.resolve(configured).normalize();
        }
        for (Path root = cwd; root != null; root = root.getParent()) {
            if (Files.isRegularFile(root.resolve("app/pom.xml"))
                    && Files.isRegularFile(root.resolve("database/schema.sql"))) {
                if (Files.exists(root.resolve("data/boom.db"))) {
                    throw new IllegalStateException("Обнаружена база в data/boom.db. Остановите приложение и выполните python3 database/unify_database.py из корня проекта.");
                }
                return root.resolve("app/data/boom.db");
            }
        }
        throw new IllegalStateException("Корень проекта не найден. Укажите абсолютный путь в BOOM_DATABASE_PATH.");
    }
}
