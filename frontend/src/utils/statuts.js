export const STATUTS = {
    EN_ATTENTE: { libelle: 'En attente', classe: 'badge-ambre', couleur: 'var(--amber)' },
    EN_COURS: { libelle: 'En cours', classe: 'badge-cyan', couleur: 'var(--cyan)' },
    TERMINE: { libelle: 'Prêt pour la soutenance', classe: 'badge-vert', couleur: 'var(--green)' },
    SOUTENU: { libelle: 'Soutenu', classe: 'badge-gris', couleur: '#8a97b3' },
    VALIDE: { libelle: 'Validé', classe: 'badge-bleu', couleur: 'var(--accent)' },
}

export const STATUTS_ETAPE = {
    A_FAIRE: { libelle: 'À faire', classe: 'badge-gris' },
    EN_COURS: { libelle: 'En cours', classe: 'badge-cyan' },
    TERMINEE: { libelle: 'Terminée', classe: 'badge-ambre' },
    VALIDEE: { libelle: 'Validée', classe: 'badge-bleu' },
}

export const STATUTS_DEMANDE = {
    EN_FILE: { libelle: 'En file', classe: 'badge-gris' },
    EN_ATTENTE: { libelle: 'En attente de réponse', classe: 'badge-ambre' },
    ACCEPTEE: { libelle: 'Acceptée', classe: 'badge-vert' },
    REFUSEE: { libelle: 'Refusée', classe: 'badge-rouge' },
    ANNULEE: { libelle: 'Annulée', classe: 'badge-gris' },
}
