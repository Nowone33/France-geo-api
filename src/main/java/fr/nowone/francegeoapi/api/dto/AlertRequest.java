package fr.nowone.francegeoapi.api.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record AlertRequest(
        @NotBlank(message = "Le code commune est obligatoire")
        String communeCode,
        @NotNull(message = "Le type d'alerte est obligatoire")
        String typeAlert,
        @NotNull(message = "Une valeur doit être saisie pour le seuil de l'alerte.")
        double thresholdValue
) {}
