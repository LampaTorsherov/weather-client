package com.github.romanqed.weather;

import java.util.Objects;

record WeatherSummary(int currentTemperature, double averageForecastTemperature, int forecastDays) {
    static WeatherSummary from(Weather weather, int limit) {
        var current = Objects.requireNonNull(weather.fact.temp);
        var count = Math.min(weather.forecasts.length, limit);
        if (count <= 0) {
            throw new IllegalArgumentException("No forecast data");
        }
        double sum = 0;
        for (int i = 0; i < count; i++) {
            sum += Objects.requireNonNull(weather.forecasts[i].parts.day.tempAvg);
        }
        return new WeatherSummary(current, sum / count, count);
    }
}
