import { api } from '../../api/client.js'
import { useAuth } from '../../auth/useAuth.js'
import EtatRequete from '../../components/EtatRequete.jsx'
import { useRequete } from '../../hooks/useRequete.js'

const charger = () => api.get('/stages')

/** Charge le stage de l'étudiant connecté puis affiche les enfants (fonction qui reçoit le stage). */
export default function StageEtudiant({ children }) {
    const { utilisateur } = useAuth()
    const { donnees, chargement, erreur, recharger } = useRequete(charger)
    const stage = donnees
        ?.filter((s) => s.etudiantId === utilisateur.id)
        .sort((a, b) => b.id - a.id)[0]

    return (
        <EtatRequete chargement={chargement} erreur={erreur} onRecharger={recharger}>
            {donnees && (stage ? children(stage) : (
                <>
                    <section className="bandeau-espace">
                        <div>
                            <h1>Bonjour {utilisateur.prenom}, bienvenue</h1>
                            <p>Votre espace de suivi de stage</p>
                        </div>
                    </section>
                    <section className="panneau">
                        <p className="vide">
                            Aucun stage n’est encore enregistré à votre nom. Contactez l’administration pédagogique.
                        </p>
                    </section>
                </>
            ))}
        </EtatRequete>
    )
}
