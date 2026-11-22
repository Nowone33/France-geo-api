package fr.nowone.francegeoapi.domain.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.type.CollectionType;
import fr.nowone.francegeoapi.api.dto.*;
import fr.nowone.francegeoapi.domain.model.Geometrie;
import fr.nowone.francegeoapi.domain.model.ImmutableZoneGeographique;
import fr.nowone.francegeoapi.domain.model.ZoneGeographique;
import fr.nowone.francegeoapi.domain.ports.secondary.GeoSecondaryPort;
import fr.nowone.francegeoapi.infrastructure.config.RabbitMQConfig;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;

import java.util.List;
import java.util.Map;
import java.util.logging.Logger;
import java.util.stream.Collectors;

@Service
public class GeoImportService {

    private final WebClient webClient;
    private final GeoSecondaryPort geoSecondaryPort;
    private final ObjectMapper objectMapper;
    private final RabbitTemplate rabbitTemplate;
    private static final Logger LOGGER = Logger.getLogger(GeoImportService.class.getName());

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
                LOGGER.info("[OK] " + response.getFeatures().size() + " régions récupérées.");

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
            LOGGER.severe("[X] Erreur critique lors de l'importation des régions : " + ex.getMessage());
            ex.printStackTrace();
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
            LOGGER.severe("[X] Erreur critique lors du croisement des données des départements: " + ex.getMessage());
            ex.printStackTrace();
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
                LOGGER.info("[OK] " + response.getFeatures().size() + " communes récupérées.");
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
            LOGGER.severe("[X] Erreur critique lors de la récupération des communes: " + ex.getMessage());
            ex.printStackTrace();
        }
    }

    public void retrieveCommuneAndUpdate() {
        List<ZoneGeographique> communes = geoSecondaryPort.findAllCommunes();
        LOGGER.info("[!] Lancement de la mise à jour des centres pour " + communes.size() + " communes...");
        communes.forEach(commune -> {
            // Lancement de l'appel pour mise à jour des communes avec leur position
            ImportMessage message = ImmutableImportMessage.builder()
                    .type("POSITION")
                    .parentCode(commune.getCode())
                    .build();

            rabbitTemplate.convertAndSend(
                    RabbitMQConfig.IMPORT_EXCHANGE,
                    RabbitMQConfig.IMPORT_ROUTING_KEY,
                    message
            );
        });
    }

    /**
     * @deprecated Utiliser {@link #retrieveCommuneAndUpdate()} (nom corrigé)
     */
    @Deprecated
    public void retriveveCommuneAndUpdate() {
        retrieveCommuneAndUpdate();
    }

    public void getPosition(String codeCommune) {
        String url = "https://geo.api.gouv.fr/communes?code=" + codeCommune + "&fields=code,nom,centre";

        try {
            LOGGER.info("[!] Appel à l'API gouv pour récupération de la position de la commune : " + codeCommune);
            String jsonRaw = webClient.get()
                    .uri(url)
                    .retrieve()
                    .bodyToMono(String.class)
                    .block();

            CollectionType collectionType = objectMapper.getTypeFactory().constructCollectionType(List.class, PositionCommuneResponse.class);
            List<PositionCommuneResponse> response = objectMapper.readValue(jsonRaw, collectionType);

            if (response == null || response.isEmpty()) {
                LOGGER.warning("[?] Aucune donnée de centre retournée pour la commune " + codeCommune);
                return;
            }

            PositionCommuneResponse positionResponse = response.getFirst();

            if (positionResponse != null && positionResponse.getCentre() != null) {
                ZoneGeographique communeToUpdate = geoSecondaryPort.findByCode(codeCommune)
                        .orElseThrow(() -> new IllegalArgumentException("Aucune commune trouvée pour ce code : " + codeCommune));

                ZoneGeographique communeToSave = ImmutableZoneGeographique.builder()
                        .from(communeToUpdate)
                        .centre(positionResponse.getCentre())
                        .build();

                geoSecondaryPort.save(communeToSave);
                LOGGER.info("[OK] Centre mis à jour pour la commune : " + codeCommune);
            }

        } catch (Exception ex) {
            LOGGER.severe("[X] Erreur critique lors de la récupération de la position des communes: " + ex.getMessage());
            ex.printStackTrace();
        }
    }
}
