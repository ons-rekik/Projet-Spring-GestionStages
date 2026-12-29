import { useCallback } from 'react'
import { Link } from 'react-router-dom'
import { api } from '../../api/client.js'
import EtatRequete from '../../components/EtatRequete.jsx'
import { useRequete } from '../../hooks/useRequete.js'
import { correctionsEnAttente, lireCorrection } from '../../utils/corrections.js'
import { blocDate, formaterDate, formaterDateHeure } from '../../utils/format.js'
import StageEtudiant from './StageEtudiant.jsx'

export default function Suivi() {
    return <StageEtudiant>{(stage) => <Contenu key={stage.id} stage={stage} />}</StageEtudiant>
}

function Contenu({ stage }) {
    const charger = useCallback(async () => {
        const [etapes, reunions, observations] = await Promise.all([
            api.get(`/stages/${stage.id}/etapes`),
            api.get(`/stages/${stage.id}/reunions`),
            api.get(`/stages/${stage.id}/observations`),
        ])
        return { etapes, reunions, observations, maintenant: Date.now() }
    }, [stage.id])
    const { donnees, chargement, erreur, recharger } = useRequete(charger)

    return (
        <>
            <section className="bandeau-espace">
                <div>
                    <h1>Suivi de mon encadrant</h1>
                    <p>{stage.encadrantNomComplet ? `${stage.encadrantNomComplet} · réunions et messages` : 'Aucun encadrant pour le moment'}</p>
                </div>
            </section>

            <EtatRequete chargement={chargement} erreur={erreur} onRecharger={recharger}>
                {donnees && <Reunions reunions={donnees.reunions} maintenant={donnees.maintenant} />}
                {donnees && <Messages stage={stage} donnees={donnees} />}
            </EtatRequete>
        </>
    )
}

function Reunions({ reunions, maintenant }) {
    const triees = [...reunions].sort((a, b) => (a.date ?? '').localeCompare(b.date ?? ''))
    const aVenir = triees.filter((r) => new Date(r.date).getTime() >= maintenant)
    const passees = triees.filter((r) => new Date(r.date).getTime() < maintenant).reverse()
    const prochaine = aVenir[0]
    const bloc = prochaine ? blocDate(prochaine.date) : null

    return (
        <section className="panneau">
            <h2>Prochaine réunion</h2>
            <p className="sous">Planifiée par votre encadrant</p>
            {prochaine ? (
                <div className="bloc-date-ligne">
                    <div className="bloc-date sombre"><b>{bloc.jour}</b><span>{bloc.mois}</span></div>
                    <div>
                        <b className="gros-texte">{prochaine.date.split('T')[1]?.slice(0, 5)} · {prochaine.lieu || 'Lieu non précisé'}</b>
                        <small className="meta">{aVenir.length > 1 ? `${aVenir.length - 1} autre(s) réunion(s) à venir` : 'Aucune autre réunion à venir'}</small>
                    </div>
                </div>
            ) : (
                <p className="vide">Aucune réunion à venir pour le moment.</p>
            )}
            {passees.length > 0 && (
                <div className="reunions-passees">
                    <h3 className="titre-tour">Réunions passées</h3>
                    {passees.map((r) => (
                        <div className="element-suivi" key={r.id}>
                            <b>{formaterDateHeure(r.date)}</b>
                            <small className="meta">{r.lieu || 'Lieu non précisé'}</small>
                            {r.compteRendu && <p className="texte-suivi">{r.compteRendu}</p>}
                        </div>
                    ))}
                </div>
            )}
        </section>
    )
}

function Messages({ stage, donnees }) {
    const observations = [...donnees.observations].sort((a, b) => b.id - a.id)
    const enAttente = correctionsEnAttente(donnees.observations, donnees.etapes)

    return (
        <section className="panneau">
            <h2>Messages de {stage.encadrantNomComplet || 'mon encadrant'}</h2>
            <p className="sous">Observations, recommandations et corrections</p>
            {observations.length === 0 && <p className="vide">Aucun message pour le moment.</p>}
            {observations.map((o) => {
                const correction = lireCorrection(o)
                const encore = correction && enAttente.some((c) => c.etape.titre === correction.etape)
                return (
                    <div className="element-suivi message" key={o.id}>
                        <div className="ligne">
                            <div>
                                {correction
                                    ? <span className="badge badge-ambre">Correction demandée · {correction.etape}</span>
                                    : <span className="badge badge-gris">Observation</span>}
                                <small className="meta" style={{ marginTop: 8 }}>
                                    {formaterDate(o.date)}{o.auteurNomComplet ? ` · ${o.auteurNomComplet}` : ''}
                                </small>
                            </div>
                            {encore && <Link className="btn-mini" to="/espace/etudiant">Mettre à jour l’étape</Link>}
                        </div>
                        {correction
                            ? <p className="texte-suivi">{correction.message}</p>
                            : (
                                <>
                                    <p className="texte-suivi">{o.contenu}</p>
                                    {o.recommandation && <div className="recommandation"><b>Recommandation :</b> {o.recommandation}</div>}
                                </>
                            )}
                    </div>
                )
            })}
        </section>
    )
}
