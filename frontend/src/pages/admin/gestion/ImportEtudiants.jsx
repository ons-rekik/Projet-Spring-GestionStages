import { useState } from 'react'
import { api } from '../../../api/client.js'
import Tiroir from '../../../components/Tiroir.jsx'
import { formaterTaille } from '../../../utils/format.js'

const TAILLE_MAX = 1024 * 1024

function cellule(valeur) {
    let texte = String(valeur ?? '')
    if (/^[=+\-@]/.test(texte)) texte = `'${texte}`
    return `"${texte.replaceAll('"', '""')}"`
}

/** Génère la liste des comptes créés dans le navigateur : les mots de passe ne passent par aucun autre canal. */
function telechargerListe(comptes) {
    const lignes = [
        'Prénom;Nom;E-mail;Mot de passe temporaire',
        ...comptes.map((c) => [c.prenom, c.nom, c.email, c.motDePasseTemporaire].map(cellule).join(';')),
    ]
    const blob = new Blob([`\uFEFF${lignes.join('\r\n')}\r\n`], { type: 'text/csv;charset=utf-8' })
    const adresse = URL.createObjectURL(blob)
    const lien = document.createElement('a')
    lien.href = adresse
    lien.download = 'comptes-etudiants-crees.csv'
    document.body.appendChild(lien)
    lien.click()
    lien.remove()
    URL.revokeObjectURL(adresse)
}

export default function ImportEtudiants({ onTermine }) {
    const [fichier, setFichier] = useState(null)
    const [occupe, setOccupe] = useState(false)
    const [erreur, setErreur] = useState('')
    const [resultat, setResultat] = useState(null)

    const terminer = () => onTermine(resultat?.crees ?? 0)

    const choisir = (e) => {
        const choisi = e.target.files?.[0] ?? null
        setErreur('')
        if (choisi && choisi.size > TAILLE_MAX) {
            setFichier(null)
            setErreur('Fichier trop volumineux : 1 Mo maximum pour un import')
            return
        }
        setFichier(choisi)
    }

    const importer = async () => {
        if (!fichier || occupe) return
        setOccupe(true)
        setErreur('')
        const formulaire = new FormData()
        formulaire.append('fichier', fichier)
        try {
            setResultat(await api.envoyer('/import/etudiants', formulaire))
        } catch (err) {
            setErreur(err.message)
        } finally {
            setOccupe(false)
        }
    }

    const telechargerModele = async () => {
        setErreur('')
        try {
            await api.telecharger('/import/etudiants/modele.csv', 'modele-import-etudiants.csv')
        } catch (err) {
            setErreur(err.message)
        }
    }

    return (
        <Tiroir large titre="Importer des étudiants"
                sousTitre="Créez plusieurs comptes d’un coup depuis un fichier CSV (200 lignes maximum)."
                onFermer={terminer}>
            {!resultat && (
                <>
                    <div className="etape-import">
                        <div>
                            <b>1. Téléchargez le modèle</b>
                            <small>Colonnes : nom, prénom, e-mail (obligatoires), matricule, filière, niveau</small>
                        </div>
                        <button type="button" className="btn btn-outline btn-sm" onClick={telechargerModele}>Modèle CSV</button>
                    </div>

                    <label className="zone-depot">
                        <input type="file" accept=".csv,text/csv,text/plain" onChange={choisir} />
                        <b>{fichier ? fichier.name : '2. Choisissez votre fichier CSV'}</b>
                        <small>{fichier ? formaterTaille(fichier.size) : 'Cliquez ou déposez le fichier ici'}</small>
                    </label>

                    {erreur && <div className="alerte-erreur" role="alert">{erreur}</div>}
                    <div className="tiroir-pied">
                        <button type="button" className="btn btn-outline btn-sm" onClick={terminer}>Annuler</button>
                        <button type="button" className="btn btn-primary btn-sm" disabled={!fichier || occupe} onClick={importer}>
                            {occupe ? 'Import en cours…' : 'Importer'}
                        </button>
                    </div>
                </>
            )}

            {resultat && <Resultat resultat={resultat} onTerminer={terminer} />}
        </Tiroir>
    )
}

function Resultat({ resultat, onTerminer }) {
    const { crees, comptes, erreurs } = resultat
    return (
        <>
            <div className="resume-import">
                <span className={crees > 0 ? 'ok' : ''}>{crees} étudiant{crees > 1 ? 's' : ''} créé{crees > 1 ? 's' : ''}</span>
                <span className={erreurs.length > 0 ? 'attention' : ''}>
                    {erreurs.length} ligne{erreurs.length > 1 ? 's' : ''} ignorée{erreurs.length > 1 ? 's' : ''}
                </span>
            </div>

            {crees > 0 && (
                <section>
                    <h3 className="titre-petit">Comptes créés</h3>
                    <div className="tableau-defile">
                        <table className="tableau compact">
                            <thead><tr><th>Étudiant</th><th>Mot de passe temporaire</th></tr></thead>
                            <tbody>
                            {comptes.map((c) => (
                                <tr key={c.email}>
                                    <td><b>{c.prenom} {c.nom}</b><small>{c.email}</small></td>
                                    <td><code className="mdp-temporaire">{c.motDePasseTemporaire}</code></td>
                                </tr>
                            ))}
                            </tbody>
                        </table>
                    </div>
                    <div className="actions-mdp">
                        <button type="button" className="btn btn-outline btn-sm" onClick={() => telechargerListe(comptes)}>
                            Télécharger la liste (CSV)
                        </button>
                    </div>
                    <p className="alerte-attention">
                        Notez ces mots de passe maintenant : ils ne seront plus affichés. Chaque étudiant peut le changer dans « Mon profil ».
                    </p>
                </section>
            )}

            {erreurs.length > 0 && (
                <section>
                    <h3 className="titre-petit">Lignes ignorées</h3>
                    <ul className="liste-erreurs-import">
                        {erreurs.map((e) => (
                            <li key={e.ligne}><b>Ligne {e.ligne}</b> · {e.message}</li>
                        ))}
                    </ul>
                </section>
            )}

            <div className="tiroir-pied">
                <button type="button" className="btn btn-primary btn-sm" onClick={onTerminer}>Terminer</button>
            </div>
        </>
    )
}
