import { useState } from 'react'
import { api } from '../../api/client.js'
import Champ from '../../components/Champ.jsx'
import Tiroir from '../../components/Tiroir.jsx'
import { useEnvoi } from '../../hooks/useEnvoi.js'
import { formaterTaille } from '../../utils/format.js'
import { ACCEPT_FICHIERS, iconeLivrable, titreDepuisNom, verifierFichier } from '../../utils/livrables.js'

const REGEX_LIEN = /^https?:\/\/\S+$/i

/** Terminer une tâche : l'étudiant joint le livrable (fichier ou lien) qui prouve le travail de l'étape. */
export function TerminerEtape({ stageId, etape, onFermer, onFait }) {
    const [mode, setMode] = useState('fichier')
    const [fichier, setFichier] = useState(null)
    const [refus, setRefus] = useState('')
    const [survol, setSurvol] = useState(false)
    const [valeurs, setValeurs] = useState({ titre: '', lien: '' })
    const [titreAuto, setTitreAuto] = useState('')
    const [manques, setManques] = useState({})
    const { occupe, erreur, envoyer } = useEnvoi()
    const changer = (e) => setValeurs((v) => ({ ...v, [e.target.name]: e.target.value }))
    const message = (nom) => manques[nom] || erreur?.details?.[nom]

    const choisir = (liste) => {
        const choisi = liste?.[0]
        if (!choisi) return
        setRefus(verifierFichier(choisi))
        setFichier(choisi)
        setManques({})
        // Le titre proposé suit le fichier choisi, tant que l'étudiant ne l'a pas modifié lui-même.
        const propose = titreDepuisNom(choisi.name)
        setValeurs((v) => (!v.titre.trim() || v.titre === titreAuto ? { ...v, titre: propose } : v))
        setTitreAuto(propose)
    }
    const retirer = () => {
        setFichier(null)
        setRefus('')
    }

    const soumettre = (e) => {
        e.preventDefault()
        const m = {}
        const titre = valeurs.titre.trim()
        const lien = valeurs.lien.trim()
        if (!titre) m.titre = 'Le titre est obligatoire'
        else if (titre.length > 150) m.titre = '150 caractères maximum'
        if (mode === 'fichier') {
            if (!fichier) m.fichier = 'Choisissez un fichier'
            else if (refus) m.fichier = refus
        } else if (!lien) {
            m.lien = 'Le lien est obligatoire'
        } else if (!REGEX_LIEN.test(lien)) {
            m.lien = 'Le lien doit commencer par http:// ou https://'
        }
        setManques(m)
        if (Object.keys(m).length > 0) return

        const donnees = new FormData()
        donnees.append('titre', titre)
        if (mode === 'fichier') donnees.append('fichier', fichier)
        else donnees.append('lien', lien)
        envoyer(
            () => api.envoyer(`/stages/${stageId}/etapes/${etape.id}/terminer`, donnees),
            () => onFait('Tâche terminée : votre livrable est envoyé à votre encadrant.'),
        )
    }

    const icone = fichier ? iconeLivrable(fichier.name) : null
    const erreurFichier = refus || manques.fichier

    return (
        <Tiroir titre="Terminer la tâche" sousTitre={etape.titre} onFermer={onFermer}>
            <form className="formulaire-tiroir" onSubmit={soumettre} noValidate>
                <p className="astuce">
                    Votre livrable est rattaché à l’étape « {etape.titre} » et envoyé à votre encadrant. L’étape passe à « Terminée ».
                </p>
                <div className="segment" role="group" aria-label="Type de livrable">
                    <button type="button" className={mode === 'fichier' ? 'actif' : ''} aria-pressed={mode === 'fichier'}
                            onClick={() => setMode('fichier')}>Fichier</button>
                    <button type="button" className={mode === 'lien' ? 'actif' : ''} aria-pressed={mode === 'lien'}
                            onClick={() => setMode('lien')}>Lien</button>
                </div>

                {mode === 'fichier' && (
                    <>
                        <label className={`zone-depot${survol ? ' survol' : ''}${erreurFichier ? ' refusee' : ''}`}
                               onDragOver={(e) => { e.preventDefault(); setSurvol(true) }}
                               onDragLeave={() => setSurvol(false)}
                               onDrop={(e) => { e.preventDefault(); setSurvol(false); choisir(e.dataTransfer.files) }}>
                            <input type="file" accept={ACCEPT_FICHIERS}
                                   onChange={(e) => { choisir(e.target.files); e.target.value = '' }} />
                            <b>Glissez votre fichier ici</b>
                            <small>ou cliquez pour parcourir vos fichiers</small>
                            <small>PDF, Word, PowerPoint, ZIP, images · 10 Mo maximum</small>
                        </label>
                        {fichier && (
                            <div className={`fichier-choisi${refus ? ' refuse' : ''}`}>
                                <span className={`icone-fichier ${icone.classe}`}>{icone.texte}</span>
                                <div style={{ flex: 1, minWidth: 0 }}>
                                    <b>{fichier.name}</b>
                                    <small className="meta">{formaterTaille(fichier.size)}</small>
                                </div>
                                <button type="button" className="carre retirer" aria-label="Retirer le fichier" onClick={retirer}>✕</button>
                            </div>
                        )}
                        {erreurFichier && <div className="alerte-erreur" role="alert">{erreurFichier}</div>}
                    </>
                )}

                <Champ id="titre" libelle="Titre" message={message('titre')}>
                    <input id="titre" name="titre" value={valeurs.titre} onChange={changer} placeholder="Ex. : Rapport v1" />
                </Champ>
                {mode === 'lien' && (
                    <Champ id="lien" libelle="Lien" message={message('lien')}>
                        <input id="lien" name="lien" value={valeurs.lien} onChange={changer} placeholder="https://github.com/…" />
                    </Champ>
                )}
                {erreur && <div className="alerte-erreur" role="alert">{erreur.message}</div>}
                <div className="tiroir-pied">
                    <button type="button" className="btn btn-outline btn-sm" onClick={onFermer}>Annuler</button>
                    <button type="submit" className="btn btn-primary btn-sm" disabled={occupe || (mode === 'fichier' && Boolean(refus))}>
                        {occupe ? 'Envoi…' : 'Terminer la tâche'}
                    </button>
                </div>
            </form>
        </Tiroir>
    )
}

export function SupprimerLivrable({ livrable, onFermer, onFait }) {
    const { occupe, erreur, envoyer } = useEnvoi()

    const confirmer = () => envoyer(
        () => api.supprimer(`/livrables/${livrable.id}`),
        () => onFait('Livrable supprimé.'),
    )

    return (
        <Tiroir titre="Supprimer ce livrable ?" sousTitre={livrable.titre} onFermer={onFermer}>
            <p className="astuce">Cette action est définitive.</p>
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