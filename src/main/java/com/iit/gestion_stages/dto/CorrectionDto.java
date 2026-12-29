package com.iit.gestion_stages.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Message de l'encadrant lorsqu'il renvoie une étape terminée en correction. */
public record CorrectionDto(
        @NotBlank(message = "Le message de correction est obligatoire")
        @Size(max = 1500, message = "Le message ne doit pas dépasser 1500 caractères")
        String commentaire
) {}
