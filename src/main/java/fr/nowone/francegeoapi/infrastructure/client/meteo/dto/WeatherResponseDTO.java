package fr.nowone.francegeoapi.infrastructure.client.meteo.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.io.Serializable;

@JsonIgnoreProperties(ignoreUnknown = true)
public record WeatherResponseDTO(
        double latitude,
        double longitude,
        @JsonProperty("current") CurrentWeather current
) implements Serializable {

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record CurrentWeather(
            @JsonProperty("temperature_2m") double temperature,
            @JsonProperty("wind_speed_10m") double windspeed,
            @JsonProperty("weather_code") int weathercode,
            @JsonProperty("is_day") int isDay,
            double rain,
            double snowfall,
            double visibility,
            String time
    ) implements Serializable {}
}
