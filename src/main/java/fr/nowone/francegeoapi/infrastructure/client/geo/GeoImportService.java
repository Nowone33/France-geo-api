package fr.nowone.francegeoapi.infrastructure.client.geo;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.type.CollectionType;
import fr.nowone.francegeoapi.api.dto.*;
import fr.nowone.francegeoapi.domain.model.Geometrie;
import fr.nowone.francegeoapi.domain.model.ImmutableZoneGeographique;
import fr.nowone.francegeoapi.domain.model.ZoneGeographique;
import fr.nowone.francegeoapi.domain.ports.secondary.GeoSecondaryPort;
import fr.nowone.francegeoapi.infrastructure.client.geo.dto.GouvFeatureCollectionResponse;
import fr.nowone.francegeoapi.infrastructure.config.RabbitMQConfig;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;

import java.util.List;
import java.util.Map;

import java.util.stream.Collectors;

@Service
public class GeoImportService {

    private final WebClient webClient;
    private final GeoSecondaryPort geoSecondaryPort;
    private final ObjectMapper objectMapper;
    private final RabbitTemplate rabbitTemplate;
    private static final Logger LOGGER = LoggerFactory.getLogger(GeoImportService.class);
    private static final String DEPARTEMENT = "DEPARTEMENT";

    public GeoImportService(WebClient webClient, GeoSecondaryPort geoSecondaryPort, ObjectMapper objectMapper, RabbitTemplate rabbitTemplate) {
        this.webClient = webClient;
        this.geoSecondaryPort = geoSecondaryPort;
        this.objectMapper = objectMapper;
        this.rabbitTemplate = rabbitTemplate;
    }


    public void importRegions()  {
        try{
            //1 Appel API
            LOGGER.info("[!] Appel à l'API pour les régions...");
            String rawJson = webClient.get()
                    .uri("https://raw.githubusercontent.com/gregoiredavid/france-geojson/master/regions-version-simplifiee.geojson")
                    .retrieve()
                    .bodyToMono(String.class)
                    .block();

            GouvFeatureCollectionResponse response = objectMapper.readValue(rawJson, GouvFeatureCollectionResponse.class);

            if(response != null && response.getFeatures() != null) {
                LOGGER.info("[OK] {}  régions récupérées.", response.getFeatures().size());

                response.getFeatures().forEach(feature -> {
                    JsonNode props = feature.getProperties();

                    Geometrie geoMap = objectMapper.convertValue(feature.getGeometry(), Geometrie.class);
                    ZoneGeographique zone = ImmutableZoneGeographique.builder()
                            .nom(props.get("nom").asText())
                            .code(props.get("code").asText())
                            .type("REGION")
                            .geometrie(geoMap)
                            .build();

                    geoSecondaryPort.save(zone);

                });

                // On lance l'ordre de mission pour les départements de cette région
                ImportMessage message = ImmutableImportMessage.builder()
                        .type("DEPARTEMENT")
                        .build();

                rabbitTemplate.convertAndSend(
                        RabbitMQConfig.IMPORT_EXCHANGE,
                        RabbitMQConfig.IMPORT_ROUTING_KEY,
                        message
                );
            }
        } catch (Exception ex) {
            LOGGER.error("[X] Erreur critique lors de l'importation des régions : {} ",ex.getMessage());
        }
    }

    public void importDepartments()  {
        String url = "https://raw.githubusercontent.com/gregoiredavid/france-geojson/master/departements-version-simplifiee.geojson";
        try {
            LOGGER.info("[!] Appel à l'API GIT HUB pour les coordonnées départements...");
            String geoJsonRaw = webClient.get()
                    .uri(url)
                    .retrieve()
                    .bodyToMono(String.class)
                    .block();

            GouvFeatureCollectionResponse geoSource = objectMapper.readValue(geoJsonRaw, GouvFeatureCollectionResponse.class);

            // Création d'un index (Code -> Geométrie)
            Map<String, JsonNode> geoMap = geoSource.getFeatures().stream()
                    .collect(Collectors.toMap(
                            dep -> dep.getProperties().get("code").asText(),
                            GouvFeature::getGeometry
                    ));

            //Récupération des départements contenant le code région sur l'api gouv
            String officialRaw = webClient.get()
                    .uri("https://geo.api.gouv.fr/departements")
                    .retrieve()
                    .bodyToMono(String.class)
                    .block();

            JsonNode departementsOfficiels = objectMapper.readTree(officialRaw);

            //Croisement des données
            for(JsonNode node:  departementsOfficiels) {
                String code = node.get("code").asText();
                ZoneGeographique depts;


                if(geoMap.containsKey(code)){
                    Geometrie geometry = objectMapper.convertValue(geoMap.get(code), Geometrie.class);
                    depts = ImmutableZoneGeographique.builder()
                            .code(code)
                            .nom(node.get("nom").asText())
                            .type("DEPARTEMENT")
                            .parentCode(node.get("codeRegion").asText())
                            .geometrie(geometry)
                            .build();

                } else {
                    depts = ImmutableZoneGeographique.builder()
                            .code(code)
                            .nom(node.get("nom").asText())
                            .type("DEPARTEMENT")
                            .parentCode(node.get("codeRegion").asText())
                            .build();
                }

                geoSecondaryPort.save(depts);

                // Lancement de l'appel des communes
                ImportMessage message = ImmutableImportMessage.builder()
                        .type("COMMUNE")
                        .parentCode(code)
                        .build();

                rabbitTemplate.convertAndSend(
                        RabbitMQConfig.IMPORT_EXCHANGE,
                        RabbitMQConfig.IMPORT_ROUTING_KEY,
                        message
                );
            }
        } catch (Exception ex){
            LOGGER.error("[X] Erreur critique lors du croisement des données des départements: {}", ex.getMessage());
        }
    }

    public void importCommunes(String codeDepartement)  {
        String url = "https://geo.api.gouv.fr/departements/" + codeDepartement + "/communes?format=geojson&geometry=contour";

        try {
            LOGGER.info("[!] Appel à l'API gouv pour les communes...");
            String  jsonRaw = webClient.get()
                    .uri(url)
                    .retrieve()
                    .bodyToMono(String.class)
                    .block();

            GouvFeatureCollectionResponse response = objectMapper.readValue(jsonRaw, GouvFeatureCollectionResponse.class);

            if(response != null && response.getFeatures() != null){
                LOGGER.info("[OK] {} communes récupérées.", response.getFeatures().size());
                response.getFeatures().forEach(feature -> {

                    JsonNode props = feature.getProperties();
                    Geometrie geoMap = objectMapper.convertValue(feature.getGeometry(), Geometrie.class);

                     ZoneGeographique commune = ImmutableZoneGeographique.builder()
                             .nom(props.get("nom").asText())
                             .code(props.get("code").asText())
                             .type("COMMUNE")
                             .parentCode(codeDepartement)
                             .geometrie(geoMap)
                             .population(props.has("population")?props.get("population").asLong() : 0L)
                             .build();

                    geoSecondaryPort.save(commune);
                });
            }

        }catch (Exception ex){
            LOGGER.error("[X] Erreur critique lors de la récupération des communes: {} ", ex.getMessage());
        }
    }

    public void retrieveDeptsAndUpdate() {
        List<ZoneGeographique> depts = geoSecondaryPort.findAllByType(DEPARTEMENT);
        LOGGER.info("[!] Lancement de la mise à jour des centres pour les {} départements...", depts.size());
        depts.forEach(dept -> {
            // Lancement de l'appel pour mise à jour des communes avec leur position
            ImportMessage message = ImmutableImportMessage.builder()
                    .type("POSITION")
                    .parentCode(dept.getCode())
                    .build();

            rabbitTemplate.convertAndSend(
                    RabbitMQConfig.IMPORT_EXCHANGE,
                    RabbitMQConfig.IMPORT_ROUTING_KEY,
                    message
            );
        });
    }

    public void updateCentresForDepartement(String codeDept){
        //GET https://geo.api.gouv.fr/departements/{codeDepartement}/communes?fields=code,nom,centre
        String url = "https://geo.api.gouv.fr/departements/" + codeDept + "/communes?fields=code,nom,centre";

        try{
            String jsonRaw = webClient.get()
                    .uri(url)
                    .retrieve()
                    .bodyToMono(String.class)
                    .block();
            CollectionType listType = objectMapper.getTypeFactory().constructCollectionType(List.class, PositionCommuneResponse.class);

            List<PositionCommuneResponse> centresCommunes = objectMapper.readValue(jsonRaw, listType);
            if(centresCommunes != null && !centresCommunes.isEmpty()){
                // Filtrer les communes avec un centre et créer une Map [ Code -> Geometrie ]
                Map<String, Geometrie> mapCentres = centresCommunes.stream()
                        .filter( commune -> commune.getCentre() != null)
                        .collect(Collectors.toMap(
                                PositionCommuneResponse::getCode,
                                PositionCommuneResponse::getCentre,
                                (existing, replacement) -> existing
                        ));

                geoSecondaryPort.updateCentresBulk(mapCentres);
            }
        } catch (Exception ex) {
            LOGGER.error("[X] Erreur lors de l'import des centres pour le département {} : {}", codeDept, ex.getMessage());
        }
    }
}
