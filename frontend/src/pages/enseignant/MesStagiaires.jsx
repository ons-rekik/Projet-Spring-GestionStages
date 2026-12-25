import { useState } from 'react'
import { api } from '../../api/client.js'
import { useAuth } from '../../auth/useAuth.js'
import EtatRequete from '../../components/EtatRequete.jsx'
import { useRequete } from '../../hooks/useRequete.js'
import { STATUTS } from '../../utils/statuts.js'
import DetailStage from './DetailStage.jsx'

const charger = () => api.get('/stages')

export default function MesStagiaires() {
    const { utilisateur } = useAuth()
    const { donnees, chargement, erreur, recharger } = useRequete(charger)
    const mesStages = donnees ? donnees.filter((s) => s.encadrantId === utilisateur.id) : []
    const n = mesStages.length

    return (
        <>
            <section className="bandeau-espace">
                <div>
                    <h1>Bonjour {utilisateur.prenom}, voici vos stagiaires</h1>
                    <p>{donnees ? `${n} stage${n > 1 ? 's' : ''} sous votre encadrement` : 'Suivi des stages que vous encadrez'}</p>
                </div>
            </section>

            <EtatRequete chargement={chargement} erreur={erreur} onRecharger={recharger}>
                {donnees && <Contenu stages={mesStages} onMaj={recharger} />}
            </EtatRequete>
        </>
    )
}

function Contenu({ stages, onMaj }) {
    const [choisiId, setChoisiId] = useState(null)
    const choisi = stages.find((s) => s.id === choisiId) ?? stages[0]

    if (!choisi) {
        return (
            <section className="panneau">
                <p className="vide">Aucun stage ne vous est affecté pour le moment. L’administration vous en attribuera.</p>
            </section>
        )
    }

    return (
        <section className="disposition-suivi">
            <div className="liste-stagiaires">
                {stages.map((s) => (
                    <button key={s.id} className={`carte-stagiaire${s.id === choisi.id ? ' choisie' : ''}`}
                            aria-pressed={s.id === choisi.id} onClick={() => setChoisiId(s.id)}>
                        <b>{s.etudiantNomComplet}</b>
                        <small>{s.sujet}</small>
                        <span className={`badge ${STATUTS[s.statut]?.classe ?? ''}`}>{STATUTS[s.statut]?.libelle ?? s.statut}</span>
                    </button>
                ))}
            </div>
            <DetailStage key={choisi.id} stage={choisi} onStageChange={onMaj} />
        </section>
    )
}