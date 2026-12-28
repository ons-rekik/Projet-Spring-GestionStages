import { useEffect, useState } from 'react'
import { api } from '../api/client.js'

const INTERVALLE_MS = 10000
const VIDE = { total: 0, parStage: {} }

/** Événement envoyé par la messagerie quand des messages viennent d'être marqués comme lus. */
export const EVENEMENT_LUS = 'messages-lus'

/** Messages non lus de la messagerie (étudiant et enseignant) : total et détail par stage. */
export function useMessagesNonLus(utilisateur) {
    const actif = utilisateur?.role === 'ETUDIANT' || utilisateur?.role === 'ENSEIGNANT'
    const [etat, setEtat] = useState(VIDE)

    useEffect(() => {
        if (!actif) return undefined
        let vivant = true
        const charger = async () => {
            try {
                const donnees = await api.get('/messages/non-lus')
                if (vivant) setEtat(donnees)
            } catch {
                // Réseau ou session : on garde le dernier état connu
            }
        }
        charger()
        const minuterie = setInterval(charger, INTERVALLE_MS)
        window.addEventListener(EVENEMENT_LUS, charger)
        window.addEventListener('focus', charger)
        return () => {
            vivant = false
            clearInterval(minuterie)
            window.removeEventListener(EVENEMENT_LUS, charger)
            window.removeEventListener('focus', charger)
        }
    }, [actif])

    return actif ? etat : VIDE
}
