import { useState } from 'react'
import { useSearchParams } from 'react-router-dom'
import { api } from '../../api/client.js'
import EtatRequete from '../../components/EtatRequete.jsx'
import { useRequete } from '../../hooks/useRequete.js'
import { formaterDate, initiales } from '../../utils/format.js'
import { STATUTS } from '../../utils/statuts.js'
import { AffecterEncadrant, ChangerStatut, FormulaireStage, SupprimerStage } from './stages/Panneaux.jsx'

const charger = () => Promise.all([
    api.get('/stages'),
    api.get('/enseignants'),
    api.get('/etudiants'),
    api.get('/entreprises'),
])

const FILTRES = [
    { cle: 'TOUS', libelle: 'Tous' },
    { cle: 'EN_COURS', libelle: 'En cours' },
    { cle: 'EN_ATTENTE', libelle: 'En attente' },
    { cle: 'TERMINE', libelle: 'Terminés' },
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
                    <p>Créez un stage, affectez un encadrant et suivez le statut</p>
                </div>
                <button className="btn btn-blanc" onClick={() => ouvrir('creer')}>+ Nouveau stage</button>
            </section>

            {message && <div className="alerte-ok" role="status">{message}</div>}

            <EtatRequete chargement={chargement} erreur={erreur} onRecharger={recharger}>
                {donnees && (
                    <Liste stages={donnees[0]} filtre={filtre} onFiltre={setFiltre}
                           recherche={recherche} onRecherche={setRecherche} onAction={ouvrir} />
                )}
            </EtatRequete>

            {donnees && panneau?.type === 'creer' && (
                <FormulaireStage etudiants={donnees[2]} entreprises={donnees[3]} onFermer={fermer} onFait={termine} />
            )}
            {donnees && panneau?.type === 'encadrant' && (
                <AffecterEncadrant stage={panneau.stage} stages={donnees[0]} enseignants={donnees[1]}
                                   onFermer={fermer} onFait={termine} />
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

function Liste({ stages, filtre, onFiltre, recherche, onRecherche, onAction }) {
    const q = recherche.trim().toLowerCase()
    const visibles = stages
        .filter((s) => correspond(s, filtre))
        .filter((s) => !q || [s.etudiantNomComplet, s.sujet, s.entrepriseNom, s.encadrantNomComplet]
            .some((v) => (v ?? '').toLowerCase().includes(q)))
        .sort((a, b) => b.id - a.id)

    return (
        <>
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
                        <table className="tableau large">
                            <thead>
                            <tr>
                                <th>Étudiant et sujet</th><th>Entreprise</th><th>Encadrant</th>
                                <th>Période</th><th>Statut</th><th>Actions</th>
                            </tr>
                            </thead>
                            <tbody>
                            {visibles.map((s) => (
                                <tr key={s.id}>
                                    <td>
                                        <div className="personne">
                                            <span className="avatar-rond">{initiales(s.etudiantNomComplet)}</span>
                                            <div><b>{s.etudiantNomComplet}</b><small>{s.sujet}</small></div>
                                        </div>
                                    </td>
                                    <td>{s.entrepriseNom}</td>
                                    <td>{s.encadrantNomComplet || <span className="muet">Non affecté</span>}</td>
                                    <td className="periode">{formaterDate(s.dateDebut)} → {formaterDate(s.dateFin)}</td>
                                    <td><span className={`badge ${STATUTS[s.statut]?.classe ?? ''}`}>{STATUTS[s.statut]?.libelle ?? s.statut}</span></td>
                                    <td>
                                        <div className="actions-ligne">
                                            <button className="btn-mini" onClick={() => onAction('encadrant', s)}>
                                                {s.encadrantId ? 'Encadrant' : 'Affecter'}
                                            </button>
                                            <button className="btn-mini" onClick={() => onAction('statut', s)}>Statut</button>
                                            <button className="btn-mini danger" onClick={() => onAction('supprimer', s)}>Supprimer</button>
                                        </div>
                                    </td>
                                </tr>
                            ))}
                            </tbody>
                        </table>
                    </div>
                )}
            </section>
        </>
    )
}