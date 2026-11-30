package ru.daniel.boom;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import java.nio.file.Files;
import java.io.IOException;

@SpringBootTest
class BoomApplicationTests {
    @DynamicPropertySource
    static void database(DynamicPropertyRegistry registry) throws IOException {
        var directory = Files.createTempDirectory("boom-context-");
        var file = directory.resolve("test.db");
        directory.toFile().deleteOnExit();
        file.toFile().deleteOnExit();
        registry.add("boom.database.path", file::toString);
    }
    @Test void contextLoads() { }
}
