package fr.nowone.francegeoapi.infrastructure.adapters;

import fr.nowone.francegeoapi.domain.model.TypeAlert;
import fr.nowone.francegeoapi.domain.model.WeatherAlert;
import fr.nowone.francegeoapi.domain.ports.secondary.WeatherAlertSecondaryPort;
import fr.nowone.francegeoapi.infrastructure.database.sql.entity.WeatherAlertEntity;
import fr.nowone.francegeoapi.infrastructure.database.sql.repository.WeatherAlertRepository;
import fr.nowone.francegeoapi.infrastructure.mapper.AlertMapper;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;
import java.util.UUID;

@Component
public class WeatherAlertAdapter implements WeatherAlertSecondaryPort {

    private final WeatherAlertRepository repository;
    private final AlertMapper mapper;

    public WeatherAlertAdapter(WeatherAlertRepository repository, AlertMapper mapper) {
        this.repository = repository;
        this.mapper = mapper;
    }

    @Override
    @Transactional
    public void save(WeatherAlert alert) {
        WeatherAlertEntity entity = mapper.toEntity(alert);
        repository.save(entity);
    }

    @Override
    @Transactional
    public Optional<WeatherAlert> findByUserIdAndCommuneCodeAndTypeAlert(UUID userId, String communeCode, TypeAlert type) {
        Optional<WeatherAlertEntity> entity = repository.findByUserIdAndCommuneCodeAndTypeAlert(userId, communeCode, type);
        return entity.map(mapper::toDomain);
    }

    @Override
    @Transactional
    public void delete(WeatherAlert alert) {
        WeatherAlertEntity entity = mapper.toEntity(alert);
        repository.delete(entity);
    }
}
