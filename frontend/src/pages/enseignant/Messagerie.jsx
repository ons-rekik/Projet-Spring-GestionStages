import { useState } from 'react'
import { useSearchParams } from 'react-router-dom'
import { api } from '../../api/client.js'
import { useAuth } from '../../auth/useAuth.js'
import Conversation from '../../components/Conversation.jsx'
import EtatRequete from '../../components/EtatRequete.jsx'
import { useMessagesNonLus } from '../../hooks/useMessagesNonLus.js'
import { useRequete } from '../../hooks/useRequete.js'

const charger = () => api.get('/stages')

export default function Messagerie() {
    const { utilisateur } = useAuth()
    const { donnees, chargement, erreur, recharger } = useRequete(charger)
    const nonLus = useMessagesNonLus(utilisateur)
    const [params] = useSearchParams()
    const [choisiId, setChoisiId] = useState(Number(params.get('stage')) || null)
    const stages = donnees ? donnees.filter((s) => s.encadrantId === utilisateur.id) : []
    const choisi = stages.find((s) => s.id === choisiId) ?? stages[0]

    return (
        <>
            <section className="bandeau-espace">
                <div>
                    <h1>Messagerie</h1>
                    <p>Échangez avec vos stagiaires</p>
                </div>
            </section>
            <EtatRequete chargement={chargement} erreur={erreur} onRecharger={recharger}>
                {donnees && !choisi && (
                    <section className="panneau">
                        <p className="vide">Aucun stage ne vous est affecté pour le moment : pas de conversation possible.</p>
                    </section>
                )}
                {donnees && choisi && (
                    <section className="disposition-suivi">
                        <div className="liste-stagiaires">
                            {stages.map((s) => {
                                const n = nonLus.parStage[s.id] ?? 0
                                return (
                                    <button key={s.id} className={`carte-stagiaire${s.id === choisi.id ? ' choisie' : ''}`}
                                            aria-pressed={s.id === choisi.id} onClick={() => setChoisiId(s.id)}>
                                        <b>
                                            {s.etudiantNomComplet}
                                            {n > 0 && <span className="pastille-onglet" aria-label={`${n} message(s) non lu(s)`}>{n}</span>}
                                        </b>
                                        <small>{s.sujet}</small>
                                    </button>
                                )
                            })}
                        </div>
                        <Conversation key={choisi.id} stage={choisi} titre={choisi.etudiantNomComplet}
                                      sousTitre={`${choisi.sujet} · ${choisi.entrepriseNom}`} />
                    </section>
                )}
            </EtatRequete>
        </>
    )
}
