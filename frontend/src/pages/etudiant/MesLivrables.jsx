import { useCallback, useState } from 'react'
import { Link } from 'react-router-dom'
import { api } from '../../api/client.js'
import EtatRequete from '../../components/EtatRequete.jsx'
import { useRequete } from '../../hooks/useRequete.js'
import { formaterDate, formaterTaille } from '../../utils/format.js'
import { iconeLivrable } from '../../utils/livrables.js'
import { SupprimerLivrable } from './PanneauxEtudiant.jsx'
import StageEtudiant from './StageEtudiant.jsx'

export default function MesLivrables() {
    return <StageEtudiant>{(stage) => <Contenu key={stage.id} stage={stage} />}</StageEtudiant>
}

function Lien({ href }) {
    return /^https?:\/\//i.test(href)
        ? <a href={href} target="_blank" rel="noopener noreferrer">{href}</a>
        : <span>{href}</span>
}

function Contenu({ stage }) {
    const charger = useCallback(async () => {
        const [livrables, etapes] = await Promise.all([
            api.get(`/stages/${stage.id}/livrables`),
            api.get(`/stages/${stage.id}/etapes`),
        ])
        return { livrables, etapes }
    }, [stage.id])
    const { donnees, chargement, erreur, recharger } = useRequete(charger)
    const [panneau, setPanneau] = useState(null)
    const [message, setMessage] = useState('')
    const [probleme, setProbleme] = useState('')

    const fermer = () => setPanneau(null)
    const termine = (texte) => {
        setMessage(texte)
        setPanneau(null)
        recharger()
    }
    const telecharger = async (livrable) => {
        setMessage('')
        setProbleme('')
        try {
            await api.telecharger(`/livrables/${livrable.id}/fichier`, livrable.nomFichier)
        } catch (e) {
            setProbleme(e.message)
        }
    }

    const livrables = [...(donnees?.livrables ?? [])].sort((a, b) => b.id - a.id)
    // Un livrable d'une étape terminée ou validée ne se supprime plus (voir LivrableService).
    const supprimable = (l) => {
        if (!l.etapeId) return true
        const etape = donnees.etapes.find((e) => e.id === l.etapeId)
        return !etape || (!etape.validee && etape.statut !== 'TERMINEE')
    }

    return (
        <>
            <section className="bandeau-espace">
                <div>
                    <h1>Mes livrables</h1>
                    <p>Rapports, code source, présentations : tout ce que votre encadrant doit pouvoir consulter.</p>
                </div>
            </section>

            {message && <div className="alerte-ok" role="status">{message}</div>}
            {probleme && <div className="alerte-erreur" role="alert">{probleme}</div>}

            <EtatRequete chargement={chargement} erreur={erreur} onRecharger={recharger}>
                {donnees && (
                    <section className="panneau">
                        <h2>{livrables.length} livrable{livrables.length > 1 ? 's' : ''} déposé{livrables.length > 1 ? 's' : ''}</h2>
                        <p className="sous">Chaque livrable est rattaché à l’étape qu’il a permis de terminer.</p>
                        {livrables.length === 0 && <p className="vide">Aucun livrable déposé pour le moment.</p>}
                        {livrables.map((l) => {
                            const icone = iconeLivrable(l.nomFichier)
                            return (
                                <div className="element-suivi ligne ligne-livrable" key={l.id}>
                                    <div className="livrable-gauche">
                                        <span className={`icone-fichier ${icone.classe}`}>{icone.texte}</span>
                                        <div style={{ minWidth: 0 }}>
                                            <b>{l.titre}</b>
                                            <small className="meta">
                                                {l.nomFichier
                                                    ? `${l.nomFichier} · ${formaterTaille(l.tailleFichier)}`
                                                    : l.lien ? <Lien href={l.lien} /> : 'Sans lien'}
                                            </small>
                                            <small className="meta">Déposé le {formaterDate(l.dateDepot)}</small>
                                        </div>
                                    </div>
                                    <div className="cote-droit">
                                        {l.etapeId
                                            ? <span className="badge badge-bleu">Étape : {l.etapeTitre}</span>
                                            : <span className="badge badge-gris">Sans étape</span>}
                                        {l.nomFichier && <button className="btn-mini" onClick={() => telecharger(l)}>Télécharger</button>}
                                        {!l.nomFichier && l.lien && /^https?:\/\//i.test(l.lien) && (
                                            <a className="btn-mini" href={l.lien} target="_blank" rel="noopener noreferrer">Ouvrir</a>
                                        )}
                                        {supprimable(l) && (
                                            <button className="btn-mini danger" onClick={() => { setMessage(''); setPanneau({ type: 'supprimer', livrable: l }) }}>
                                                Supprimer
                                            </button>
                                        )}
                                    </div>
                                </div>
                            )
                        })}
                        <p className="astuce">
                            Les livrables se déposent en terminant une tâche, depuis <Link to="/espace/etudiant">Mon stage</Link>.
                            Un livrable d’une étape terminée ou validée ne peut plus être supprimé : votre encadrant peut demander une correction.
                        </p>
                    </section>
                )}
            </EtatRequete>

            {panneau?.type === 'supprimer' && <SupprimerLivrable livrable={panneau.livrable} onFermer={fermer} onFait={termine} />}
        </>
    )
}
