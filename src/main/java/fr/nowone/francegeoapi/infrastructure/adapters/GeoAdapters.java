package fr.nowone.francegeoapi.infrastructure.adapters;

import fr.nowone.francegeoapi.domain.model.Geometrie;
import fr.nowone.francegeoapi.domain.model.PointCoordonnee;
import fr.nowone.francegeoapi.domain.model.ZoneGeographique;
import fr.nowone.francegeoapi.domain.ports.secondary.GeoSecondaryPort;
import fr.nowone.francegeoapi.infrastructure.database.mongo.entity.ZoneGeographiqueEntity;
import fr.nowone.francegeoapi.infrastructure.database.mongo.repository.ZoneRepository;
import fr.nowone.francegeoapi.infrastructure.mapper.ZoneGeographiqueMapper;
import org.bson.Document;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.mongodb.core.BulkOperations;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.aggregation.Aggregation;
import org.springframework.data.mongodb.core.aggregation.AggregationResults;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.Optional;

@Component
public class GeoAdapters implements GeoSecondaryPort {

    private final MongoTemplate mongoTemplate;
    private final ZoneRepository  zoneRepository;
    private final ZoneGeographiqueMapper mapper;
    private static final Logger LOGGER = LoggerFactory.getLogger(GeoAdapters.class);

    public GeoAdapters(ZoneRepository zoneRepository,  ZoneGeographiqueMapper mapper, MongoTemplate mongoTemplate) {
        this.zoneRepository = zoneRepository;
        this.mapper = mapper;
        this.mongoTemplate = mongoTemplate;
    }

    @Override
    public ZoneGeographique findCommuneAtPoint(String type, PointCoordonnee point) {

        ZoneGeographiqueEntity entity = zoneRepository
                .findAt(type, point.getLongitude(), point.getLatitude())
                .orElse(null);
        return mapper.toDomain(entity);
    }

    @Override
    public Optional<ZoneGeographique> findByCode(String code) {
        Optional<ZoneGeographiqueEntity> entity = zoneRepository.findByCode(code);
        return entity.map(mapper::toDomain);
    }

    @Override
    public List<ZoneGeographique> findAllRegions(String type) {
        List<ZoneGeographiqueEntity> entities = zoneRepository.findByType(type);
        return entities.stream().map(mapper::toDomain).toList();
    }

    @Override
    public List<ZoneGeographique> findChildren(String parentCode, String type) {
        List<ZoneGeographiqueEntity> entities = zoneRepository.findByParentCodeAndType(parentCode, type);
        return entities.stream().map(mapper::toDomain).toList();
    }

    public void updateAllPopulation(){
        updateLevel("COMMUNE", "DEPARTEMENT");

        LOGGER.info("Fin du calcul Département. lancement du calcul dans les régions. ");
        updateLevel("DEPARTEMENT", "REGION");
    }


    private void updateLevel(String childType, String parentType){

        Aggregation aggregation = Aggregation.newAggregation(
                Aggregation.match(Criteria.where("type").is(childType)),
                Aggregation.group("parentCode").sum("population").as("totalPopulation")
        );

        AggregationResults<Document> results = mongoTemplate.aggregate(
                aggregation, "zones", Document.class
        );
        LOGGER.info("Nombre de résultats pour childType : {} : {}", childType, results.getMappedResults().size());

        for(Document document : results){
            String parentCode= document.getString("_id"); // L'ID du groupe est le parentCode
            Long total = document.get("totalPopulation", Long.class);
            LOGGER.info("Parent: {} - Population: {}", document.get("_id"), document.get("totalPopulation"));
            if(parentCode != null){
                Query query = new Query(Criteria.where("code").is(parentCode).and("type").is(parentType));
                Update update = new Update().set("population", total);
                mongoTemplate.updateFirst(query, update, "zones");
            }
        }
    }

    @Override
    public List<ZoneGeographique> findAllByType(String type){
        List<ZoneGeographiqueEntity> entities = zoneRepository.findByType(type);
        return entities.stream().map(mapper::toDomain).toList();
    }

    @Override
    public void save(ZoneGeographique zone) {
        ZoneGeographiqueEntity entity = mapper.toEntity(zone);
        zoneRepository.save(entity);
    }

    @Override
    public void updateCentresBulk(Map<String, Geometrie> centresByCommuneCode){
        if(centresByCommuneCode.isEmpty()){
            return;
        }

        // UNORDERD car pas de dépendances entre l'ordre de mise à jour des communes.
        BulkOperations bulkOps = mongoTemplate.bulkOps(
                BulkOperations.BulkMode.UNORDERED,
                ZoneGeographiqueEntity.class
        );

        centresByCommuneCode.forEach((codeCommune, centreGeo) -> {
            Query query = Query.query(Criteria.where("code").is(codeCommune).and("type").is("COMMUNE"));
            Update update = new Update().set("centre", mapper.toEntity(centreGeo));
            bulkOps.updateOne(query, update);
        });

        bulkOps.execute();
        LOGGER.info("[OK] Bulk update de {} centres de communes exécuté avec succès.", centresByCommuneCode.size());
    }

}
