package com.github.romanqed.weather;

import java.net.URI;

public class Main {
    private static final String CONFIG = "config.json";

    public static void main(String[] args) {
        try {
            var config = Config.load(CONFIG);
            if (args.length == 1 && args[0].equals("serve")) {
                serve(config);
                return;
            }
            var in = parseArgs(args);
            try (var client = createClient(config)) {
                handle(client, in.lat, in.lon, in.limit);
            }
        } catch (Exception e) {
            // Do not print possible credentials embedded in HTTP exceptions.
            System.err.println("Weather client failed. Check configuration, arguments and API access.");
            System.exit(1);
        }
    }

    private static HttpWeatherClient createClient(Config config) {
        var url = System.getenv("YANDEX_WEATHER_API_URL");
        var endpoint = url == null || url.isBlank() ? HttpWeatherClient.YANDEX_API_URL : URI.create(url);
        return new HttpWeatherClient(config.key(), config.timeout(), endpoint);
    }

    private static void serve(Config config) throws Exception {
        var rawPort = System.getenv("WEATHER_PORT");
        var port = rawPort == null || rawPort.isBlank() ? 8080 : Integer.parseInt(rawPort);
        if (port < 1 || port > 65535) {
            throw new IllegalArgumentException("Invalid server port");
        }
        var client = createClient(config);
        try {
            var server = new WeatherServer(client, port);
            Runtime.getRuntime().addShutdownHook(new Thread(() -> {
                server.close();
                client.close();
            }));
            server.start();
            System.out.println("Weather API listening on port " + port);
        } catch (Exception e) {
            client.close();
            throw e;
        }
    }

    static void handle(WeatherClient client, double lat, double lon, int limit) {
        var resp = client.get(lat, lon, limit);
        System.out.println("Raw response:");
        System.out.println(resp.data());
        var summary = WeatherSummary.from(resp.value(), limit);
        System.out.println("Current temperature: " + summary.currentTemperature() + " C");
        System.out.println("Average forecast temperature: " + summary.averageForecastTemperature() + " C");
    }

    static Args parseArgs(String[] args) {
        if (args.length != 3) {
            throw new IllegalArgumentException("Invalid arguments: got " + args.length + ", expected 3");
        }
        try {
            return new Args(Double.parseDouble(args[0]), Double.parseDouble(args[1]), Integer.parseInt(args[2]));
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Invalid numeric argument", e);
        }
    }

    record Args(double lat, double lon, int limit) {
        Args {
            if (!Double.isFinite(lat) || lat < -90 || lat > 90) {
                throw new IllegalArgumentException("Invalid latitude");
            }
            if (!Double.isFinite(lon) || lon < -180 || lon > 180) {
                throw new IllegalArgumentException("Invalid longitude");
            }
            if (limit <= 0) {
                throw new IllegalArgumentException("Invalid forecast limit");
            }
        }
    }
}
