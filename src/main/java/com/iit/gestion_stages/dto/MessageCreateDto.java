package com.iit.gestion_stages.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record MessageCreateDto(
        @NotBlank(message = "Le message ne peut pas être vide")
        @Size(max = 1000, message = "Le message ne doit pas dépasser 1000 caractères")
        String contenu
) {}
