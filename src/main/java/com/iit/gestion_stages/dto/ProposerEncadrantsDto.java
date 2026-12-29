package com.iit.gestion_stages.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;

/**
 * Enseignants proposés par l'administrateur pour encadrer un stage.
 * L'ORDRE de la liste est l'ordre de sollicitation : le premier reçoit la demande,
 * s'il refuse elle passe au deuxième, et ainsi de suite (au moins 2 enseignants, ou 1 seul si
 * {@code inclureRefuses} est vrai : l'administration a alors déjà obtenu l'accord par téléphone).
 * Par défaut, un enseignant qui a déjà refusé ce stage ne peut pas être reproposé ;
 * l'administrateur peut l'autoriser explicitement avec {@code inclureRefuses}.
 */
public record ProposerEncadrantsDto(
        @NotNull(message = "La liste des enseignants est obligatoire")
        @Size(min = 1, message = "Choisissez au moins 1 enseignant")
        List<@NotNull(message = "Identifiant d'enseignant manquant") Long> enseignantIds,

        /** Facultatif (faux par défaut) : autorise à reproposer des enseignants qui ont déjà refusé ce stage. */
        Boolean inclureRefuses
) {}
