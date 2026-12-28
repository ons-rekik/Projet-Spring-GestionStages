package com.iit.gestion_stages.dto;

/** Charge d'encadrement d'un enseignant : stages en cours / capacité maximale. */
public record ChargeEncadrantDto(Long enseignantId, String nom, String prenom, long charge, int capaciteMax) {}
