package fr.nowone.francegeoapi.api.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.databind.annotation.JsonDeserialize;
import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import fr.nowone.francegeoapi.domain.model.Geometrie;
import org.immutables.value.Value;

@Value.Immutable
@JsonSerialize(as = ImmutablePositionCommuneResponse.class)
@JsonDeserialize(as = ImmutablePositionCommuneResponse.class)
@JsonIgnoreProperties(ignoreUnknown = true)
public interface PositionCommuneResponse {
    String getCode();
    String getNom();
    Geometrie getCentre();
}

