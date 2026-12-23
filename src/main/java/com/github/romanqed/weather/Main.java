package com.github.romanqed.weather;

import java.util.Arrays;

public class Main {
    private static final String CONFIG = "config.json";

    static void main(String[] args) {
        Config config = null;
        Args in = null;
        try {
            config = Config.load(CONFIG);
            in = parseArgs(args);
        } catch (Exception e) {
            System.err.println(e.getMessage());
            System.exit(1);
        }
        try (var client = new HttpWeatherClient(config.key(), config.timeout())) {
            handle(client, in.lat, in.lon, in.limit);
        }
    }

    static void handle(WeatherClient client, double lat, double lon, int limit) {
        var resp = client.get(lat, lon, limit);
        System.out.println("Raw response:");
        System.out.println(resp.data());
        var weather = resp.value();
        var current = weather.fact.temp;
        var average = Arrays.stream(weather.forecasts)
                .limit(limit)
                .mapToInt(f -> f.parts.day.tempAvg)
                .average()
                .orElseThrow();
        System.out.println("Current temperature: " + current + " C");
        System.out.println("Average forecast temperature: " + average + " C");
    }

    static Args parseArgs(String[] args) {
        if (args.length != 3) {
            throw new IllegalArgumentException("Invalid arguments: got " + args.length + ", expected 3");
        }
        try {
            var lat = Double.parseDouble(args[0]);
            var lon = Double.parseDouble(args[1]);
            var limit = Integer.parseInt(args[2]);
            return new Args(lat, lon, limit);
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Invalid argument: " + e.getMessage());
        }
    }

    record Args(double lat, double lon, int limit) {
        Args {
            if (limit <= 0) {
                throw new IllegalArgumentException("Invalid forecast limit");
            }
        }
    }
}
