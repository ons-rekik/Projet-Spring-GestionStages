import { useCallback, useEffect, useState } from 'react'
import { useSearchParams } from 'react-router-dom'
import { api } from '../../../api/client.js'
import BoutonExport from '../../../components/BoutonExport.jsx'
import Champ from '../../../components/Champ.jsx'
import EtatRequete from '../../../components/EtatRequete.jsx'
import Pagination from '../../../components/Pagination.jsx'
import Tiroir from '../../../components/Tiroir.jsx'
import { useEnvoi } from '../../../hooks/useEnvoi.js'
import { useRequete } from '../../../hooks/useRequete.js'
import ImportEtudiants from './ImportEtudiants.jsx'

const REGEX_EMAIL = /^\S+@\S+\.\S+$/

export default function PageGestion({ config }) {
    const [params] = useSearchParams()
    const serveur = Boolean(config.serveur)
    const [criteres, setCriteres] = useState({ q: '', page: 1, taille: 10 })
    const charger = useCallback(() => {
        if (config.charger) return config.charger()
        if (!config.serveur) return api.get(config.url)
        const requete = new URLSearchParams()
        Object.entries(criteres).forEach(([cle, valeur]) => {
            if (valeur !== '' && valeur != null) requete.set(cle, valeur)
        })
        return api.get(`${config.serveur.url}/recherche?${requete}`)
    }, [config, criteres])
    const { donnees, chargement, erreur, recharger } = useRequete(charger)
    const chargerOptions = useCallback(
        () => (config.serveur ? api.get(`${config.serveur.url}/filtres`) : Promise.resolve(null)),
        [config],
    )
    const options = useRequete(chargerOptions)
    const changerCriteres = useCallback((modif) => setCriteres((c) => ({ ...c, ...modif })), [])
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
        options.recharger()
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
                {donnees && !serveur && (
                    <Liste config={config} elements={donnees} recherche={recherche}
                           onRecherche={setRecherche} onAction={ouvrir} />
                )}
                {donnees && serveur && (
                    <ListeServeur config={config} page={donnees} options={options.donnees} criteres={criteres}
                                  onCriteres={changerCriteres} onAction={ouvrir} />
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

function Tableau({ config, elements, onAction }) {
    return (
        <div className="tableau-defile">
            <table className="tableau large">
                <thead>
                <tr>
                    {config.colonnes.map((c) => <th key={c.titre}>{c.titre}</th>)}
                    <th>Actions</th>
                </tr>
                </thead>
                <tbody>
                {elements.map((x) => (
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
    )
}

/** Liste dont la recherche, les filtres et la pagination sont faits par le serveur. */
function ListeServeur({ config, page, options, criteres, onCriteres, onAction }) {
    const [saisie, setSaisie] = useState(criteres.q)
    // La recherche part 300 ms après la dernière frappe, pour ne pas interroger le serveur à chaque lettre.
    useEffect(() => {
        const minuteur = setTimeout(() => {
            if (saisie !== criteres.q) onCriteres({ q: saisie, page: 1 })
        }, 300)
        return () => clearTimeout(minuteur)
    }, [saisie, criteres.q, onCriteres])
    const actifs = Boolean(criteres.q) || config.serveur.filtres.some((f) => criteres[f.cle])
    const effacer = () => {
        setSaisie('')
        onCriteres({ q: '', ...Object.fromEntries(config.serveur.filtres.map((f) => [f.cle, ''])), page: 1 })
    }
    const n = page.totalElements

    return (
        <section className="panneau">
            <h2>{config.titreListe}</h2>
            <p className="sous">
                {actifs ? `${n} résultat${n > 1 ? 's' : ''}` : `${n} ${n > 1 ? config.pluriel : config.singulier}`}
            </p>
            <div className="barre-filtres">
                <div className="champ champ-recherche">
                    <label htmlFor="recherche">Rechercher</label>
                    <input id="recherche" type="search" value={saisie} onChange={(e) => setSaisie(e.target.value)}
                           placeholder={config.placeholderRecherche} />
                </div>
                {config.serveur.filtres.map((f) => (
                    <div className="champ" key={f.cle}>
                        <label htmlFor={`filtre-${f.cle}`}>{f.libelle}</label>
                        <select id={`filtre-${f.cle}`} value={criteres[f.cle] ?? ''}
                                onChange={(e) => onCriteres({ [f.cle]: e.target.value, page: 1 })}>
                            <option value="">{f.toutes}</option>
                            {(options?.[f.source] ?? []).map((v) => <option key={v} value={v}>{v}</option>)}
                        </select>
                    </div>
                ))}
                {actifs && <button type="button" className="lien-effacer" onClick={effacer}>Effacer les filtres</button>}
            </div>

            {n === 0 && !actifs && <p className="vide">{config.vide}</p>}
            {n === 0 && actifs && (
                <div className="aucun-resultat">
                    <h3>Aucun {config.singulier} ne correspond à votre recherche</h3>
                    <p>Vérifiez l’orthographe ou retirez un filtre.</p>
                    <button type="button" className="btn btn-primary btn-sm" onClick={effacer}>Effacer les filtres</button>
                </div>
            )}
            {n > 0 && <Tableau config={config} elements={page.contenu} onAction={onAction} />}
            <Pagination page={page.page} totalPages={page.totalPages} totalElements={n} taille={page.taille}
                        onPage={(p) => onCriteres({ page: p })} onTaille={(t) => onCriteres({ taille: t, page: 1 })} />
        </section>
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
            {visibles.length > 0 && <Tableau config={config} elements={visibles} onAction={onAction} />}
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

    const optionsDe = (c, v) => (typeof c.options === 'function' ? c.options(v) : c.options)
    const changer = (e) => {
        const { name, value } = e.target
        setValeurs((v) => {
            const suivant = { ...v, [name]: value }
            // une liste qui dépend d'une autre (niveau selon filière) se vide si sa valeur n'y figure plus
            config.champs.forEach((c) => {
                if (c.type === 'select' && c.nom !== name && suivant[c.nom] && !optionsDe(c, suivant).includes(suivant[c.nom])) {
                    suivant[c.nom] = ''
                }
            })
            return suivant
        })
    }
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
            } else if (c.type === 'number' && v && (!Number.isInteger(Number(v)) || Number(v) < c.min || Number(v) > c.max)) {
                m[c.nom] = `Entrez un nombre entier entre ${c.min} et ${c.max}`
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
                corps[c.nom] = v === '' ? null : (c.type === 'number' ? Number(v) : v)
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
                            {c.type === 'select' ? (
                                <select id={c.nom} name={c.nom} value={valeurs[c.nom]} onChange={changer}>
                                    <option value="">Choisir…</option>
                                    {/* une ancienne valeur saisie à la main reste sélectionnable */}
                                    {[...optionsDe(c, valeurs), ...(valeurs[c.nom] && !optionsDe(c, valeurs).includes(valeurs[c.nom]) ? [valeurs[c.nom]] : [])]
                                        .map((o) => <option key={o} value={o}>{o}</option>)}
                                </select>
                            ) : (
                                <input id={c.nom} name={c.nom} type={c.type ?? 'text'} value={valeurs[c.nom]}
                                       onChange={changer} placeholder={c.placeholder} min={c.min} max={c.max}
                                       autoComplete={c.type === 'password' ? 'new-password' : 'off'} />
                            )}
                            {c.aide && <span className="aide">{c.aide}</span>}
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