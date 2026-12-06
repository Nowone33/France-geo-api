package fr.nowone.francegeoapi.domain.model;

import com.fasterxml.jackson.databind.annotation.JsonDeserialize;
import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import org.immutables.value.Value;

import javax.annotation.Nullable;
import java.util.List;

@Value.Immutable
@JsonSerialize(as = ImmutableZoneGeographique.class)
@JsonDeserialize(as = ImmutableZoneGeographique.class)
public interface ZoneGeographique {
    @Nullable
    String getId();
    String getCode();
    String getNom();
    String getType();
    @Nullable
    String getParentCode();
    @Nullable
    Geometrie getGeometrie();
    @Nullable
    Long getPopulation();
    @Nullable
    Geometrie getCentre();

    /**
     * Extrait les coordonnées [latitude, longitude] du centre sous forme de PointCoordonnee.
     * En GeoJSON standard, coordinates = [longitude, latitude].
     * Cette méthode inverse l'ordre pour fournir latitude/longitude directement consommable par Open-Meteo.
     */
    default PointCoordonnee extractCenterPoint() {
        if (getCentre() != null && getCentre().getCoordinates() instanceof List<?> list && list.size() >= 2) {
            double lon = ((Number) list.get(0)).doubleValue();
            double lat = ((Number) list.get(1)).doubleValue();
            return ImmutablePointCoordonnee.builder().longitude(lon).latitude(lat).build();
        }
        return null;
    }
}
