import { useEffect, useState } from 'react'
import { api } from '../api/client.js'

const INTERVALLE_MS = 30000
const cle = (utilisateurId) => `suivi-vu-${utilisateurId}`

function lireVu(utilisateurId) {
    try {
        return Number(localStorage.getItem(cle(utilisateurId))) || 0
    } catch {
        return 0
    }
}

function ecrireVu(utilisateurId, valeur) {
    try {
        localStorage.setItem(cle(utilisateurId), String(valeur))
    } catch {
        // Stockage indisponible : le badge reste simplement affiché
    }
}

/**
 * Nombre de messages de l'encadrant (observations, recommandations, corrections) que l'étudiant
 * n'a pas encore vus. Les messages « vus » sont mémorisés sur ce navigateur ; ouvrir l'onglet Suivi
 * les marque tous comme vus. Retourne toujours 0 pour les autres rôles.
 */
export function useMessagesNonVus(utilisateur, surLeSuivi) {
    const etudiantId = utilisateur?.role === 'ETUDIANT' ? utilisateur.id : null
    const [ids, setIds] = useState([])

    useEffect(() => {
        if (!etudiantId) return undefined
        let actif = true
        const charger = async () => {
            try {
                const stages = await api.get('/stages')
                const stage = stages
                    .filter((s) => s.etudiantId === etudiantId)
                    .sort((a, b) => b.id - a.id)[0]
                if (!stage) return
                const observations = await api.get(`/stages/${stage.id}/observations`)
                if (actif) setIds(observations.map((o) => o.id))
            } catch {
                // Réseau ou session : on garde le dernier état connu
            }
        }
        charger()
        const minuterie = setInterval(charger, INTERVALLE_MS)
        return () => {
            actif = false
            clearInterval(minuterie)
        }
    }, [etudiantId])

    // Sur l'onglet Suivi, tous les messages connus sont marqués comme vus (mémorisation seulement :
    // le calcul ci-dessous relit la valeur à chaque affichage).
    useEffect(() => {
        if (etudiantId && surLeSuivi && ids.length > 0) ecrireVu(etudiantId, Math.max(...ids))
    }, [etudiantId, surLeSuivi, ids])

    if (!etudiantId || surLeSuivi) return 0
    const vu = lireVu(etudiantId)
    return ids.filter((id) => id > vu).length
}
