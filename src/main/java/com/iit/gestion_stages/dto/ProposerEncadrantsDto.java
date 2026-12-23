package com.iit.gestion_stages.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;

/**
 * Enseignants proposés par l'administrateur pour encadrer un stage.
 * L'ORDRE de la liste est l'ordre de sollicitation : le premier reçoit la demande,
 * s'il refuse elle passe au deuxième, et ainsi de suite (au moins 2 enseignants).
 */
public record ProposerEncadrantsDto(
        @NotNull(message = "La liste des enseignants est obligatoire")
        @Size(min = 2, message = "Choisissez au moins 2 enseignants")
        List<@NotNull(message = "Identifiant d'enseignant manquant") Long> enseignantIds
) {}
