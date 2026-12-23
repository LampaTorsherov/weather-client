package com.github.romanqed.weather;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;

public final class HttpWeatherClient implements WeatherClient {
    static final URI YANDEX_API_URL = URI.create("https://api.weather.yandex.ru/v2/forecast");
    private static final String YANDEX_API_KEY_HEADER = "X-Yandex-Weather-Key";
    private static final String USER_AGENT_HEADER = "User-Agent";
    private static final String USER_AGENT = "WeatherCLI/1.0";
    private final HttpClient client;
    private final URI endpoint;
    private final String key;
    private final long timeout;

    public HttpWeatherClient(String key, long timeout) {
        this(key, timeout, YANDEX_API_URL);
    }

    HttpWeatherClient(String key, long timeout, URI endpoint) {
        if (endpoint.getHost() == null ||
                !("http".equals(endpoint.getScheme()) || "https".equals(endpoint.getScheme())) ||
                endpoint.getRawQuery() != null || endpoint.getRawFragment() != null || endpoint.getUserInfo() != null) {
            throw new IllegalArgumentException("Invalid weather API endpoint");
        }
        this.client = HttpClient.newHttpClient();
        this.endpoint = endpoint;
        this.key = key;
        this.timeout = timeout;
    }

    @Override
    public ApiResponse<Weather> get(double lat, double lon, int limit) {
        var uri = this.endpoint + "?lat=" + lat + "&lon=" + lon + "&limit=" + limit;
        var builder = HttpRequest.newBuilder()
                .GET()
                .uri(URI.create(uri))
                .header(YANDEX_API_KEY_HEADER, this.key)
                .header(USER_AGENT_HEADER, USER_AGENT);
        if (this.timeout > 0) {
            builder.timeout(Duration.ofMillis(this.timeout));
        }
        var request = builder.build();
        try {
            var response = this.client.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() != 200) {
                throw new IllegalStateException("Weather API returned HTTP " + response.statusCode());
            }
            return new ApiResponse<>(Weather.class, response.body());
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new RuntimeException("Weather API request interrupted", e);
        } catch (IOException e) {
            throw new RuntimeException("Cannot send request to weather api", e);
        }
    }

    @Override
    public void close() {
        this.client.close();
    }
}
