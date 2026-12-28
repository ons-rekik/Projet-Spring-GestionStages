import { useCallback, useEffect, useRef, useState } from 'react'
import { api } from '../api/client.js'
import { useAuth } from '../auth/useAuth.js'
import { EVENEMENT_LUS } from '../hooks/useMessagesNonLus.js'
import { useRequete } from '../hooks/useRequete.js'
import { formaterDate } from '../utils/format.js'
import EtatRequete from './EtatRequete.jsx'

const MAX = 1000
const ACTUALISATION_MS = 5000

/** Conversation d'un stage entre l'étudiant et son encadrant (mise à jour automatique toutes les 5 secondes). */
export default function Conversation({ stage, titre, sousTitre }) {
    const { utilisateur } = useAuth()
    const charger = useCallback(() => api.get(`/stages/${stage.id}/messages`), [stage.id])
    const { donnees, chargement, erreur, recharger } = useRequete(charger)
    const [texte, setTexte] = useState('')
    const [occupe, setOccupe] = useState(false)
    const [probleme, setProbleme] = useState('')
    const fil = useRef(null)

    useEffect(() => {
        const minuterie = setInterval(recharger, ACTUALISATION_MS)
        window.addEventListener('focus', recharger)
        return () => {
            clearInterval(minuterie)
            window.removeEventListener('focus', recharger)
        }
    }, [recharger])

    // Ouvrir la conversation marque comme lus les messages de l'autre personne.
    useEffect(() => {
        if (!donnees?.some((m) => !m.lu && m.auteurRole !== utilisateur.role)) return
        api.put(`/stages/${stage.id}/messages/lus`)
            .then(() => window.dispatchEvent(new Event(EVENEMENT_LUS)))
            .catch(() => {})
    }, [donnees, stage.id, utilisateur.role])

    const nombre = donnees?.length ?? 0
    useEffect(() => {
        if (fil.current) fil.current.scrollTop = fil.current.scrollHeight
    }, [nombre])

    const envoyer = async () => {
        const contenu = texte.trim()
        if (!contenu || occupe) return
        setOccupe(true)
        setProbleme('')
        try {
            await api.post(`/stages/${stage.id}/messages`, { contenu })
            setTexte('')
            recharger()
        } catch (e) {
            setProbleme(e.message)
        } finally {
            setOccupe(false)
        }
    }
    const touche = (e) => {
        if (e.key === 'Enter' && (e.ctrlKey || e.metaKey)) {
            e.preventDefault()
            envoyer()
        }
    }

    const elements = []
    let jourPrecedent = ''
    ;(donnees ?? []).forEach((m) => {
        const jour = (m.dateEnvoi ?? '').split('T')[0]
        if (jour !== jourPrecedent) {
            elements.push({ separateur: formaterDate(jour), cle: `jour-${jour}` })
            jourPrecedent = jour
        }
        elements.push({ message: m, cle: m.id })
    })

    return (
        <section className="panneau conversation">
            <div className="conv-entete">
                <h2>{titre}</h2>
                <p className="sous">{sousTitre}</p>
            </div>
            <EtatRequete chargement={chargement} erreur={erreur} onRecharger={recharger}>
                <div className="conv-fil" ref={fil} aria-live="polite">
                    {nombre === 0 && <p className="vide">Aucun message pour le moment. Écrivez le premier.</p>}
                    {elements.map((el) => {
                        if (el.separateur) {
                            return <div className="jour-sep" key={el.cle}><span>{el.separateur}</span></div>
                        }
                        const m = el.message
                        const moi = m.auteurRole === utilisateur.role && m.auteurId === utilisateur.id
                        return (
                            <div className={`bulle-ligne${moi ? ' moi' : ''}`} key={el.cle}>
                                <div className="bulle-bloc">
                                    {!moi && <span className="bulle-auteur">{m.auteurNom}</span>}
                                    <div className="bulle">{m.contenu}</div>
                                    <small className="bulle-meta">{(m.dateEnvoi ?? '').split('T')[1]?.slice(0, 5)}</small>
                                </div>
                            </div>
                        )
                    })}
                </div>
            </EtatRequete>
            {probleme && <div className="alerte-erreur conv-erreur" role="alert">{probleme}</div>}
            <div className="conv-saisie">
                <div className="champ">
                    <label htmlFor="message" className="sr-only">Votre message</label>
                    <textarea id="message" rows={2} maxLength={MAX} value={texte} placeholder="Écrivez votre message…"
                              onChange={(e) => setTexte(e.target.value)} onKeyDown={touche} />
                    <span className="aide compteur">{texte.length} / {MAX} · Ctrl + Entrée pour envoyer</span>
                </div>
                <button type="button" className="btn btn-primary" disabled={!texte.trim() || occupe} onClick={envoyer}>
                    {occupe ? 'Envoi…' : 'Envoyer'}
                </button>
            </div>
        </section>
    )
}
