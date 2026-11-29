package ru.daniel.boom;

import org.junit.jupiter.api.Test;
import java.nio.file.Path;
import java.nio.file.Files;
import static org.junit.jupiter.api.Assertions.assertEquals;

class SharedAlgorithmTests {
    @Test void sharedScenarios() throws Exception {
        Path file = Path.of("../python/scenarios.tsv");
        if (!Files.exists(file)) file = Path.of("python/scenarios.tsv");
        assertEquals(31, SharedAlgorithmCheck.verify(file));
    }

    @Test void assignmentProperties() {
        SharedAlgorithmCheck.verifyAssignment();
    }
}
