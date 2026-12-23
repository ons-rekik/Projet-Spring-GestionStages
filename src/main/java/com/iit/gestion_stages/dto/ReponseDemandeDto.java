package com.iit.gestion_stages.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** Réponse d'un enseignant à une demande d'encadrement (le motif ne sert qu'au refus, il est facultatif). */
public record ReponseDemandeDto(
        @NotNull(message = "L'enseignant est obligatoire") Long enseignantId,
        @Size(max = 500, message = "Le motif ne doit pas dépasser 500 caractères") String motif
) {}
