import { useCallback, useEffect, useRef, useState } from 'react'
import { useNavigate } from 'react-router-dom'
import { api } from '../api/client.js'
import { useAuth } from '../auth/useAuth.js'
import { formaterDateHeure } from '../utils/format.js'

const INTERVALLE_MS = 10000

function destination(role, type, stageId) {
    if (role === 'ADMIN') {
        // Refus d'encadrement et demandes restées sans réponse : l'administration agit depuis la page Stages
        return type === 'ENCADREMENT_REFUSE' || type === 'DEMANDE_ENCADREMENT'
            ? '/espace/admin/stages'
            : '/espace/admin/soutenances'
    }
    if (role === 'ENSEIGNANT') {
        if (type === 'NOUVEAU_MESSAGE') return `/espace/enseignant/messagerie${stageId ? `?stage=${stageId}` : ''}`
        return type === 'DEMANDE_ENCADREMENT' ? '/espace/enseignant/demandes' : '/espace/enseignant'
    }
    if (role === 'ETUDIANT') {
        if (type === 'NOUVEAU_MESSAGE') return '/espace/etudiant/messagerie'
        return type === 'CORRECTION_DEMANDEE' ? '/espace/etudiant/suivi' : '/espace/etudiant'
    }
    return null
}

export default function Cloche() {
    const { utilisateur } = useAuth()
    const navigate = useNavigate()
    const [ouverte, setOuverte] = useState(false)
    const [liste, setListe] = useState([])
    const [panne, setPanne] = useState(false)
    const racine = useRef(null)
    const cible = utilisateur.role === 'ADMIN' ? 'role=ADMIN' : `destinataireId=${utilisateur.id}`

    const charger = useCallback(() => api.get(`/notifications?${cible}`)
        .then((n) => {
            setListe(n)
            setPanne(false)
        })
        .catch(() => setPanne(true)), [cible])

    useEffect(() => {
        charger()
        const minuterie = setInterval(charger, INTERVALLE_MS)
        window.addEventListener('focus', charger)
        return () => {
            clearInterval(minuterie)
            window.removeEventListener('focus', charger)
        }
    }, [charger])

    useEffect(() => {
        if (!ouverte) return undefined
        const dehors = (e) => {
            if (racine.current && !racine.current.contains(e.target)) setOuverte(false)
        }
        const echap = (e) => {
            if (e.key === 'Escape') setOuverte(false)
        }
        document.addEventListener('mousedown', dehors)
        document.addEventListener('keydown', echap)
        return () => {
            document.removeEventListener('mousedown', dehors)
            document.removeEventListener('keydown', echap)
        }
    }, [ouverte])

    const nonLues = liste.filter((n) => !n.lue).length

    const ouvrirNotification = async (n) => {
        if (!n.lue) {
            try {
                await api.put(`/notifications/${n.id}/lue`)
            } catch {
                // sans gravité : la notification restera simplement non lue
            }
            charger()
        }
        const vers = destination(utilisateur.role, n.type, n.stageId)
        setOuverte(false)
        if (vers) navigate(vers)
    }

    const toutLire = async () => {
        try {
            await api.put(`/notifications/lues?${cible}`)
        } catch {
            // sans gravité
        }
        charger()
    }

    return (
        <div className="cloche-zone" ref={racine}>
            <button type="button" className="cloche" aria-expanded={ouverte}
                    aria-label={nonLues > 0 ? `Notifications, ${nonLues} non lue${nonLues > 1 ? 's' : ''}` : 'Notifications'}
                    onClick={() => {
                        setOuverte((o) => !o)
                        charger()
                    }}>
                <svg width="22" height="22" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2"
                     strokeLinecap="round" strokeLinejoin="round" aria-hidden="true">
                    <path d="M18 8a6 6 0 0 0-12 0c0 7-3 9-3 9h18s-3-2-3-9" />
                    <path d="M13.7 21a2 2 0 0 1-3.4 0" />
                </svg>
                {nonLues > 0 && <span className="cloche-compteur">{nonLues > 9 ? '9+' : nonLues}</span>}
            </button>

            {ouverte && (
                <div className="notifs" role="dialog" aria-label="Notifications">
                    <div className="notifs-tete">
                        <b>Notifications</b>
                        {nonLues > 0 && <button type="button" className="lien-bouton" onClick={toutLire}>Tout marquer comme lu</button>}
                    </div>
                    {panne && <p className="vide">Impossible de charger les notifications.</p>}
                    {!panne && liste.length === 0 && <p className="vide">Aucune notification.</p>}
                    <ul>
                        {liste.slice(0, 15).map((n) => (
                            <li key={n.id}>
                                <button type="button" className={`notif${n.lue ? '' : ' nouvelle'}`}
                                        onClick={() => ouvrirNotification(n)}>
                                    <span className="point" />
                                    <span>
                                        {n.message}
                                        <small>{formaterDateHeure(n.dateCreation)}</small>
                                    </span>
                                </button>
                            </li>
                        ))}
                    </ul>
                </div>
            )}
        </div>
    )
}
