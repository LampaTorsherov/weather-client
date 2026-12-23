package com.github.romanqed.weather;

import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

@Tag("integration")
final class HttpWeatherClientIntegrationTest {
    private static final String RESPONSE = """
            {"fact":{"temp":-3},"forecasts":[
              {"parts":{"day":{"temp_avg":-2}}},
              {"parts":{"day":{"temp_avg":13}}},
              {"parts":{"day":{"temp_avg":100}}}
            ]}
            """;
    private final AtomicInteger status = new AtomicInteger(200);
    private final AtomicReference<String> request = new AtomicReference<>();
    private final AtomicReference<String> header = new AtomicReference<>();
    private HttpServer server;
    private URI endpoint;

    @BeforeEach
    void startStub() throws IOException {
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/v2/forecast", exchange -> {
            try (exchange) {
                request.set(exchange.getRequestMethod() + " " + exchange.getRequestURI());
                header.set(exchange.getRequestHeaders().getFirst("X-Yandex-Weather-Key"));
                var body = RESPONSE.getBytes(StandardCharsets.UTF_8);
                exchange.getResponseHeaders().set("Content-Type", "application/json");
                exchange.sendResponseHeaders(status.get(), body.length);
                exchange.getResponseBody().write(body);
            }
        });
        server.start();
        endpoint = URI.create("http://127.0.0.1:" + server.getAddress().getPort() + "/v2/forecast");
    }

    @AfterEach
    void stopStub() {
        server.stop(0);
    }

    @Test
    void sendsAuthenticatedRequestAndProcessesForecast() {
        try (var client = new HttpWeatherClient("fixture", 2000, endpoint)) {
            var response = client.get(55.75, 37.62, 2);
            var summary = WeatherSummary.from(response.value(), 2);

            assertEquals("GET /v2/forecast?lat=55.75&lon=37.62&limit=2", request.get());
            assertEquals("fixture", header.get());
            assertEquals(RESPONSE, response.data());
            assertEquals(-3, summary.currentTemperature());
            assertEquals(5.5, summary.averageForecastTemperature());
            assertEquals(2, summary.forecastDays());
        }
    }

    @Test
    void rejectsUnsuccessfulUpstreamResponse() {
        status.set(403);
        try (var client = new HttpWeatherClient("fixture", 2000, endpoint)) {
            var error = assertThrows(IllegalStateException.class, () -> client.get(55.75, 37.62, 2));
            assertEquals("Weather API returned HTTP 403", error.getMessage());
        }
    }
}
