package com.github.romanqed.weather;

public interface WeatherClient extends AutoCloseable {
    ApiResponse<Weather> get(double lat, double lon, int limit);
}
