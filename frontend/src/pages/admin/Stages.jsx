import { useState } from 'react'
import { useSearchParams } from 'react-router-dom'
import { api } from '../../api/client.js'
import BoutonExport from '../../components/BoutonExport.jsx'
import EtatRequete from '../../components/EtatRequete.jsx'
import { useRequete } from '../../hooks/useRequete.js'
import { formaterDate, initiales } from '../../utils/format.js'
import { STATUTS } from '../../utils/statuts.js'
import { resumerDemandes } from '../../utils/demandes.js'
import { ProposerEncadrants, SuiviDemandes } from './stages/Encadrement.jsx'
import { ChangerStatut, FormulaireStage, SupprimerStage } from './stages/Panneaux.jsx'

const charger = async () => {
    const [stages, enseignants, etudiants, entreprises] = await Promise.all([
        api.get('/stages'),
        api.get('/enseignants'),
        api.get('/etudiants'),
        api.get('/entreprises'),
    ])
    const listes = await Promise.all(
        stages.map((s) => api.get(`/stages/${s.id}/demandes-encadrement`).catch(() => [])),
    )
    const demandes = {}
    stages.forEach((s, i) => {
        demandes[s.id] = listes[i]
    })
    return [stages, enseignants, etudiants, entreprises, demandes]
}

const FILTRES = [
    { cle: 'TOUS', libelle: 'Tous' },
    { cle: 'EN_COURS', libelle: 'En cours' },
    { cle: 'EN_ATTENTE', libelle: 'En attente' },
    { cle: 'TERMINE', libelle: 'Prêts soutenance' },
    { cle: 'SOUTENU', libelle: 'Soutenus' },
    { cle: 'VALIDE', libelle: 'Validés' },
    { cle: 'SANS', libelle: 'Sans encadrant' },
]

function correspond(stage, filtre) {
    if (filtre === 'TOUS') return true
    if (filtre === 'SANS') return !stage.encadrantId
    return stage.statut === filtre
}

export default function Stages() {
    const [params] = useSearchParams()
    const { donnees, chargement, erreur, recharger } = useRequete(charger)
    const filtreInitial = params.get('filtre')
    const [filtre, setFiltre] = useState(FILTRES.some((f) => f.cle === filtreInitial) ? filtreInitial : 'TOUS')
    const [recherche, setRecherche] = useState('')
    const [panneau, setPanneau] = useState(params.get('nouveau') === '1' ? { type: 'creer' } : null)
    const [message, setMessage] = useState('')

    const ouvrir = (type, stage) => {
        setMessage('')
        setPanneau({ type, stage })
    }
    const fermer = () => setPanneau(null)
    const termine = (texte) => {
        setMessage(texte)
        setPanneau(null)
        recharger()
    }

    return (
        <>
            <section className="bandeau-espace">
                <div>
                    <h1>Gestion des stages</h1>
                    <p>Créez un stage, proposez des encadrants et suivez le statut</p>
                </div>
                <div className="actions-bandeau">
                    <BoutonExport url="/export/stages.csv" nom="stages.csv" />
                    <button className="btn btn-blanc" onClick={() => ouvrir('creer')}>+ Nouveau stage</button>
                </div>
            </section>

            {message && <div className="alerte-ok" role="status">{message}</div>}

            <EtatRequete chargement={chargement} erreur={erreur} onRecharger={recharger}>
                {donnees && (
                    <Liste stages={donnees[0]} demandes={donnees[4]} filtre={filtre} onFiltre={setFiltre}
                           recherche={recherche} onRecherche={setRecherche} onAction={ouvrir} />
                )}
            </EtatRequete>

            {donnees && panneau?.type === 'creer' && (
                <FormulaireStage etudiants={donnees[2].filter((e) => !donnees[0].some((s) => s.etudiantId === e.id))}
                                 entreprises={donnees[3]} onFermer={fermer} onFait={termine} />
            )}
            {donnees && panneau?.type === 'proposer' && (
                <ProposerEncadrants stage={panneau.stage} stages={donnees[0]} enseignants={donnees[1]}
                                    refuses={resumerDemandes(donnees[4][panneau.stage.id]).refus.map((d) => d.enseignantId)}
                                    onFermer={fermer} onFait={termine} />
            )}
            {donnees && panneau?.type === 'suivi' && (
                <SuiviDemandes stage={panneau.stage} demandes={donnees[4][panneau.stage.id] ?? []}
                               onFermer={fermer} onProposer={() => ouvrir('proposer', panneau.stage)} />
            )}
            {donnees && panneau?.type === 'statut' && (
                <ChangerStatut stage={panneau.stage} onFermer={fermer} onFait={termine} />
            )}
            {donnees && panneau?.type === 'supprimer' && (
                <SupprimerStage stage={panneau.stage} onFermer={fermer} onFait={termine} />
            )}
        </>
    )
}

function Liste({ stages, demandes, filtre, onFiltre, recherche, onRecherche, onAction }) {
    const q = recherche.trim().toLowerCase()
    const visibles = stages
        .filter((s) => correspond(s, filtre))
        .filter((s) => !q || [s.etudiantNomComplet, s.sujet, s.entrepriseNom, s.encadrantNomComplet]
            .some((v) => (v ?? '').toLowerCase().includes(q)))
        .sort((a, b) => b.id - a.id)
    const toutRefuse = stages.filter((s) => !s.encadrantId && s.statut === 'EN_ATTENTE'
        && resumerDemandes(demandes[s.id]).etat === 'REFUSEES')

    return (
        <>
            {toutRefuse.length > 0 && (
                <section className="alerte-refus" role="status">
                    <h2>Tous les enseignants ont refusé</h2>
                    <p className="meta">Ces stages attendent de nouveaux encadrants.</p>
                    {toutRefuse.map((s) => (
                        <div className="ligne-refus" key={s.id}>
                            <span><b>{s.etudiantNomComplet}</b> · {s.sujet}</span>
                            <span className="actions-ligne">
                                <button className="btn-mini" onClick={() => onAction('suivi', s)}>Voir les refus</button>
                                <button className="btn btn-primary btn-sm" onClick={() => onAction('proposer', s)}>
                                    Proposer d’autres enseignants
                                </button>
                            </span>
                        </div>
                    ))}
                </section>
            )}

            <div className="filtres" role="group" aria-label="Filtrer par statut">
                {FILTRES.map((f) => (
                    <button key={f.cle} className={`filtre${filtre === f.cle ? ' actif' : ''}`}
                            aria-pressed={filtre === f.cle} onClick={() => onFiltre(f.cle)}>
                        {f.libelle} ({stages.filter((s) => correspond(s, f.cle)).length})
                    </button>
                ))}
            </div>

            <section className="panneau">
                <div className="champ" style={{ marginBottom: 22 }}>
                    <label htmlFor="recherche">Rechercher un stage</label>
                    <input id="recherche" type="search" value={recherche} onChange={(e) => onRecherche(e.target.value)}
                           placeholder="Nom de l’étudiant, sujet, entreprise ou encadrant" />
                </div>

                {visibles.length === 0 ? (
                    <p className="vide">Aucun stage ne correspond.</p>
                ) : (
                    <div className="tableau-defile">
                        <table className="tableau large tableau-stages">
                            <thead>
                            <tr>
                                <th>Étudiant et sujet</th><th>Entreprise</th><th>Encadrant</th>
                                <th>Période</th><th>Statut</th><th>Actions</th>
                            </tr>
                            </thead>
                            <tbody>
                            {visibles.map((s) => {
                                const resume = resumerDemandes(demandes[s.id])
                                const aDesDemandes = (demandes[s.id] ?? []).length > 0
                                return (
                                    <tr key={s.id}>
                                        <td>
                                            <div className="personne">
                                                <span className="avatar-rond">{initiales(s.etudiantNomComplet)}</span>
                                                <div><b>{s.etudiantNomComplet}</b><small>{s.sujet}</small></div>
                                            </div>
                                        </td>
                                        <td>{s.entrepriseNom}</td>
                                        <td>
                                            {s.encadrantNomComplet
                                                ?? (resume.etat === 'EN_COURS'
                                                    ? <span className="badge badge-ambre">Demande à {resume.courante?.enseignantNomComplet ?? 'l’enseignant suivant'}</span>
                                                    : resume.etat === 'REFUSEES'
                                                        ? <span className="badge badge-rouge">Refusé par tous</span>
                                                        : <span className="muet">Non affecté</span>)}
                                        </td>
                                        <td className="periode">{formaterDate(s.dateDebut)} → {formaterDate(s.dateFin)}</td>
                                        <td><span className={`badge ${STATUTS[s.statut]?.classe ?? ''}`}>{STATUTS[s.statut]?.libelle ?? s.statut}</span></td>
                                        <td>
                                            <div className="actions-ligne">
                                                {!s.encadrantId && s.statut === 'EN_ATTENTE' && resume.etat !== 'EN_COURS' && (
                                                    <button className="btn-mini" onClick={() => onAction('proposer', s)}>Proposer</button>
                                                )}
                                                {aDesDemandes && (
                                                    <button className="btn-mini" onClick={() => onAction('suivi', s)}>Suivi</button>
                                                )}
                                                <button className="btn-mini" onClick={() => onAction('statut', s)}>Statut</button>
                                                <button className="btn-mini danger" onClick={() => onAction('supprimer', s)}>Supprimer</button>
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