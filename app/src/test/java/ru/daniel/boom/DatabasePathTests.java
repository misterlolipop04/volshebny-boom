package ru.daniel.boom;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import ru.daniel.boom.repository.DatabasePath;
import java.nio.file.Files;
import java.nio.file.Path;
import static org.junit.jupiter.api.Assertions.*;

class DatabasePathTests {
    @TempDir Path directory;

    private Path project() throws Exception {
        Path root = directory.resolve("project");
        Files.createDirectories(root.resolve("app"));
        Files.createDirectories(root.resolve("database"));
        Files.createFile(root.resolve("app/pom.xml"));
        Files.createFile(root.resolve("database/schema.sql"));
        return root;
    }

    @Test void usesSamePathFromRootAndApp() throws Exception {
        Path root = project();
        Path expected = root.resolve("app/data/boom.db");
        assertEquals(expected, DatabasePath.resolve("auto", root));
        assertEquals(expected, DatabasePath.resolve("auto", root.resolve("app")));
    }

    @Test void requiresMigrationBeforeUsingDefault() throws Exception {
        Path root = project();
        Files.createDirectories(root.resolve("data"));
        Files.createFile(root.resolve("data/boom.db"));
        assertThrows(IllegalStateException.class, () -> DatabasePath.resolve("auto", root));
    }

    @Test void explicitPathWorksOutsideProject() {
        Path expected = directory.resolve("test.db");
        assertEquals(expected, DatabasePath.resolve(expected.toString(), directory));
        assertThrows(IllegalStateException.class, () -> DatabasePath.resolve("auto", directory));
    }
}
