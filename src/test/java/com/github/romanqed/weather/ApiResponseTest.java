package com.github.romanqed.weather;

import com.google.gson.JsonSyntaxException;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

final class ApiResponseTest {
    private static final String JSON = """
            {
              "fact": {"temp": -5},
              "forecasts": [
                {"parts": {"day": {"temp_avg": -2}}},
                {"parts": {"day": {"temp_avg": 4}}}
              ]
            }
            """;

    @Test
    void preservesRawResponse() {
        var response = new ApiResponse<>(Weather.class, JSON);

        assertEquals(JSON, response.data());
    }

    @Test
    void deserializesWeatherResponse() {
        var weather = new ApiResponse<>(Weather.class, JSON).value();

        assertEquals(-5, weather.fact.temp.intValue());
        assertEquals(2, weather.forecasts.length);
        assertEquals(-2, weather.forecasts[0].parts.day.tempAvg.intValue());
        assertEquals(4, weather.forecasts[1].parts.day.tempAvg.intValue());
    }

    @Test
    void cachesDeserializedValue() {
        var response = new ApiResponse<>(Weather.class, JSON);

        assertSame(response.value(), response.value());
    }

    @Test
    void rejectsMalformedJson() {
        var response = new ApiResponse<>(Weather.class, "{");

        assertThrows(JsonSyntaxException.class, response::value);
    }
}
