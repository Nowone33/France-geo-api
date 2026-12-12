package fr.nowone.francegeoapi.domain.service;

import fr.nowone.francegeoapi.infrastructure.client.meteo.OpenMeteoImportClient;
import fr.nowone.francegeoapi.infrastructure.client.meteo.dto.WeatherResponseDTO;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;

@Service
public class WeatherService {

    private final OpenMeteoImportClient openMeteoClient;

    public WeatherService(OpenMeteoImportClient openMeteoClient) {
        this.openMeteoClient = openMeteoClient;
    }

    @Cacheable(value = "weatherCache", key="#communeCode")
    public WeatherResponseDTO getWeatherForCommune(String communeCode, double lat, double lon){
        //return exécuté uniquement si les données ne sont pas en cache
        return openMeteoClient.getWeather(lat, lon);
    }
}
