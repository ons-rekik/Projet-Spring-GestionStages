/**
 * Résume les demandes d'un stage sans encadrant :
 * EN_COURS (une demande attend une réponse), REFUSEES (tout le dernier tour a refusé) ou AUCUNE.
 */
export function resumerDemandes(demandes = []) {
    const refus = demandes.filter((d) => d.statut === 'REFUSEE')
    if (demandes.length === 0) return { etat: 'AUCUNE', courante: null, refus }
    const dernierTour = Math.max(...demandes.map((d) => d.tour))
    const tour = demandes.filter((d) => d.tour === dernierTour)
    const courante = tour.find((d) => d.statut === 'EN_ATTENTE') ?? null
    if (courante || tour.some((d) => d.statut === 'EN_FILE')) return { etat: 'EN_COURS', courante, refus }
    if (tour.every((d) => d.statut === 'REFUSEE')) return { etat: 'REFUSEES', courante: null, refus }
    return { etat: 'AUCUNE', courante: null, refus }
}
