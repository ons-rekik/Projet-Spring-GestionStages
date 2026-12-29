package com.iit.gestion_stages.dto;

import java.util.List;

/** Statistiques détaillées pour le tableau de bord de l'administration. */
public record StatistiquesDetailDto(
        List<Repartition> parEntreprise,
        List<Repartition> parFiliere,
        List<Repartition> parMois,
        List<ChargeEncadrant> chargeEncadrants,
        long soutenancesAVenir,
        long soutenancesPassees,
        long stagesPretsSansSoutenance,
        long dureeMoyenneJours
) {
    public record Repartition(String libelle, long valeur) {}

    /** actifs = stages en cours ou terminés (en attente de soutenance) ; total = tous les stages encadrés. */
    public record ChargeEncadrant(String nom, long actifs, long total) {}
}
