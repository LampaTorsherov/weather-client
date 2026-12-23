package com.github.romanqed.weather;

import java.nio.file.Files;
import java.nio.file.Path;

public record Config(String key, long timeout) {
    private static final String YANDEX_API_KEY = "YANDEX_WEATHER_API_KEY";
    private static final long DEFAULT_API_TIMEOUT = 5000;

    public static Config load(String path) {
        if (Files.exists(Path.of(path))) {
            return Util.parseFile(path, Config.class);
        }
        return new Config(System.getenv(YANDEX_API_KEY), DEFAULT_API_TIMEOUT);
    }

    public Config {
        if (key == null || key.isBlank()) {
            throw new IllegalArgumentException("Invalid api key");
        }
        key = key.strip();
        if (timeout < 0) {
            timeout = 0;
        }
    }
}
