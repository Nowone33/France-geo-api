package fr.nowone.francegeoapi.api.controller;


import fr.nowone.francegeoapi.api.dto.ImmutableImportMessage;
import fr.nowone.francegeoapi.api.dto.ImportMessage;
import fr.nowone.francegeoapi.domain.ports.primary.GeoPrimaryPort;
import fr.nowone.francegeoapi.domain.ports.primary.UserPrimaryPort;
import fr.nowone.francegeoapi.infrastructure.config.RabbitMQConfig;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/admin")
public class AdminController {

    private final RabbitTemplate rabbitTemplate;
    private final GeoPrimaryPort geoPrimaryPort;
    private final UserPrimaryPort userPrimaryPort;

    public AdminController(RabbitTemplate rabbitTemplate,
                           GeoPrimaryPort geoPrimaryPort,
                           UserPrimaryPort userPrimaryPort) {
        this.rabbitTemplate = rabbitTemplate;
        this.geoPrimaryPort = geoPrimaryPort;
        this.userPrimaryPort = userPrimaryPort;
    }

    @GetMapping("/launch-import")
    public String launchImport(@RequestParam String type) {
        ImportMessage message = ImmutableImportMessage.builder()
                .type(type)
                .build();
        rabbitTemplate.convertAndSend(
                RabbitMQConfig.IMPORT_EXCHANGE,
                RabbitMQConfig.IMPORT_ROUTING_KEY,
                message);

        return "Ordre d'importation envoyé pour : " + type;
    }

    @GetMapping("/compute-population")
    public ResponseEntity<String> computePopulation() {
        geoPrimaryPort.updateAllPopulation();
        return ResponseEntity.ok("Calcul des populations terminé !");
    }



    @GetMapping({ "/compute-position"})
    public ResponseEntity<String> computeCentre() {
        String position = "CENTRE";
        ImportMessage message = ImmutableImportMessage.builder()
                .type(position)
                .build();

        rabbitTemplate.convertAndSend(
                RabbitMQConfig.IMPORT_EXCHANGE,
                RabbitMQConfig.IMPORT_ROUTING_KEY,
                message);

        return ResponseEntity.ok("Récupération de la position des communes");
    }

    @PostMapping("/user/{id}")
    public ResponseEntity<String> disableUser(@PathVariable UUID id) {
        userPrimaryPort.disableAccount(id);
        return ResponseEntity.ok("User disabled");
    }

}
