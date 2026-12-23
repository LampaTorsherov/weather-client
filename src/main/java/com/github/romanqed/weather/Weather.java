package com.github.romanqed.weather;

import com.google.gson.annotations.SerializedName;

public final class Weather {
    public Fact fact;
    public Forecast[] forecasts;

    public static final class Fact {
        public Integer temp;
    }

    public static final class Forecast {
        public Parts parts;
    }

    public static final class Parts {
        public Day day;
    }

    public static final class Day {
        @SerializedName("temp_avg")
        public Integer tempAvg;
    }
}
