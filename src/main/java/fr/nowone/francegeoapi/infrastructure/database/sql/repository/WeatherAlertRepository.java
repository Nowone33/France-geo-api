package fr.nowone.francegeoapi.infrastructure.database.sql.repository;

import fr.nowone.francegeoapi.domain.model.TypeAlert;
import fr.nowone.francegeoapi.infrastructure.database.sql.entity.WeatherAlertEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface WeatherAlertRepository extends JpaRepository<WeatherAlertEntity, UUID> {
    Optional<WeatherAlertEntity> findByUserIdAndCommuneCode(UUID userId, String communeCode);
    Optional<WeatherAlertEntity> findByUserIdAndCommuneCodeAndTypeAlert(UUID user_id, String communeCode, TypeAlert typeAlert);
    List<WeatherAlertEntity> findByIsActiveTrue();
}
