package com.github.romanqed.weather;

import com.google.gson.Gson;

import java.io.FileReader;
import java.io.IOException;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;

final class Util {
    static Gson GSON = new Gson();

    static <T> T parseString(String str, Class<T> type) {
        return GSON.fromJson(str, type);
    }

    static <T> T parseFile(String path, Class<T> type) {
        try (var reader = new FileReader(path, StandardCharsets.UTF_8)) {
            return GSON.fromJson(reader, type);
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }
}
