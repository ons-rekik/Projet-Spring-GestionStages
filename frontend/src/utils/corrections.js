// Une demande de correction de l'encadrant crée une observation « Étape « X » à corriger. »
// dont la recommandation contient son message (voir EtapeService.demanderCorrection).
const MODELE = /^Étape « (.+) » à corriger\.$/

export function lireCorrection(observation) {
    const trouve = MODELE.exec(observation.contenu ?? '')
    if (!trouve || !observation.recommandation) return null
    return { etape: trouve[1], message: observation.recommandation }
}

/** Étapes renvoyées en correction et pas encore re-déclarées terminées, avec le dernier message de l'encadrant. */
export function correctionsEnAttente(observations, etapes) {
    const recentes = [...observations].sort((a, b) => b.id - a.id).map(lireCorrection)
    return etapes
        .filter((e) => e.statut === 'EN_COURS' && !e.validee)
        .map((e) => {
            const trouvee = recentes.find((c) => c && c.etape === e.titre)
            return trouvee ? { etape: e, message: trouvee.message } : null
        })
        .filter(Boolean)
}
