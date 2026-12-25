import { useCallback, useState } from 'react'
import { useSearchParams } from 'react-router-dom'
import { api } from '../../../api/client.js'
import BoutonExport from '../../../components/BoutonExport.jsx'
import Champ from '../../../components/Champ.jsx'
import EtatRequete from '../../../components/EtatRequete.jsx'
import Tiroir from '../../../components/Tiroir.jsx'
import { useEnvoi } from '../../../hooks/useEnvoi.js'
import { useRequete } from '../../../hooks/useRequete.js'
import ImportEtudiants from './ImportEtudiants.jsx'

const REGEX_EMAIL = /^\S+@\S+\.\S+$/

export default function PageGestion({ config }) {
    const [params] = useSearchParams()
    const charger = useCallback(() => api.get(config.url), [config.url])
    const { donnees, chargement, erreur, recharger } = useRequete(charger)
    const [recherche, setRecherche] = useState('')
    const [panneau, setPanneau] = useState(params.get('nouveau') === '1' ? { type: 'formulaire' } : null)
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

    return (
        <>
            <section className="bandeau-espace">
                <div>
                    <h1>{config.titre}</h1>
                    <p>{config.sousTitre}</p>
                </div>
                <div className="actions-bandeau">
                    {config.exportCsv && <BoutonExport url={config.exportCsv.url} nom={config.exportCsv.nom} />}
                    {config.importCsv && (
                        <button type="button" className="btn btn-contour" onClick={() => ouvrir('import')}>Importer (CSV)</button>
                    )}
                    <button className="btn btn-blanc" onClick={() => ouvrir('formulaire')}>+ {config.nouveau}</button>
                </div>
            </section>

            {message && <div className="alerte-ok" role="status">{message}</div>}

            <EtatRequete chargement={chargement} erreur={erreur} onRecharger={recharger}>
                {donnees && (
                    <Liste config={config} elements={donnees} recherche={recherche}
                           onRecherche={setRecherche} onAction={ouvrir} />
                )}
            </EtatRequete>

            {panneau?.type === 'formulaire' && (
                <Formulaire config={config} element={panneau.element} onFermer={fermer} onFait={termine} />
            )}
            {panneau?.type === 'import' && (
                <ImportEtudiants onTermine={(crees) => (crees > 0
                    ? termine(`${crees} étudiant${crees > 1 ? 's' : ''} importé${crees > 1 ? 's' : ''}.`)
                    : fermer())} />
            )}
            {panneau?.type === 'supprimer' && (
                <Suppression config={config} element={panneau.element} onFermer={fermer} onFait={termine} />
            )}
        </>
    )
}

function Liste({ config, elements, recherche, onRecherche, onAction }) {
    const q = recherche.trim().toLowerCase()
    const visibles = elements
        .filter((x) => !q || config.recherche(x).some((v) => (v ?? '').toLowerCase().includes(q)))
        .sort((a, b) => config.nomAffiche(a).localeCompare(config.nomAffiche(b), 'fr'))
    const n = elements.length

    return (
        <section className="panneau">
            <h2>{config.titreListe}</h2>
            <p className="sous">{n} {n > 1 ? config.pluriel : config.singulier}</p>
            <div className="champ" style={{ marginBottom: 22 }}>
                <label htmlFor="recherche">Rechercher</label>
                <input id="recherche" type="search" value={recherche} onChange={(e) => onRecherche(e.target.value)}
                       placeholder={config.placeholderRecherche} />
            </div>

            {n === 0 && <p className="vide">{config.vide}</p>}
            {n > 0 && visibles.length === 0 && <p className="vide">Aucun résultat pour cette recherche.</p>}
            {visibles.length > 0 && (
                <div className="tableau-defile">
                    <table className="tableau large">
                        <thead>
                        <tr>
                            {config.colonnes.map((c) => <th key={c.titre}>{c.titre}</th>)}
                            <th>Actions</th>
                        </tr>
                        </thead>
                        <tbody>
                        {visibles.map((x) => (
                            <tr key={x.id}>
                                {config.colonnes.map((c) => <td key={c.titre}>{c.rendu(x)}</td>)}
                                <td>
                                    <div className="actions-ligne">
                                        <button className="btn-mini" onClick={() => onAction('formulaire', x)}>Modifier</button>
                                        <button className="btn-mini danger" onClick={() => onAction('supprimer', x)}>Supprimer</button>
                                    </div>
                                </td>
                            </tr>
                        ))}
                        </tbody>
                    </table>
                </div>
            )}
        </section>
    )
}

function Formulaire({ config, element, onFermer, onFait }) {
    const edition = Boolean(element)
    const [valeurs, setValeurs] = useState(() => Object.fromEntries(
        config.champs.map((c) => [c.nom, c.type === 'password' ? '' : (element?.[c.nom] ?? '')]),
    ))
    const [manques, setManques] = useState({})
    const { occupe, erreur, envoyer } = useEnvoi()

    const changer = (e) => setValeurs((v) => ({ ...v, [e.target.name]: e.target.value }))
    const message = (nom) => manques[nom] || erreur?.details?.[nom]

    const soumettre = (e) => {
        e.preventDefault()
        const m = {}
        config.champs.forEach((c) => {
            const v = String(valeurs[c.nom]).trim()
            if (c.type === 'password') {
                if (!edition && !v) m[c.nom] = 'Le mot de passe est obligatoire'
                else if (v && v.length < 6) m[c.nom] = 'Le mot de passe doit contenir au moins 6 caractères'
            } else if (c.obligatoire && !v) {
                m[c.nom] = 'Ce champ est obligatoire'
            } else if (c.type === 'email' && v && !REGEX_EMAIL.test(v)) {
                m[c.nom] = 'Adresse email invalide'
            }
        })
        setManques(m)
        if (Object.keys(m).length > 0) return

        const corps = {}
        config.champs.forEach((c) => {
            const v = String(valeurs[c.nom]).trim()
            if (c.type === 'password') {
                if (v) corps[c.nom] = v
            } else {
                corps[c.nom] = v === '' ? null : v
            }
        })
        envoyer(
            () => (edition ? api.put(`${config.url}/${element.id}`, corps) : api.post(config.url, corps)),
            () => onFait(edition ? config.messages.modifie : config.messages.cree),
        )
    }

    return (
        <Tiroir titre={edition ? config.modifier : config.nouveau}
                sousTitre={edition ? config.nomAffiche(element) : 'Renseignez les informations ci-dessous'}
                onFermer={onFermer}>
            <form className="formulaire-tiroir" onSubmit={soumettre} noValidate>
                {config.champs.map((c) => {
                    const facultatif = !(c.obligatoire || (c.type === 'password' && !edition))
                    return (
                        <Champ key={c.nom} id={c.nom} libelle={c.libelle + (facultatif ? ' (facultatif)' : '')}
                               message={message(c.nom)}>
                            <input id={c.nom} name={c.nom} type={c.type ?? 'text'} value={valeurs[c.nom]}
                                   onChange={changer} placeholder={c.placeholder}
                                   autoComplete={c.type === 'password' ? 'new-password' : 'off'} />
                            {c.type === 'password' && (
                                <span className="aide">
                                    {edition ? 'Laissez vide pour conserver le mot de passe actuel.' : '6 caractères minimum.'}
                                </span>
                            )}
                        </Champ>
                    )
                })}
                {erreur && <div className="alerte-erreur" role="alert">{erreur.message}</div>}
                <div className="tiroir-pied">
                    <button type="button" className="btn btn-outline btn-sm" onClick={onFermer}>Annuler</button>
                    <button type="submit" className="btn btn-primary btn-sm" disabled={occupe}>
                        {occupe ? 'Enregistrement…' : (edition ? 'Enregistrer' : 'Créer')}
                    </button>
                </div>
            </form>
        </Tiroir>
    )
}

function Suppression({ config, element, onFermer, onFait }) {
    const { occupe, erreur, envoyer } = useEnvoi()

    const confirmer = () => envoyer(
        () => api.supprimer(`${config.url}/${element.id}`),
        () => onFait(config.messages.supprime),
    )

    return (
        <Tiroir titre={`Supprimer ${config.demonstratif} ?`} sousTitre={config.nomAffiche(element)} onFermer={onFermer}>
            <p className="astuce">Cette action est définitive. {config.regleSuppression}</p>
            {erreur && <div className="alerte-erreur" role="alert">{erreur.message}</div>}
            <div className="tiroir-pied">
                <button type="button" className="btn btn-outline btn-sm" onClick={onFermer}>Annuler</button>
                <button type="button" className="btn btn-danger btn-sm" disabled={occupe} onClick={confirmer}>
                    {occupe ? 'Suppression…' : 'Supprimer'}
                </button>
            </div>
        </Tiroir>
    )
}