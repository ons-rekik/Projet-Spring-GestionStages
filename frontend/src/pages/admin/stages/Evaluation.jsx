import { useState } from 'react'
import { api } from '../../../api/client.js'
import Champ from '../../../components/Champ.jsx'
import Tiroir from '../../../components/Tiroir.jsx'
import { useEnvoi } from '../../../hooks/useEnvoi.js'
import { formaterNote } from '../../../utils/format.js'

const MAX = 1000
const FORMAT_NOTE = /^\d{1,2}([.,]\d{1,2})?$/

/** Saisie (ou correction) de la note finale d'un stage soutenu : enregistrer la note valide le stage. */
export function EvaluerStage({ stage, evaluation, onFermer, onFait }) {
    const edition = Boolean(evaluation)
    const [note, setNote] = useState(edition ? formaterNote(evaluation.note) : '')
    const [appreciation, setAppreciation] = useState(evaluation?.appreciation ?? '')
    const [manque, setManque] = useState('')
    const { occupe, erreur, envoyer } = useEnvoi()

    const soumettre = (e) => {
        e.preventDefault()
        const saisie = note.trim()
        const valeur = Number(saisie.replace(',', '.'))
        if (!FORMAT_NOTE.test(saisie) || valeur < 0 || valeur > 20) {
            setManque('Entrez une note entre 0 et 20 (deux décimales au maximum)')
            return
        }
        setManque('')
        envoyer(
            () => api.put(`/stages/${stage.id}/evaluation`, { note: valeur, appreciation: appreciation.trim() || null }),
            () => onFait(edition ? 'Note modifiée.' : 'Stage évalué et validé : l’étudiant a été prévenu.'),
        )
    }

    return (
        <Tiroir titre={edition ? 'Modifier la note' : 'Évaluer le stage'}
                sousTitre={`${stage.etudiantNomComplet} · ${stage.sujet}`} onFermer={onFermer}>
            <form className="formulaire-tiroir" onSubmit={soumettre} noValidate>
                <p className="astuce">
                    {edition
                        ? 'Le stage est déjà validé : la correction de la note ne renvoie pas de notification.'
                        : 'Enregistrer la note valide le stage et prévient l’étudiant. La note reste modifiable ensuite.'}
                </p>
                <Champ id="note" libelle="Note sur 20" message={manque}>
                    <input id="note" inputMode="decimal" value={note} placeholder="Ex. : 14,5" autoComplete="off"
                           onChange={(e) => setNote(e.target.value)} />
                    <span className="aide">Entre 0 et 20, deux décimales au maximum.</span>
                </Champ>
                <Champ id="appreciation" libelle="Appréciation (facultatif)">
                    <textarea id="appreciation" rows={5} maxLength={MAX} value={appreciation}
                              onChange={(e) => setAppreciation(e.target.value)} />
                    <span className="aide compteur">{appreciation.length} / {MAX}</span>
                </Champ>
                {erreur && <div className="alerte-erreur" role="alert">{erreur.message}</div>}
                <div className="tiroir-pied">
                    <button type="button" className="btn btn-outline btn-sm" onClick={onFermer}>Annuler</button>
                    <button type="submit" className="btn btn-primary btn-sm" disabled={occupe}>
                        {occupe ? 'Enregistrement…' : (edition ? 'Enregistrer' : 'Enregistrer et valider le stage')}
                    </button>
                </div>
            </form>
        </Tiroir>
    )
}
