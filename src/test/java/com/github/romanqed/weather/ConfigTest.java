package com.github.romanqed.weather;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

final class ConfigTest {
    @Test
    void stripsWhitespaceFromKey() {
        var config = new Config("  test-key  ", 1234);

        assertEquals("test-key", config.key());
        assertEquals(1234L, config.timeout());
    }

    @Test
    void rejectsMissingAndBlankKeys() {
        assertThrows(IllegalArgumentException.class, () -> new Config(null, 5000));
        assertThrows(IllegalArgumentException.class, () -> new Config("", 5000));
        assertThrows(IllegalArgumentException.class, () -> new Config("  ", 5000));
    }

    @Test
    void normalizesNegativeTimeout() {
        assertEquals(0L, new Config("test-key", -1).timeout());
    }

    @Test
    void loadsConfigurationFromFile(@TempDir Path directory) throws IOException {
        var path = directory.resolve("config.json");
        Files.writeString(path, """
                {"key":"test-key","timeout":2500}
                """);

        var config = Config.load(path.toString());

        assertEquals("test-key", config.key());
        assertEquals(2500L, config.timeout());
    }
}
