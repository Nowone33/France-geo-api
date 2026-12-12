package fr.nowone.francegeoapi.infrastructure.client.meteo;

import fr.nowone.francegeoapi.infrastructure.client.meteo.dto.WeatherResponseDTO;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;

@Service
public class OpenMeteoImportClient {

    private final WebClient webClient;
    private static final Logger LOGGER = LoggerFactory.getLogger(OpenMeteoImportClient.class);

    public OpenMeteoImportClient(WebClient.Builder webClientBuilder) {
        this.webClient = webClientBuilder.baseUrl("https://api.open-meteo.com").build();
    }

    public WeatherResponseDTO getWeather(double latitude, double longitude) {

        try{
            return webClient.get()
                    .uri(uriBuilder -> uriBuilder
                            .path("/v1/forecast")
                            .queryParam("latitude", latitude)
                            .queryParam("longitude", longitude)
                            .queryParam("current", "temperature_2m,wind_speed_10m,weather_code,is_day,rain,snowfall,visibility")
                            .queryParam("timezone", "Europe/Paris")
                            .build())
                    .retrieve()
                    .bodyToMono(WeatherResponseDTO.class)
                    .block();
        }catch (Exception ex){
            LOGGER.error("[X] Erreur critique lors de la récupération de la meteo: {}", ex.getMessage());
        }
        return null;
    }
}
