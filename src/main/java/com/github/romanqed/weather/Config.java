package com.github.romanqed.weather;

import java.nio.file.Files;
import java.nio.file.Path;

public record Config(String key, long timeout) {
    private static final String YANDEX_API_KEY = "YANDEX_WEATHER_API_KEY";
    private static final String YANDEX_API_TIMEOUT_KEY = "YANDEX_WEATHER_API_TIMEOUT";
    private static final long DEFAULT_API_TIMEOUT = 5000;

    public Config {
        if (key == null || key.isBlank()) {
            throw new IllegalArgumentException("Invalid api key");
        }
        key = key.strip();
        if (timeout < 0) {
            timeout = 0;
        }
    }

    private static long getApiTimeout() {
        var raw = System.getenv(YANDEX_API_TIMEOUT_KEY);
        if (raw == null || raw.isBlank()) {
            return DEFAULT_API_TIMEOUT;
        }
        return Long.parseLong(raw.strip());
    }

    public static Config load(String path) {
        if (Files.exists(Path.of(path))) {
            return Util.parseFile(path, Config.class);
        }
        return new Config(System.getenv(YANDEX_API_KEY), getApiTimeout());
    }

    @Override
    public String toString() {
        return "Config[key=<redacted>, timeout=" + timeout + "]";
    }
}
