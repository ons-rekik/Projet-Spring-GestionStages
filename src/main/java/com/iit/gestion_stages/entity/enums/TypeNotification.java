package com.iit.gestion_stages.entity.enums;

public enum TypeNotification {
    DEMANDE_ENCADREMENT,    // -> l'enseignant concerné
    ENCADREMENT_REFUSE,     // -> ADMIN (les 2 enseignants ont refusé)
    STAGE_PRET_SOUTENANCE,  // -> ADMIN
    SOUTENANCE_PLANIFIEE,   // -> encadrant + étudiant
    SOUTENANCE_PROCHE,      // -> encadrant + étudiant (J-7, J-1)
    STAGE_SOUTENU,          // -> ADMIN
    ETAPE_VALIDEE,          // -> étudiant
    CORRECTION_DEMANDEE,     // -> étudiant
    STAGE_VALIDE,           // -> étudiant
    NOUVEAU_MESSAGE         // -> l'autre participant
}