import { useAuth } from '../../auth/useAuth.js'
import Conversation from '../../components/Conversation.jsx'
import StageEtudiant from './StageEtudiant.jsx'

export default function Messagerie() {
    const { utilisateur } = useAuth()
    return (
        <StageEtudiant>
            {(stage) => (
                <>
                    <section className="bandeau-espace">
                        <div>
                            <h1>Messagerie</h1>
                            <p>
                                {stage.encadrantId
                                    ? `Échangez avec votre encadrant, ${stage.encadrantNomComplet}`
                                    : `Bonjour ${utilisateur.prenom}, votre messagerie arrive bientôt`}
                            </p>
                        </div>
                    </section>
                    {stage.encadrantId ? (
                        <Conversation key={stage.id} stage={stage} titre={stage.encadrantNomComplet}
                                      sousTitre={`Encadrant · ${stage.sujet}`} />
                    ) : (
                        <section className="panneau">
                            <p className="vide">La messagerie sera disponible dès qu’un encadrant sera affecté à votre stage.</p>
                        </section>
                    )}
                </>
            )}
        </StageEtudiant>
    )
}
