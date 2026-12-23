package com.github.romanqed.weather;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

final class WeatherServer implements AutoCloseable {
    private final WeatherClient client;
    private final HttpServer server;
    private final ExecutorService executor;

    WeatherServer(WeatherClient client, int port) throws IOException {
        this.client = client;
        this.server = HttpServer.create(new InetSocketAddress(port), 32);
        this.executor = Executors.newFixedThreadPool(8);
        server.setExecutor(executor);
        server.createContext("/", this::handle);
    }

    private static Main.Args parseQuery(String query) {
        if (query == null) {
            throw new IllegalArgumentException("Missing query");
        }
        var params = new HashMap<String, String>();
        for (var pair : query.split("&", -1)) {
            var parts = pair.split("=", 2);
            if (parts.length != 2 || params.putIfAbsent(
                    URLDecoder.decode(parts[0], StandardCharsets.UTF_8),
                    URLDecoder.decode(parts[1], StandardCharsets.UTF_8)) != null) {
                throw new IllegalArgumentException("Invalid query");
            }
        }
        if (!params.keySet().equals(java.util.Set.of("lat", "lon", "limit"))) {
            throw new IllegalArgumentException("Invalid query");
        }
        return Main.parseArgs(new String[]{params.get("lat"), params.get("lon"), params.get("limit")});
    }

    private static void respond(HttpExchange exchange, int status, Object body) throws IOException {
        var bytes = Util.GSON.toJson(body).getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", "application/json; charset=utf-8");
        exchange.sendResponseHeaders(status, bytes.length);
        exchange.getResponseBody().write(bytes);
    }

    void start() {
        server.start();
    }

    private void handle(HttpExchange exchange) throws IOException {
        try (exchange) {
            if (!exchange.getRequestMethod().equals("GET")) {
                exchange.getResponseHeaders().set("Allow", "GET");
                respond(exchange, 405, Map.of("error", "Method not allowed"));
                return;
            }
            switch (exchange.getRequestURI().getPath()) {
                case "/health" -> respond(exchange, 200, Map.of("status", "ok"));
                case "/weather" -> weather(exchange);
                default -> respond(exchange, 404, Map.of("error", "Not found"));
            }
        }
    }

    private void weather(HttpExchange exchange) throws IOException {
        Main.Args args;
        try {
            args = parseQuery(exchange.getRequestURI().getRawQuery());
        } catch (IllegalArgumentException e) {
            respond(exchange, 400, Map.of("error", "Expected valid lat, lon and positive limit"));
            return;
        }
        WeatherSummary summary;
        try {
            var response = client.get(args.lat(), args.lon(), args.limit());
            summary = WeatherSummary.from(response.value(), args.limit());
        } catch (RuntimeException e) {
            // Do not return or log upstream responses, headers or exception messages.
            respond(exchange, 502, Map.of("error", "Weather API unavailable or returned invalid data"));
            return;
        }
        respond(exchange, 200, summary);
    }

    @Override
    public void close() {
        server.stop(1);
        executor.shutdownNow();
    }
}
