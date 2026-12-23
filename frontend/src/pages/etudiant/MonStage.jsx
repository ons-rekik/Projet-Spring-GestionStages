import { useState } from 'react'
import { api } from '../../api/client.js'
import { useAuth } from '../../auth/useAuth.js'
import EtatRequete from '../../components/EtatRequete.jsx'
import { useRequete } from '../../hooks/useRequete.js'
import SuiviStage from './SuiviStage.jsx'

const charger = () => api.get('/stages')

export default function MonStage() {
    const { utilisateur } = useAuth()
    const { donnees, chargement, erreur, recharger } = useRequete(charger)

    return (
        <EtatRequete chargement={chargement} erreur={erreur} onRecharger={recharger}>
            {donnees && <Contenu stages={donnees.filter((s) => s.etudiantId === utilisateur.id)} prenom={utilisateur.prenom} />}
        </EtatRequete>
    )
}

function Contenu({ stages, prenom }) {
    const [choisiId, setChoisiId] = useState(null)
    const choisi = stages.find((s) => s.id === choisiId) ?? stages[0]

    if (!choisi) {
        return (
            <>
                <section className="bandeau-espace">
                    <div>
                        <h1>Bonjour {prenom}, bienvenue</h1>
                        <p>Votre espace de suivi de stage</p>
                    </div>
                </section>
                <section className="panneau">
                    <p className="vide">Aucun stage n’est encore enregistré à votre nom. Contactez l’administration pédagogique.</p>
                </section>
            </>
        )
    }

    const selecteur = stages.length > 1 && (
        <div className="filtres" role="group" aria-label="Choisir un stage">
            {stages.map((s) => (
                <button key={s.id} className={`filtre${s.id === choisi.id ? ' actif' : ''}`}
                        aria-pressed={s.id === choisi.id} onClick={() => setChoisiId(s.id)}>
                    {s.sujet}
                </button>
            ))}
        </div>
    )

    return <SuiviStage key={choisi.id} stage={choisi} selecteur={selecteur} />
}