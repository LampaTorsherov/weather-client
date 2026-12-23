package com.github.romanqed.weather;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.parallel.ResourceLock;
import org.junit.jupiter.api.parallel.Resources;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

final class MainTest {
    @Test
    void parsesArguments() {
        var args = Main.parseArgs(new String[]{"55.75", "-37.62", "3"});

        assertEquals(55.75, args.lat());
        assertEquals(-37.62, args.lon());
        assertEquals(3, args.limit());
    }

    @Test
    void rejectsWrongArgumentCount() {
        assertThrows(IllegalArgumentException.class,
                () -> Main.parseArgs(new String[]{"55.75", "37.62"}));
        assertThrows(IllegalArgumentException.class,
                () -> Main.parseArgs(new String[]{"55.75", "37.62", "3", "extra"}));
    }

    @Test
    void rejectsNonNumericArguments() {
        assertThrows(IllegalArgumentException.class,
                () -> Main.parseArgs(new String[]{"abc", "37.62", "3"}));
        assertThrows(IllegalArgumentException.class,
                () -> Main.parseArgs(new String[]{"55.75", "abc", "3"}));
        assertThrows(IllegalArgumentException.class,
                () -> Main.parseArgs(new String[]{"55.75", "37.62", "abc"}));
    }

    @Test
    void rejectsNonPositiveForecastLimit() {
        assertThrows(IllegalArgumentException.class,
                () -> Main.parseArgs(new String[]{"55.75", "37.62", "0"}));
        assertThrows(IllegalArgumentException.class,
                () -> Main.parseArgs(new String[]{"55.75", "37.62", "-1"}));
    }

    @Test
    void rejectsInvalidCoordinates() {
        assertThrows(IllegalArgumentException.class,
                () -> Main.parseArgs(new String[]{"NaN", "37.62", "3"}));
        assertThrows(IllegalArgumentException.class,
                () -> Main.parseArgs(new String[]{"91", "37.62", "3"}));
        assertThrows(IllegalArgumentException.class,
                () -> Main.parseArgs(new String[]{"55.75", "-181", "3"}));
    }

    @Test
    @ResourceLock(Resources.SYSTEM_OUT)
    void printsCurrentAndAverageForecastTemperature() {
        var json = """
                {
                  "fact": {"temp": -3},
                  "forecasts": [
                    {"parts": {"day": {"temp_avg": -2}}},
                    {"parts": {"day": {"temp_avg": 13}}},
                    {"parts": {"day": {"temp_avg": 100}}}
                  ]
                }
                """.strip();
        var client = new WeatherClient() {
            @Override
            public ApiResponse<Weather> get(double lat, double lon, int limit) {
                assertEquals(55.75, lat);
                assertEquals(37.62, lon);
                assertEquals(2, limit);
                return new ApiResponse<>(Weather.class, json);
            }

            @Override
            public void close() {
            }
        };

        var original = System.out;
        var buffer = new ByteArrayOutputStream();
        try (var output = new PrintStream(buffer, true, StandardCharsets.UTF_8)) {
            System.setOut(output);
            try {
                Main.handle(client, 55.75, 37.62, 2);
            } finally {
                System.setOut(original);
            }
        }

        var newline = System.lineSeparator();
        var expected = "Raw response:" + newline + json + newline
                + "Current temperature: -3 C" + newline
                + "Average forecast temperature: 5.5 C" + newline;
        assertEquals(expected, buffer.toString(StandardCharsets.UTF_8));
    }
}
