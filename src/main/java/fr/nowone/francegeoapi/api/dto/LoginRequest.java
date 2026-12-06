package fr.nowone.francegeoapi.api.dto;

import jakarta.validation.constraints.NotBlank;

public record LoginRequest(
        @NotBlank(message = "Le champ mail ne peut pas être null")
        String email,
        @NotBlank(message = "Le champ mot de passe ne peut pas être null")
        String password) {}
