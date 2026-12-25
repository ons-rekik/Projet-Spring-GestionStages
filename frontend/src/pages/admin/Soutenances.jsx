import { useState } from 'react'
import { api } from '../../api/client.js'
import BoutonExport from '../../components/BoutonExport.jsx'
import EtatRequete from '../../components/EtatRequete.jsx'
import { useRequete } from '../../hooks/useRequete.js'
import { formaterDate, initiales } from '../../utils/format.js'
import { AnnulerSoutenance, FormulaireSoutenance, MarquerSoutenu } from './soutenances/Panneaux.jsx'

const UN_JOUR = 86400000

const charger = async () => {
    const [stages, enseignants, soutenances] = await Promise.all([
        api.get('/stages'),
        api.get('/enseignants'),
        api.get('/soutenances'),
    ])
    return { stages, enseignants, soutenances, maintenant: Date.now() }
}

function etatSoutenance(soutenance, stage, maintenant) {
    if (stage?.statut === 'SOUTENU' || stage?.statut === 'VALIDE') {
        return { cle: 'SOUTENUE', libelle: 'Soutenue', classe: 'badge-gris' }
    }
    const instant = new Date(soutenance.dateHeure).getTime()
    if (instant <= maintenant) return { cle: 'A_CLORE', libelle: 'À clôturer', classe: 'badge-ambre' }
    const jours = Math.ceil((instant - maintenant) / UN_JOUR)
    if (jours <= 7) return { cle: 'PROCHE', libelle: `Dans ${jours} jour${jours > 1 ? 's' : ''}`, classe: 'badge-ambre' }
    return { cle: 'PLANIFIEE', libelle: 'Planifiée', classe: 'badge-cyan' }
}

export default function Soutenances() {
    const { donnees, chargement, erreur, recharger } = useRequete(charger)
    const [panneau, setPanneau] = useState(null)
    const [message, setMessage] = useState('')

    const ouvrir = (type, stage, soutenance) => {
        setMessage('')
        setPanneau({ type, stage, soutenance })
    }
    const fermer = () => setPanneau(null)
    const termine = (texte) => {
        setMessage(texte)
        setPanneau(null)
        recharger()
    }

    const prets = donnees
        ? donnees.stages.filter((s) => s.statut === 'TERMINE' && !donnees.soutenances.some((so) => so.stageId === s.id))
        : []
    const proches = donnees
        ? donnees.soutenances.filter((so) => etatSoutenance(so, donnees.stages.find((s) => s.id === so.stageId),
            donnees.maintenant).cle === 'PROCHE').length
        : 0

    return (
        <>
            <section className="bandeau-espace">
                <div>
                    <h1>Soutenances</h1>
                    <p>
                        {donnees
                            ? `${prets.length} stage${prets.length > 1 ? 's' : ''} prêt${prets.length > 1 ? 's' : ''} à planifier · ${proches} soutenance${proches > 1 ? 's' : ''} dans les 7 jours`
                            : 'Planifiez les soutenances et suivez-les'}
                    </p>
                </div>
                <div className="actions-bandeau">
                    <BoutonExport url="/export/soutenances.csv" nom="soutenances.csv" />
                </div>
            </section>

            {message && <div className="alerte-ok" role="status">{message}</div>}

            <EtatRequete chargement={chargement} erreur={erreur} onRecharger={recharger}>
                {donnees && <Contenu donnees={donnees} prets={prets} onAction={ouvrir} />}
            </EtatRequete>

            {donnees && panneau?.type === 'planifier' && (
                <FormulaireSoutenance stage={panneau.stage} soutenance={panneau.soutenance}
                                      enseignants={donnees.enseignants} onFermer={fermer} onFait={termine} />
            )}
            {donnees && panneau?.type === 'soutenu' && (
                <MarquerSoutenu stage={panneau.stage} onFermer={fermer} onFait={termine} />
            )}
            {donnees && panneau?.type === 'annuler' && (
                <AnnulerSoutenance stage={panneau.stage} onFermer={fermer} onFait={termine} />
            )}
        </>
    )
}

function Contenu({ donnees, prets, onAction }) {
    const { stages, soutenances, maintenant } = donnees

    return (
        <>
            <section className="panneau">
                <h2>Prêts pour la soutenance</h2>
                <p className="sous">Stages déclarés prêts par leur encadrant, sans date pour le moment.</p>
                {prets.length === 0 && <p className="vide">Aucun stage en attente de planification.</p>}
                {prets.map((s) => (
                    <div className="ligne-pret" key={s.id}>
                        <div className="personne">
                            <span className="avatar-rond">{initiales(s.etudiantNomComplet)}</span>
                            <div><b>{s.etudiantNomComplet}</b><small>{s.sujet} · encadrant {s.encadrantNomComplet}</small></div>
                        </div>
                        <button className="btn btn-primary btn-sm" onClick={() => onAction('planifier', s, null)}>Planifier</button>
                    </div>
                ))}
            </section>

            <section className="panneau">
                <h2>Soutenances planifiées</h2>
                <p className="sous">Triées par date.</p>
                {soutenances.length === 0 ? (
                    <p className="vide">Aucune soutenance planifiée.</p>
                ) : (
                    <div className="tableau-defile">
                        <table className="tableau large tableau-soutenances">
                            <thead>
                            <tr><th>Date</th><th>Étudiant et sujet</th><th>Salle</th><th>Jury</th><th>Statut</th><th>Actions</th></tr>
                            </thead>
                            <tbody>
                            {soutenances.map((so) => {
                                const stage = stages.find((s) => s.id === so.stageId)
                                const etat = etatSoutenance(so, stage, maintenant)
                                const [jour, heure = ''] = so.dateHeure.split('T')
                                return (
                                    <tr key={so.id}>
                                        <td className="periode">
                                            <b>{formaterDate(jour)}</b>
                                            <small>{heure.slice(0, 5)} · {so.dureeMinutes} min</small>
                                        </td>
                                        <td><b>{so.etudiantNomComplet}</b><small>{so.stageSujet}</small></td>
                                        <td>{so.salle}</td>
                                        <td>
                                            <small>Encadrant : {so.encadrantNomComplet}</small>
                                            <small>Président : {so.presidentNomComplet}</small>
                                            <small>Rapporteur : {so.rapporteurNomComplet}</small>
                                        </td>
                                        <td><span className={`badge ${etat.classe}`}>{etat.libelle}</span></td>
                                        <td>
                                            <div className="actions-ligne">
                                                {etat.cle === 'A_CLORE' && stage?.statut === 'TERMINE' && (
                                                    <button className="btn-mini" onClick={() => onAction('soutenu', stage, so)}>Marquer soutenu</button>
                                                )}
                                                {etat.cle !== 'SOUTENUE' && stage && (
                                                    <>
                                                        <button className="btn-mini" onClick={() => onAction('planifier', stage, so)}>Modifier</button>
                                                        <button className="btn-mini danger" onClick={() => onAction('annuler', stage, so)}>Annuler</button>
                                                    </>
                                                )}
                                            </div>
                                        </td>
                                    </tr>
                                )
                            })}
                            </tbody>
                        </table>
                    </div>
                )}
            </section>
        </>
    )
}
