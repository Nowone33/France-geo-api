package fr.nowone.francegeoapi.domain.ports.secondary;

import fr.nowone.francegeoapi.domain.model.TypeAlert;
import fr.nowone.francegeoapi.domain.model.WeatherAlert;

import java.util.Optional;
import java.util.UUID;

public interface WeatherAlertSecondaryPort {
    void save(WeatherAlert alert);
    Optional<WeatherAlert> findByUserIdAndCommuneCodeAndTypeAlert(UUID userId, String communeCode, TypeAlert type);
    void delete(WeatherAlert alert);
}
