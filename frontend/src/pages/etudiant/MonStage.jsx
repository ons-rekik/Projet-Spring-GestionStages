import { useCallback, useState } from 'react'
import { api } from '../../api/client.js'
import { useAuth } from '../../auth/useAuth.js'
import EtatRequete from '../../components/EtatRequete.jsx'
import { useRequete } from '../../hooks/useRequete.js'
import { correctionsEnAttente } from '../../utils/corrections.js'
import { blocDate, formaterDate } from '../../utils/format.js'
import { STATUTS, STATUTS_ETAPE } from '../../utils/statuts.js'
import { MajEtape } from './PanneauxEtudiant.jsx'
import StageEtudiant from './StageEtudiant.jsx'

const CLASSE_ROND = { A_FAIRE: '', EN_COURS: ' en-cours', TERMINEE: ' terminee', VALIDEE: ' validee' }

export default function MonStage() {
    return <StageEtudiant>{(stage) => <Contenu key={stage.id} stage={stage} />}</StageEtudiant>
}

function Contenu({ stage }) {
    const { utilisateur } = useAuth()
    const charger = useCallback(async () => {
        const [etapes, observations, soutenance] = await Promise.all([
            api.get(`/stages/${stage.id}/etapes`),
            api.get(`/stages/${stage.id}/observations`),
            api.get(`/stages/${stage.id}/soutenance`).catch((e) => {
                if (e.statut === 404) return null
                throw e
            }),
        ])
        return { etapes, observations, soutenance }
    }, [stage.id])
    const { donnees, chargement, erreur, recharger } = useRequete(charger)
    const [etapeOuverte, setEtapeOuverte] = useState(null)
    const [message, setMessage] = useState('')

    const termine = (texte) => {
        setMessage(texte)
        setEtapeOuverte(null)
        recharger()
    }

    const etapes = donnees?.etapes ?? []
    const validees = etapes.filter((e) => e.validee).length
    const pct = etapes.length ? Math.round((validees / etapes.length) * 100) : 0
    const corrections = donnees ? correctionsEnAttente(donnees.observations, etapes) : []
    const correctionDe = (etape) => corrections.find((c) => c.etape.id === etape.id)

    return (
        <>
            <section className="bandeau-espace">
                <div>
                    <h1>Bonjour {utilisateur.prenom}</h1>
                    <p>{stage.sujet} · {stage.entrepriseNom}</p>
                    <div className="puces-bandeau">
                        <span>Encadrant : {stage.encadrantNomComplet || 'non affecté pour le moment'}</span>
                        <span>{formaterDate(stage.dateDebut)} → {formaterDate(stage.dateFin)}</span>
                        <span>{STATUTS[stage.statut]?.libelle ?? stage.statut}</span>
                    </div>
                </div>
                {donnees && etapes.length > 0 && (
                    <div className="avancement-bandeau">
                        <b>{validees} étape{validees > 1 ? 's' : ''} validée{validees > 1 ? 's' : ''} sur {etapes.length}</b>
                        <div className="piste-bandeau"><div style={{ width: `${pct}%` }} /></div>
                    </div>
                )}
            </section>

            {message && <div className="alerte-ok" role="status">{message}</div>}

            <EtatRequete chargement={chargement} erreur={erreur} onRecharger={recharger}>
                {donnees && (
                    <>
                        {corrections.map((c) => (
                            <section className="alerte-correction" key={c.etape.id}>
                                <div>
                                    <h2>Votre encadrant demande une correction</h2>
                                    <p>Étape « {c.etape.titre} » : {c.message}</p>
                                </div>
                                <button className="btn btn-sm alerte-bouton" onClick={() => setEtapeOuverte(c.etape)}>
                                    Mettre à jour l’étape
                                </button>
                            </section>
                        ))}

                        <section className="rangee">
                            <div className="panneau">
                                <h2>Mes étapes</h2>
                                <p className="sous">Mettez une étape à jour quand son état change : votre encadrant la valide.</p>
                                {etapes.length === 0 && <p className="vide">Votre encadrant n’a pas encore défini d’étapes.</p>}
                                {etapes.map((e, i) => {
                                    const cle = e.validee ? 'VALIDEE' : e.statut
                                    return (
                                        <div className="element-suivi ligne" key={e.id}>
                                            <div className="etape-gauche">
                                                <span className={`rond-etape${CLASSE_ROND[cle] ?? ''}`}>{i + 1}</span>
                                                <div>
                                                    <b>{e.titre}</b>
                                                    {correctionDe(e)
                                                        ? <small className="meta texte-correction">Correction demandée</small>
                                                        : e.statut === 'TERMINEE' && !e.validee
                                                            ? <small className="meta">En attente de validation par votre encadrant</small>
                                                            : e.description && <small className="meta">{e.description}</small>}
                                                </div>
                                            </div>
                                            <div className="cote-droit">
                                                <span className={`badge ${STATUTS_ETAPE[cle]?.classe ?? ''}`}>{STATUTS_ETAPE[cle]?.libelle ?? cle}</span>
                                                {!e.validee && (
                                                    <button className="btn-mini" onClick={() => setEtapeOuverte(e)}>Mettre à jour</button>
                                                )}
                                            </div>
                                        </div>
                                    )
                                })}
                            </div>

                            <Soutenance soutenance={donnees.soutenance} soutenu={stage.statut === 'SOUTENU'} />
                        </section>
                    </>
                )}
            </EtatRequete>

            {etapeOuverte && <MajEtape etape={etapeOuverte} onFermer={() => setEtapeOuverte(null)} onFait={termine} />}
        </>
    )
}

function Soutenance({ soutenance, soutenu }) {
    if (!soutenance) {
        return (
            <div className="panneau carte-soutenance">
                <h2>Ma soutenance</h2>
                <p className="vide">
                    Aucune date pour le moment. L’administration planifie la soutenance quand votre encadrant déclare le stage prêt.
                </p>
            </div>
        )
    }
    const bloc = blocDate(soutenance.dateHeure)
    const heure = soutenance.dateHeure.split('T')[1]?.slice(0, 5)
    return (
        <div className="panneau carte-soutenance">
            <div className="entete-panneau">
                <div>
                    <h2>Ma soutenance</h2>
                    <p className="sous" style={{ margin: 0 }}>{soutenu ? 'Soutenance effectuée' : 'Fixée par l’administration'}</p>
                </div>
                {soutenu
                    ? <span className="badge badge-vert">Soutenue</span>
                    : <span className="badge badge-cyan">Planifiée</span>}
            </div>
            <div className="bloc-date-ligne">
                <div className="bloc-date"><b>{bloc.jour}</b><span>{bloc.mois}</span></div>
                <div>
                    <b className="gros-texte">{heure} · salle {soutenance.salle}</b>
                    <small className="meta">{soutenance.dureeMinutes} minutes</small>
                </div>
            </div>
            <ul className="jury-liste">
                <li><span>{soutenance.encadrantNomComplet}</span><small>Encadrant</small></li>
                <li><span>{soutenance.presidentNomComplet}</span><small>Président</small></li>
                <li><span>{soutenance.rapporteurNomComplet}</span><small>Rapporteur</small></li>
            </ul>
        </div>
    )
}
