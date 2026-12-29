package com.iit.gestion_stages.dto;

import java.time.LocalDateTime;

public record SoutenanceDto(
        Long id,
        Long stageId,
        String stageSujet,
        String etudiantNomComplet,
        Long encadrantId,
        String encadrantNomComplet,
        LocalDateTime dateHeure,
        int dureeMinutes,
        String salle,
        Long presidentId,
        String presidentNomComplet,
        Long rapporteurId,
        String rapporteurNomComplet
) {}
