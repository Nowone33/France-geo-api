package fr.nowone.francegeoapi.domain.model;

import com.fasterxml.jackson.databind.annotation.JsonDeserialize;
import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import org.immutables.value.Value;

import javax.annotation.Nullable;
import java.time.LocalDateTime;
import java.util.UUID;

@Value.Immutable
@JsonSerialize(as = ImmutableWeatherAlert.class)
@JsonDeserialize(as = ImmutableWeatherAlert.class)
public interface WeatherAlert {
    @Nullable
    UUID getId();
    UserMetier getUser();
    String getCommuneCode();
    TypeAlert getTypeAlert();
    double getThresholdValue();
    @Value.Default
    default boolean isActive(){return true;}
    @Nullable
    LocalDateTime getLastTriggeredAt();
}
