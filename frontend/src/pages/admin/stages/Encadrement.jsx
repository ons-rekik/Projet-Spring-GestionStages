import { useState } from 'react'
import { api } from '../../../api/client.js'
import Tiroir from '../../../components/Tiroir.jsx'
import { useEnvoi } from '../../../hooks/useEnvoi.js'
import { formaterDateHeure } from '../../../utils/format.js'
import { CAPACITE_PAR_DEFAUT, classeCharge } from '../../../utils/charge.js'
import { resumerDemandes } from '../../../utils/demandes.js'
import { STATUTS_DEMANDE } from '../../../utils/statuts.js'

export function ProposerEncadrants({ stage, charges, enseignants, refuses, onFermer, onFait }) {
    const [ids, setIds] = useState([])
    const [source, setSource] = useState(null)
    const [cible, setCible] = useState(null)
    const [inclureRefuses, setInclureRefuses] = useState(false)
    const { occupe, erreur, envoyer } = useEnvoi()

    const minimum = inclureRefuses ? 1 : 2
    const parId = (id) => enseignants.find((e) => e.id === id)
    const chargeDe = (id) => {
        const c = charges.find((x) => x.enseignantId === id)
        return { charge: c?.charge ?? 0, capacite: c?.capaciteMax ?? CAPACITE_PAR_DEFAUT }
    }
    const disponibles = enseignants.filter((e) => !ids.includes(e.id) && (inclureRefuses || !refuses.includes(e.id)))
    const nomsRefuses = refuses.map((id) => parId(id)).filter(Boolean).map((e) => `${e.prenom} ${e.nom}`)

    const ajouter = (e) => {
        const id = Number(e.target.value)
        if (id) setIds((liste) => [...liste, id])
    }
    const basculerRefuses = (e) => {
        const coche = e.target.checked
        setInclureRefuses(coche)
        if (!coche) setIds((liste) => liste.filter((id) => !refuses.includes(id)))
    }
    const retirer = (index) => setIds((liste) => liste.filter((_, i) => i !== index))
    const deplacer = (de, vers) => {
        if (de === null || vers < 0 || vers >= ids.length || de === vers) return
        setIds((liste) => {
            const copie = [...liste]
            const [element] = copie.splice(de, 1)
            copie.splice(vers, 0, element)
            return copie
        })
    }
    const finGlisse = () => {
        setSource(null)
        setCible(null)
    }

    const confirmer = () => {
        const premier = parId(ids[0])
        envoyer(
            () => api.post(`/stages/${stage.id}/demandes-encadrement`, { enseignantIds: ids, inclureRefuses }),
            () => onFait(`Demande envoyée à ${premier ? `${premier.prenom} ${premier.nom}` : 'l’enseignant n°1'}.`),
        )
    }

    return (
        <Tiroir titre="Proposer des encadrants" sousTitre={`${stage.etudiantNomComplet} · ${stage.sujet}`} onFermer={onFermer}>
            {nomsRefuses.length > 0 && (
                <div className="astuce">
                    <p style={{ margin: 0 }}>Ont déjà refusé ce stage : {nomsRefuses.join(', ')}.</p>
                    <label className="case-refuses">
                        <input type="checkbox" checked={inclureRefuses} onChange={basculerRefuses} />
                        <span>Inclure aussi les enseignants qui ont refusé (à utiliser après en avoir discuté avec eux)</span>
                    </label>
                </div>
            )}

            {ids.length === 0 && (
                <p className="meta">
                    {inclureRefuses
                        ? 'Choisissez au moins 1 enseignant (accord déjà obtenu par téléphone), puis classez-les si vous en proposez plusieurs.'
                        : 'Choisissez au moins 2 enseignants, puis classez-les par ordre de préférence.'}
                </p>
            )}
            <ol className="liste-ordre">
                {ids.map((id, i) => {
                    const e = parId(id)
                    const { charge, capacite } = chargeDe(id)
                    return (
                        <li key={id}
                            className={`ligne-ordre${source === i ? ' glisse' : ''}${cible === i && source !== i ? ' cible' : ''}`}
                            draggable
                            onDragStart={(ev) => {
                                setSource(i)
                                ev.dataTransfer.effectAllowed = 'move'
                                ev.dataTransfer.setData('text/plain', String(i))
                            }}
                            onDragOver={(ev) => {
                                ev.preventDefault()
                                setCible(i)
                            }}
                            onDrop={(ev) => {
                                ev.preventDefault()
                                deplacer(source, i)
                                finGlisse()
                            }}
                            onDragEnd={finGlisse}>
                            <span className="rang">{i + 1}</span>
                            <span>
                                <b>{e ? `${e.prenom} ${e.nom}` : `Enseignant ${id}`}</b>
                                <small>
                                    {[e?.specialite, refuses.includes(id) ? 'a refusé au tour précédent' : null].filter(Boolean).join(' · ')}
                                </small>
                            </span>
                            <span className={`badge ${classeCharge(charge, capacite)}`}>{charge}/{capacite} stagiaires</span>
                            <span className="fleches">
                                <button type="button" className="carre" aria-label="Monter" disabled={i === 0}
                                        onClick={() => deplacer(i, i - 1)}>↑</button>
                                <button type="button" className="carre" aria-label="Descendre" disabled={i === ids.length - 1}
                                        onClick={() => deplacer(i, i + 1)}>↓</button>
                                <button type="button" className="carre retirer" aria-label="Retirer de la liste"
                                        onClick={() => retirer(i)}>×</button>
                            </span>
                        </li>
                    )
                })}
            </ol>

            <div className="champ">
                <label htmlFor="ajout-enseignant">Ajouter un enseignant</label>
                <select id="ajout-enseignant" value="" onChange={ajouter} disabled={disponibles.length === 0}>
                    <option value="">{disponibles.length === 0 ? 'Aucun autre enseignant disponible' : 'Choisir un enseignant…'}</option>
                    {disponibles.map((e) => {
                        const { charge, capacite } = chargeDe(e.id)
                        const complet = charge >= capacite
                        return (
                            <option key={e.id} value={e.id} disabled={complet}>
                                {e.prenom} {e.nom}{refuses.includes(e.id) ? ' (a refusé)' : ''}
                                {complet ? ` · complet (${charge}/${capacite})` : ` · ${charge}/${capacite}`}
                            </option>
                        )
                    })}
                </select>
                <span className="aide">Un enseignant qui a atteint sa capacité d’encadrement ne peut pas être choisi.</span>
            </div>

            <p className="astuce">
                La demande part au n°1. S’il refuse, elle passe au n°2, et ainsi de suite.
                {inclureRefuses && ' Avec l’option cochée, un seul enseignant suffit.'}
                Glissez les lignes ou utilisez les flèches pour changer l’ordre.
            </p>

            {erreur && <div className="alerte-erreur" role="alert">{erreur.message}</div>}
            <div className="tiroir-pied">
                <button type="button" className="btn btn-outline btn-sm" onClick={onFermer}>Annuler</button>
                <button type="button" className="btn btn-primary btn-sm" disabled={ids.length < minimum || occupe} onClick={confirmer}>
                    {occupe ? 'Envoi…' : 'Envoyer la demande au n°1'}
                </button>
            </div>
        </Tiroir>
    )
}

function detail(d) {
    switch (d.statut) {
        case 'REFUSEE':
            return `${formaterDateHeure(d.dateReponse)}${d.motifRefus ? ` · Motif : « ${d.motifRefus} »` : ' · Aucun motif'}`
        case 'ACCEPTEE':
            return `Acceptée le ${formaterDateHeure(d.dateReponse)}`
        case 'EN_ATTENTE':
            return `Demande envoyée le ${formaterDateHeure(d.dateEnvoi)}`
        case 'EN_FILE':
            return 'Recevra la demande si le précédent refuse'
        default:
            return 'Demande annulée'
    }
}

const CLASSE_PASTILLE = { REFUSEE: 'p-refusee', EN_ATTENTE: 'p-attente', ACCEPTEE: 'p-acceptee' }

export function SuiviDemandes({ stage, demandes, onFermer, onProposer }) {
    const tours = [...new Set(demandes.map((d) => d.tour))].sort((a, b) => b - a)
    const { etat } = resumerDemandes(demandes)

    return (
        <Tiroir titre="Suivi de la demande" sousTitre={`${stage.etudiantNomComplet} · ${stage.sujet}`} onFermer={onFermer}>
            {demandes.length === 0 && <p className="vide">Aucune demande pour ce stage.</p>}
            {etat === 'REFUSEES' && (
                <div className="alerte-erreur" role="status">Tous les enseignants de ce tour ont refusé. Proposez-en d’autres.</div>
            )}
            {tours.map((tour) => (
                <div key={tour}>
                    {tours.length > 1 && <h3 className="titre-tour">Tour {tour}</h3>}
                    <ol className="chrono">
                        {demandes.filter((d) => d.tour === tour).sort((a, b) => a.ordre - b.ordre).map((d) => (
                            <li key={d.id} className="etape-chrono">
                                <span className={`puce-etape ${CLASSE_PASTILLE[d.statut] ?? ''}`}>{d.ordre}</span>
                                <b>{d.enseignantNomComplet}</b>{' '}
                                <span className={`badge ${STATUTS_DEMANDE[d.statut]?.classe ?? ''}`}>{STATUTS_DEMANDE[d.statut]?.libelle ?? d.statut}</span>
                                <small>{detail(d)}</small>
                            </li>
                        ))}
                    </ol>
                </div>
            ))}
            <div className="tiroir-pied">
                <button type="button" className="btn btn-outline btn-sm" onClick={onFermer}>Fermer</button>
                {!stage.encadrantId && etat !== 'EN_COURS' && (
                    <button type="button" className="btn btn-primary btn-sm" onClick={onProposer}>
                        {demandes.length === 0 ? 'Proposer des encadrants' : 'Proposer d’autres enseignants'}
                    </button>
                )}
            </div>
        </Tiroir>
    )
}
