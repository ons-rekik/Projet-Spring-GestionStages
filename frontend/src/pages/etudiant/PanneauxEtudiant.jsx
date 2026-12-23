import { useState } from 'react'
import { api } from '../../api/client.js'
import Champ from '../../components/Champ.jsx'
import Tiroir from '../../components/Tiroir.jsx'
import { useEnvoi } from '../../hooks/useEnvoi.js'
import { STATUTS_ETAPE } from '../../utils/statuts.js'

const CHOIX_AVANCEMENT = ['A_FAIRE', 'EN_COURS', 'TERMINEE']
const REGEX_LIEN = /^https?:\/\/\S+$/i

export function MajEtape({ etape, onFermer, onFait }) {
    const [choix, setChoix] = useState(etape.statut)
    const { occupe, erreur, envoyer } = useEnvoi()

    const confirmer = () => envoyer(
        () => api.put(`/etapes/${etape.id}/avancement`, { statut: choix }),
        () => onFait('Avancement mis à jour.'),
    )

    return (
        <Tiroir titre="Mettre à jour l’étape" sousTitre={etape.titre} onFermer={onFermer}>
            <p className="astuce">
                Choisissez « Terminée » quand le travail de l’étape est fini : votre encadrant pourra alors la valider.
                Une étape validée ne peut plus être modifiée.
            </p>
            <div>
                {CHOIX_AVANCEMENT.map((cle) => (
                    <label key={cle} className={`option-choix${choix === cle ? ' choisie' : ''}`}>
                        <input type="radio" name="avancement" checked={choix === cle} onChange={() => setChoix(cle)} />
                        <span className={`badge ${STATUTS_ETAPE[cle].classe}`}>{STATUTS_ETAPE[cle].libelle}</span>
                    </label>
                ))}
            </div>
            {erreur && <div className="alerte-erreur" role="alert">{erreur.message}</div>}
            <div className="tiroir-pied">
                <button type="button" className="btn btn-outline btn-sm" onClick={onFermer}>Annuler</button>
                <button type="button" className="btn btn-primary btn-sm" disabled={choix === etape.statut || occupe} onClick={confirmer}>
                    {occupe ? 'Enregistrement…' : 'Confirmer'}
                </button>
            </div>
        </Tiroir>
    )
}

export function FormulaireLivrable({ stageId, onFermer, onFait }) {
    const [valeurs, setValeurs] = useState({ titre: '', lien: '' })
    const [manques, setManques] = useState({})
    const { occupe, erreur, envoyer } = useEnvoi()
    const changer = (e) => setValeurs((v) => ({ ...v, [e.target.name]: e.target.value }))
    const message = (nom) => manques[nom] || erreur?.details?.[nom]

    const soumettre = (e) => {
        e.preventDefault()
        const m = {}
        const lien = valeurs.lien.trim()
        if (!valeurs.titre.trim()) m.titre = 'Le titre est obligatoire'
        if (lien && !REGEX_LIEN.test(lien)) m.lien = 'Le lien doit commencer par http:// ou https://'
        setManques(m)
        if (Object.keys(m).length > 0) return

        envoyer(
            () => api.post(`/stages/${stageId}/livrables`, { titre: valeurs.titre.trim(), lien: lien || null }),
            () => onFait('Livrable ajouté.'),
        )
    }

    return (
        <Tiroir titre="Ajouter un livrable" sousTitre="Dépôt GitHub, rapport en ligne, présentation…" onFermer={onFermer}>
            <form className="formulaire-tiroir" onSubmit={soumettre} noValidate>
                <Champ id="titre" libelle="Titre" message={message('titre')}>
                    <input id="titre" name="titre" value={valeurs.titre} onChange={changer} placeholder="Ex. : Rapport v1" />
                </Champ>
                <Champ id="lien" libelle="Lien (facultatif)" message={message('lien')}>
                    <input id="lien" name="lien" value={valeurs.lien} onChange={changer} placeholder="https://github.com/…" />
                </Champ>
                {erreur && <div className="alerte-erreur" role="alert">{erreur.message}</div>}
                <div className="tiroir-pied">
                    <button type="button" className="btn btn-outline btn-sm" onClick={onFermer}>Annuler</button>
                    <button type="submit" className="btn btn-primary btn-sm" disabled={occupe}>
                        {occupe ? 'Ajout…' : 'Ajouter'}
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