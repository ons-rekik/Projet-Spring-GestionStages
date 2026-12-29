package com.iit.gestion_stages.dto;

import com.iit.gestion_stages.entity.enums.Role;

import java.time.LocalDateTime;

public record HistoriqueDto(
        Long id,
        String action,
        String libelle,
        Long acteurId,
        Role acteurRole,
        String acteurNom,
        Long stageId,
        String stageSujet,
        String etudiantNom,
        String description,
        LocalDateTime date
) {}
