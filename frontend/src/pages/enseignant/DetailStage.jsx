import { useCallback, useState } from 'react'
import { api } from '../../api/client.js'
import EtatRequete from '../../components/EtatRequete.jsx'
import { useRequete } from '../../hooks/useRequete.js'
import { formaterDate, formaterDateHeure } from '../../utils/format.js'
import { STATUTS, STATUTS_ETAPE } from '../../utils/statuts.js'
import {
    ConfirmerPretSoutenance, ConfirmerValidation, FormulaireCorrection, FormulaireEtape, FormulaireObservation, FormulaireReunion,
} from './PanneauxSuivi.jsx'
import PanneauEtape from './PanneauEtape.jsx'
import ValidationEtapes from './ValidationEtapes.jsx'

export default function DetailStage({ stage, onStageChange }) {
    const charger = useCallback(() => Promise.all([
        api.get(`/stages/${stage.id}/etapes`),
        api.get(`/stages/${stage.id}/reunions`),
        api.get(`/stages/${stage.id}/observations`),
        api.get('/soutenances'),
    ]), [stage.id])
    const { donnees, chargement, erreur, recharger } = useRequete(charger)
    const [onglet, setOnglet] = useState('etapes')
    const [panneau, setPanneau] = useState(null)
    const [message, setMessage] = useState('')

    const fermer = () => setPanneau(null)
    const ouvrir = (type, objet) => {
        setMessage('')
        setPanneau({ type, objet })
    }
    const termine = (texte) => {
        setMessage(texte)
        setPanneau(null)
        recharger()
    }
    const etapes = donnees?.[0] ?? []
    const reunions = [...(donnees?.[1] ?? [])].sort((a, b) => (b.date ?? '').localeCompare(a.date ?? ''))
    const observations = [...(donnees?.[2] ?? [])].sort((a, b) => b.id - a.id)
    const soutenance = (donnees?.[3] ?? []).find((so) => so.stageId === stage.id)
    const aValider = etapes.filter((e) => e.statut === 'TERMINEE' && !e.validee)

    return (
        <div className="detail-suivi">
            <section className="panneau">
                <div className="entete-detail">
                    <div>
                        <h2>{stage.etudiantNomComplet}</h2>
                        <p className="sous" style={{ margin: 0 }}>{stage.sujet} · {stage.entrepriseNom}</p>
                        <p className="sous" style={{ margin: '4px 0 0' }}>
                            Du {formaterDate(stage.dateDebut)} au {formaterDate(stage.dateFin)}
                        </p>
                    </div>
                    <div className="entete-actions">
                        <span className={`badge ${STATUTS[stage.statut]?.classe ?? ''}`}>{STATUTS[stage.statut]?.libelle ?? stage.statut}</span>
                        {stage.statut === 'EN_COURS' && (
                            <button className="btn btn-primary btn-sm" onClick={() => ouvrir('pret')}>Prêt pour la soutenance</button>
                        )}
                    </div>
                </div>
                {stage.statut === 'TERMINE' && (
                    <p className="astuce">Stage déclaré prêt : l’administration planifie la soutenance.</p>
                )}
            </section>

            {message && <div className="alerte-ok" role="status">{message}</div>}

            <EtatRequete chargement={chargement} erreur={erreur} onRecharger={recharger}>
                {donnees && (
                    <>
                        {soutenance && (
                            <section className="panneau">
                                <h2>Soutenance</h2>
                                <p className="sous" style={{ margin: 0 }}>
                                    {formaterDateHeure(soutenance.dateHeure)} · salle {soutenance.salle} · {soutenance.dureeMinutes} min
                                </p>
                                <p className="meta" style={{ margin: '8px 0 0' }}>
                                    Jury : {soutenance.encadrantNomComplet} (encadrant), {soutenance.presidentNomComplet} (président),{' '}
                                    {soutenance.rapporteurNomComplet} (rapporteur)
                                </p>
                            </section>
                        )}
                        <ValidationEtapes etapes={aValider}
                                          onOuvrir={(etape) => ouvrir('etape-ouverte', etape)}
                                          onValider={(etape) => ouvrir('valider', etape)}
                                          onCorriger={(etape) => ouvrir('corriger', etape)} />

                        <div className="filtres" role="group" aria-label="Sections du suivi">
                            {[['etapes', 'Étapes', etapes.length], ['reunions', 'Réunions', reunions.length],
                                ['observations', 'Observations', observations.length]].map(([cle, libelle, n]) => (
                                <button key={cle} className={`filtre${onglet === cle ? ' actif' : ''}`}
                                        aria-pressed={onglet === cle} onClick={() => setOnglet(cle)}>
                                    {libelle} ({n})
                                </button>
                            ))}
                        </div>

                        {onglet === 'etapes' && (
                            <section className="panneau">
                                <div className="entete-panneau">
                                    <h2>Étapes du stage</h2>
                                    <button className="btn btn-primary btn-sm" onClick={() => ouvrir('etape')}>+ Ajouter une étape</button>
                                </div>
                                {etapes.length === 0 && (
                                    <p className="vide">Aucune étape pour le moment. Ajoutez les grandes étapes du stage.</p>
                                )}
                                {etapes.map((e) => (
                                    <div className="element-suivi ligne" key={e.id}>
                                        <div><b>{e.titre}</b>{e.description && <small className="meta">{e.description}</small>}</div>
                                        <div className="cote-droit">
                                            <span className={`badge ${STATUTS_ETAPE[e.statut]?.classe ?? ''}`}>{STATUTS_ETAPE[e.statut]?.libelle ?? e.statut}</span>
                                            <button className="btn-mini" onClick={() => ouvrir('etape-ouverte', e)}>Ouvrir</button>
                                        </div>
                                    </div>
                                ))}
                            </section>
                        )}

                        {onglet === 'reunions' && (
                            <section className="panneau">
                                <div className="entete-panneau">
                                    <h2>Réunions de suivi</h2>
                                    <button className="btn btn-primary btn-sm" onClick={() => ouvrir('reunion')}>+ Planifier une réunion</button>
                                </div>
                                {reunions.length === 0 && <p className="vide">Aucune réunion planifiée.</p>}
                                {reunions.map((r) => (
                                    <div className="element-suivi" key={r.id}>
                                        <div className="ligne">
                                            <div><b>{formaterDateHeure(r.date)}</b><small className="meta">{r.lieu || 'Lieu non précisé'}</small></div>
                                            <button className="btn-mini" onClick={() => ouvrir('reunion', r)}>Modifier</button>
                                        </div>
                                        {r.compteRendu
                                            ? <p className="texte-suivi">{r.compteRendu}</p>
                                            : <p className="meta">Pas encore de compte rendu.</p>}
                                    </div>
                                ))}
                            </section>
                        )}

                        {onglet === 'observations' && (
                            <section className="panneau">
                                <div className="entete-panneau">
                                    <h2>Observations et recommandations</h2>
                                    <button className="btn btn-primary btn-sm" onClick={() => ouvrir('observation')}>+ Ajouter une observation</button>
                                </div>
                                {observations.length === 0 && <p className="vide">Aucune observation pour le moment.</p>}
                                {observations.map((o) => (
                                    <div className="element-suivi" key={o.id}>
                                        <small className="meta">{formaterDate(o.date)}{o.auteurNomComplet ? ` · ${o.auteurNomComplet}` : ''}</small>
                                        <p className="texte-suivi">{o.contenu}</p>
                                        {o.recommandation && <div className="recommandation"><b>Recommandation :</b> {o.recommandation}</div>}
                                    </div>
                                ))}
                            </section>
                        )}
                    </>
                )}
            </EtatRequete>

            {panneau?.type === 'etape' && <FormulaireEtape stageId={stage.id} onFermer={fermer} onFait={termine} />}
            {panneau?.type === 'reunion' && (
                <FormulaireReunion stageId={stage.id} reunion={panneau.objet} onFermer={fermer} onFait={termine} />
            )}
            {panneau?.type === 'observation' && <FormulaireObservation stageId={stage.id} onFermer={fermer} onFait={termine} />}
            {panneau?.type === 'pret' && (
                <ConfirmerPretSoutenance stage={stage} etapesRestantes={etapes.filter((e) => !e.validee).length}
                                         onFermer={fermer}
                                         onFait={(texte) => {
                                             termine(texte)
                                             onStageChange?.()
                                         }} />
            )}
            {panneau?.type === 'etape-ouverte' && (
                <PanneauEtape etape={panneau.objet} stageId={stage.id} onFermer={fermer}
                              onValider={(etape) => ouvrir('valider', etape)}
                              onCorriger={(etape) => ouvrir('corriger', etape)} />
            )}
            {panneau?.type === 'valider' && <ConfirmerValidation etape={panneau.objet} onFermer={fermer} onFait={termine} />}
            {panneau?.type === 'corriger' && <FormulaireCorrection etape={panneau.objet} onFermer={fermer} onFait={termine} />}
        </div>
    )
}