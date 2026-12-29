import { useCallback, useEffect, useState } from 'react'

export function useRequete(chargeur) {
    const [etat, setEtat] = useState({ donnees: null, erreur: '', chargement: true })
    const [compteur, setCompteur] = useState(0)

    useEffect(() => {
        let actif = true
        chargeur()
            .then((donnees) => {
                if (actif) setEtat({ donnees, erreur: '', chargement: false })
            })
            .catch((err) => {
                if (actif) setEtat({ donnees: null, erreur: err.message, chargement: false })
            })
        return () => {
            actif = false
        }
    }, [chargeur, compteur])

    const recharger = useCallback(() => {
        setEtat((e) => (e.donnees ? e : { ...e, erreur: '', chargement: true }))
        setCompteur((c) => c + 1)
    }, [])

    return { ...etat, recharger }
}