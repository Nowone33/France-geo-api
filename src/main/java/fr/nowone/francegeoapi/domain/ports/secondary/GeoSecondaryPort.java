package fr.nowone.francegeoapi.domain.ports.secondary;

import fr.nowone.francegeoapi.domain.model.Geometrie;
import fr.nowone.francegeoapi.domain.model.PointCoordonnee;
import fr.nowone.francegeoapi.domain.model.ZoneGeographique;

import java.util.List;
import java.util.Map;
import java.util.Optional;

public interface GeoSecondaryPort {
    ZoneGeographique findCommuneAtPoint(String type, PointCoordonnee point);
    List<ZoneGeographique> findAllRegions(String type);
    List<ZoneGeographique> findChildren(String parentCode, String type);
    void updateAllPopulation();
    void save(ZoneGeographique zoneGeographique);
    List<ZoneGeographique> findAllByType(String type);
    Optional<ZoneGeographique> findByCode(String code);
    void updateCentresBulk(Map<String, Geometrie> centresByCommuneCode);
}
