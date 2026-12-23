import { useCallback, useState } from 'react'
import { api } from '../../api/client.js'
import { useAuth } from '../../auth/useAuth.js'
import EtatRequete from '../../components/EtatRequete.jsx'
import { useRequete } from '../../hooks/useRequete.js'
import { formaterDate, formaterDateHeure } from '../../utils/format.js'
import { STATUTS, STATUTS_ETAPE } from '../../utils/statuts.js'
import { FormulaireLivrable, MajEtape, SupprimerLivrable } from './PanneauxEtudiant.jsx'

const CLASSE_ROND = { A_FAIRE: '', EN_COURS: ' en-cours', TERMINEE: ' terminee', VALIDEE: ' validee' }

function Lien({ href }) {
    if (!href) return <span className="meta">Pas de lien</span>
    return /^https?:\/\//i.test(href)
        ? <a href={href} target="_blank" rel="noopener noreferrer">{href}</a>
        : <span>{href}</span>
}

export default function SuiviStage({ stage, selecteur }) {
    const { utilisateur } = useAuth()
    const charger = useCallback(() => Promise.all([
        api.get(`/stages/${stage.id}/etapes`),
        api.get(`/stages/${stage.id}/reunions`),
        api.get(`/stages/${stage.id}/observations`),
        api.get(`/stages/${stage.id}/livrables`),
    ]), [stage.id])
    const { donnees, chargement, erreur, recharger } = useRequete(charger)
    const [panneau, setPanneau] = useState(null)
    const [message, setMessage] = useState('')

    const ouvrir = (type, element) => {
        setMessage('')
        setPanneau({ type, element })
    }
    const fermer = () => setPanneau(null)
    const termine = (texte) => {
        setMessage(texte)
        setPanneau(null)
        recharger()
    }

    const etapes = donnees?.[0] ?? []
    const reunions = [...(donnees?.[1] ?? [])].sort((a, b) => (b.date ?? '').localeCompare(a.date ?? ''))
    const observations = [...(donnees?.[2] ?? [])].sort((a, b) => b.id - a.id)
    const livrables = [...(donnees?.[3] ?? [])].sort((a, b) => b.id - a.id)
    const validees = etapes.filter((e) => e.validee).length
    const pct = etapes.length ? Math.round((validees / etapes.length) * 100) : 0

    return (
        <>
            <section className="bandeau-espace">
                <div>
                    <h1>Bonjour {utilisateur.prenom}, voici votre stage</h1>
                    <p>{stage.sujet} · {stage.entrepriseNom}</p>
                </div>
                {donnees && etapes.length > 0 && (
                    <div className="avancement-bandeau">
                        <b>Avancement : {validees} sur {etapes.length} étape{etapes.length > 1 ? 's' : ''} validée{validees > 1 ? 's' : ''}</b>
                        <div className="piste-bandeau"><div style={{ width: `${pct}%` }} /></div>
                    </div>
                )}
            </section>

            {selecteur}

            <section className="panneau">
                <div className="infos-stage">
                    <div><small>Encadrant</small><b>{stage.encadrantNomComplet || 'Non affecté pour le moment'}</b></div>
                    <div><small>Entreprise</small><b>{stage.entrepriseNom}</b></div>
                    <div><small>Période</small><b>{formaterDate(stage.dateDebut)} → {formaterDate(stage.dateFin)}</b></div>
                    <div>
                        <small>Statut</small>
                        <span className={`badge ${STATUTS[stage.statut]?.classe ?? ''}`}>{STATUTS[stage.statut]?.libelle ?? stage.statut}</span>
                    </div>
                </div>
            </section>

            {message && <div className="alerte-ok" role="status">{message}</div>}

            <EtatRequete chargement={chargement} erreur={erreur} onRecharger={recharger}>
                {donnees && (
                    <section className="rangee">
                        <div className="col-suivi">
                            <div className="panneau">
                                <h2>Où j’en suis</h2>
                                <p className="sous">Mettez à jour chaque étape : votre encadrant la validera.</p>
                                {etapes.length === 0 && <p className="vide">Votre encadrant n’a pas encore défini d’étapes.</p>}
                                {etapes.map((e, i) => (
                                    <div className="element-suivi ligne" key={e.id}>
                                        <div className="etape-gauche">
                                            <span className={`rond-etape${CLASSE_ROND[e.statut] ?? ''}`}>{i + 1}</span>
                                            <div>
                                                <b>{e.titre}</b>
                                                {e.statut === 'TERMINEE' && !e.validee
                                                    ? <small className="meta">En attente de validation par votre encadrant</small>
                                                    : e.description && <small className="meta">{e.description}</small>}
                                            </div>
                                        </div>
                                        <div className="cote-droit">
                                            <span className={`badge ${STATUTS_ETAPE[e.statut]?.classe ?? ''}`}>{STATUTS_ETAPE[e.statut]?.libelle ?? e.statut}</span>
                                            {!e.validee && (
                                                <button className="btn-mini" onClick={() => ouvrir('etape', e)}>Mettre à jour</button>
                                            )}
                                        </div>
                                    </div>
                                ))}
                            </div>

                            <div className="panneau">
                                <h2>Réunions de suivi</h2>
                                <p className="sous">Planifiées par votre encadrant</p>
                                {reunions.length === 0 && <p className="vide">Aucune réunion planifiée pour le moment.</p>}
                                {reunions.map((r) => (
                                    <div className="element-suivi" key={r.id}>
                                        <b>{formaterDateHeure(r.date)}</b>
                                        <small className="meta">{r.lieu || 'Lieu non précisé'}</small>
                                        {r.compteRendu && <p className="texte-suivi">{r.compteRendu}</p>}
                                    </div>
                                ))}
                            </div>
                        </div>

                        <div className="col-suivi">
                            <div className="panneau">
                                <h2>Message de mon encadrant</h2>
                                <p className="sous">Observations et recommandations</p>
                                {observations.length === 0 && <p className="vide">Aucune observation pour le moment.</p>}
                                {observations.map((o) => (
                                    <div className="element-suivi" key={o.id}>
                                        <small className="meta">{formaterDate(o.date)}{o.auteurNomComplet ? ` · ${o.auteurNomComplet}` : ''}</small>
                                        <p className="texte-suivi">{o.contenu}</p>
                                        {o.recommandation && <div className="recommandation"><b>Recommandation :</b> {o.recommandation}</div>}
                                    </div>
                                ))}
                            </div>

                            <div className="panneau">
                                <div className="entete-panneau">
                                    <h2>Mes livrables</h2>
                                    <button className="btn btn-primary btn-sm" onClick={() => ouvrir('livrable')}>+ Ajouter</button>
                                </div>
                                {livrables.length === 0 && <p className="vide">Aucun livrable déposé.</p>}
                                {livrables.map((l) => (
                                    <div className="element-suivi ligne" key={l.id}>
                                        <div style={{ minWidth: 0 }}>
                                            <b>{l.titre}</b>
                                            <small className="meta"><Lien href={l.lien} /></small>
                                            <small className="meta">Déposé le {formaterDate(l.dateDepot)}</small>
                                        </div>
                                        <button className="btn-mini danger" onClick={() => ouvrir('supprimer', l)}>Supprimer</button>
                                    </div>
                                ))}
                            </div>
                        </div>
                    </section>
                )}
            </EtatRequete>

            {panneau?.type === 'etape' && <MajEtape etape={panneau.element} onFermer={fermer} onFait={termine} />}
            {panneau?.type === 'livrable' && <FormulaireLivrable stageId={stage.id} onFermer={fermer} onFait={termine} />}
            {panneau?.type === 'supprimer' && <SupprimerLivrable livrable={panneau.element} onFermer={fermer} onFait={termine} />}
        </>
    )
}