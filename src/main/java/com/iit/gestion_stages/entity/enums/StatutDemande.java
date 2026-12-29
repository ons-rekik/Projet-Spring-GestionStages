package com.iit.gestion_stages.entity.enums;

public enum StatutDemande {
    /** En attente de son tour (demande n°2 tant que le n°1 n'a pas répondu). */
    EN_FILE,
    /** L'enseignant doit répondre maintenant. */
    EN_ATTENTE,
    ACCEPTEE,
    REFUSEE,
    /** Devenue inutile (le n°1 a accepté). */
    ANNULEE
}