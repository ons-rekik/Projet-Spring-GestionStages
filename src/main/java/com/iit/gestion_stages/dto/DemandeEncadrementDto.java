package com.iit.gestion_stages.dto;

import com.iit.gestion_stages.entity.enums.StatutDemande;

import java.time.LocalDateTime;

public record DemandeEncadrementDto(
        Long id,
        Long stageId,
        String stageSujet,
        String etudiantNomComplet,
        Long enseignantId,
        String enseignantNomComplet,
        int ordre,
        int tour,
        StatutDemande statut,
        LocalDateTime dateEnvoi,
        LocalDateTime dateReponse,
        String motifRefus
) {}
