import { useState } from 'react'
import { useSearchParams } from 'react-router-dom'
import { api } from '../../api/client.js'
import BoutonExport from '../../components/BoutonExport.jsx'
import EtatRequete from '../../components/EtatRequete.jsx'
import Pagination from '../../components/Pagination.jsx'
import { useRequete } from '../../hooks/useRequete.js'
import { formaterDate, formaterNote, initiales } from '../../utils/format.js'
import { STATUTS } from '../../utils/statuts.js'
import { resumerDemandes } from '../../utils/demandes.js'
import { ProposerEncadrants, SuiviDemandes } from './stages/Encadrement.jsx'
import { EvaluerStage } from './stages/Evaluation.jsx'
import { ChangerStatut, FormulaireStage, SupprimerStage } from './stages/Panneaux.jsx'

const charger = async () => {
    const [stages, enseignants, etudiants, entreprises, charges] = await Promise.all([
        api.get('/stages'),
        api.get('/enseignants'),
        api.get('/etudiants'),
        api.get('/entreprises'),
        api.get('/enseignants/charges'),
    ])
    const listes = await Promise.all(
        stages.map((s) => api.get(`/stages/${s.id}/demandes-encadrement`).catch(() => [])),
    )
    const demandes = {}
    stages.forEach((s, i) => {
        demandes[s.id] = listes[i]
    })
    // Note des stages validés (un stage sans évaluation répond 404 : on l'ignore)
    const validesIds = stages.filter((s) => s.statut === 'VALIDE').map((s) => s.id)
    const notes = await Promise.all(validesIds.map((id) => api.get(`/stages/${id}/evaluation`).catch(() => null)))
    const evaluations = {}
    validesIds.forEach((id, i) => {
        if (notes[i]) evaluations[id] = notes[i]
    })
    return [stages, enseignants, etudiants, entreprises, demandes, charges, evaluations]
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
                    <Liste stages={donnees[0]} enseignants={donnees[1]} demandes={donnees[4]} evaluations={donnees[6]} filtre={filtre} onFiltre={setFiltre}
                           recherche={recherche} onRecherche={setRecherche} onAction={ouvrir} />
                )}
            </EtatRequete>

            {donnees && panneau?.type === 'creer' && (
                <FormulaireStage etudiants={donnees[2].filter((e) => !donnees[0].some((s) => s.etudiantId === e.id))}
                                 entreprises={donnees[3]} onFermer={fermer} onFait={termine} />
            )}
            {donnees && panneau?.type === 'proposer' && (
                <ProposerEncadrants stage={panneau.stage} charges={donnees[5]} enseignants={donnees[1]}
                                    refuses={resumerDemandes(donnees[4][panneau.stage.id]).refus.map((d) => d.enseignantId)}
                                    onFermer={fermer} onFait={termine} />
            )}
            {donnees && panneau?.type === 'suivi' && (
                <SuiviDemandes stage={panneau.stage} demandes={donnees[4][panneau.stage.id] ?? []}
                               onFermer={fermer} onProposer={() => ouvrir('proposer', panneau.stage)} />
            )}
            {donnees && panneau?.type === 'evaluer' && (
                <EvaluerStage stage={panneau.stage} evaluation={donnees[6][panneau.stage.id]} onFermer={fermer} onFait={termine} />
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

function Liste({ stages, enseignants, demandes, evaluations, filtre, onFiltre, recherche, onRecherche, onAction }) {
    const [encadrant, setEncadrant] = useState('')
    const [annee, setAnnee] = useState('')
    const [numPage, setNumPage] = useState(1)
    const [taille, setTaille] = useState(10)
    const q = recherche.trim().toLowerCase()
    const visibles = stages
        .filter((s) => correspond(s, filtre))
        .filter((s) => !encadrant || String(s.encadrantId) === encadrant)
        .filter((s) => !annee || s.anneeUniversitaire === annee)
        .filter((s) => !q || [s.etudiantNomComplet, s.sujet, s.entrepriseNom, s.encadrantNomComplet]
            .some((v) => (v ?? '').toLowerCase().includes(q)))
        .sort((a, b) => b.id - a.id)
    const toutRefuse = stages.filter((s) => !s.encadrantId && s.statut === 'EN_ATTENTE'
        && resumerDemandes(demandes[s.id]).etat === 'REFUSEES')
    const pages = Math.max(1, Math.ceil(visibles.length / taille))
    const courante = Math.min(numPage, pages)
    const affiches = visibles.slice((courante - 1) * taille, courante * taille)
    const annees = [...new Set(stages.map((s) => s.anneeUniversitaire).filter(Boolean))].sort().reverse()
    const actifs = Boolean(q) || Boolean(encadrant) || Boolean(annee) || filtre !== 'TOUS'
    const effacer = () => {
        setEncadrant('')
        setAnnee('')
        onRecherche('')
        onFiltre('TOUS')
        setNumPage(1)
    }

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
                            aria-pressed={filtre === f.cle} onClick={() => { onFiltre(f.cle); setNumPage(1) }}>
                        {f.libelle} ({stages.filter((s) => correspond(s, f.cle)).length})
                    </button>
                ))}
            </div>

            <section className="panneau">
                <p className="sous">
                    {actifs ? `${visibles.length} résultat${visibles.length > 1 ? 's' : ''} sur ${stages.length} stages`
                        : `${stages.length} stage${stages.length > 1 ? 's' : ''}`}
                </p>
                <div className="barre-filtres">
                    <div className="champ champ-recherche">
                        <label htmlFor="recherche">Rechercher un stage</label>
                        <input id="recherche" type="search" value={recherche}
                               onChange={(e) => { onRecherche(e.target.value); setNumPage(1) }}
                               placeholder="Sujet, étudiant, encadrant, entreprise…" />
                    </div>
                    <div className="champ">
                        <label htmlFor="filtre-encadrant">Encadrant</label>
                        <select id="filtre-encadrant" value={encadrant}
                                onChange={(e) => { setEncadrant(e.target.value); setNumPage(1) }}>
                            <option value="">Tous</option>
                            {[...enseignants]
                                .sort((a, b) => `${a.nom} ${a.prenom}`.localeCompare(`${b.nom} ${b.prenom}`, 'fr'))
                                .map((e) => <option key={e.id} value={String(e.id)}>{e.prenom} {e.nom}</option>)}
                        </select>
                    </div>
                    <div className="champ">
                        <label htmlFor="filtre-annee">Année universitaire</label>
                        <select id="filtre-annee" value={annee} onChange={(e) => { setAnnee(e.target.value); setNumPage(1) }}>
                            <option value="">Toutes</option>
                            {annees.map((a) => <option key={a} value={a}>{a}</option>)}
                        </select>
                    </div>
                    {actifs && <button type="button" className="lien-effacer" onClick={effacer}>Effacer les filtres</button>}
                </div>

                {visibles.length === 0 ? (
                    <div className="aucun-resultat">
                        <h3>Aucun stage ne correspond à votre recherche</h3>
                        <p>Vérifiez l’orthographe ou retirez un filtre.</p>
                        <button type="button" className="btn btn-primary btn-sm" onClick={effacer}>Effacer les filtres</button>
                    </div>
                ) : (
                    <div className="tableau-defile">
                        <table className="tableau large tableau-stages">
                            <thead>
                            <tr>
                                <th>Étudiant et sujet</th><th>Entreprise</th><th>Encadrant</th>
                                <th>Période</th><th>Année</th><th>Statut</th><th>Actions</th>
                            </tr>
                            </thead>
                            <tbody>
                            {affiches.map((s) => {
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
                                        <td>{s.anneeUniversitaire ?? '—'}</td>
                                        <td>
                                            <span className={`badge ${STATUTS[s.statut]?.classe ?? ''}`}>{STATUTS[s.statut]?.libelle ?? s.statut}</span>
                                            {evaluations[s.id] && (
                                                <span className="badge badge-vert note-stage">{formaterNote(evaluations[s.id].note)}/20</span>
                                            )}
                                        </td>
                                        <td>
                                            <div className="actions-ligne">
                                                {!s.encadrantId && s.statut === 'EN_ATTENTE' && resume.etat !== 'EN_COURS' && (
                                                    <button className="btn-mini" onClick={() => onAction('proposer', s)}>Proposer</button>
                                                )}
                                                {aDesDemandes && (
                                                    <button className="btn-mini" onClick={() => onAction('suivi', s)}>Suivi</button>
                                                )}
                                                {s.statut === 'SOUTENU' && (
                                                    <button className="btn-mini" onClick={() => onAction('evaluer', s)}>Évaluer</button>
                                                )}
                                                {s.statut === 'VALIDE' && evaluations[s.id] && (
                                                    <button className="btn-mini" onClick={() => onAction('evaluer', s)}>Modifier la note</button>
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
                <Pagination page={courante} totalPages={pages} totalElements={visibles.length} taille={taille}
                            onPage={setNumPage} onTaille={(t) => { setTaille(t); setNumPage(1) }} />
            </section>
        </>
    )
}