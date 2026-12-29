import { useState } from 'react'
import { api } from '../../../api/client.js'
import Champ from '../../../components/Champ.jsx'
import Tiroir from '../../../components/Tiroir.jsx'
import { useEnvoi } from '../../../hooks/useEnvoi.js'

function Pied({ occupe, erreur, onFermer, libelle, libelleOccupe, danger = false }) {
    return (
        <>
            {erreur && <div className="alerte-erreur" role="alert">{erreur.message}</div>}
            <div className="tiroir-pied">
                <button type="button" className="btn btn-outline btn-sm" onClick={onFermer}>Annuler</button>
                <button type="submit" className={`btn ${danger ? 'btn-danger' : 'btn-primary'} btn-sm`} disabled={occupe}>
                    {occupe ? libelleOccupe : libelle}
                </button>
            </div>
        </>
    )
}

function valeursInitiales(soutenance) {
    if (!soutenance) {
        return { date: '', heure: '09:00', duree: '45', salle: '', presidentId: '', rapporteurId: '' }
    }
    const [date, heure = ''] = soutenance.dateHeure.split('T')
    return {
        date,
        heure: heure.slice(0, 5),
        duree: String(soutenance.dureeMinutes),
        salle: soutenance.salle ?? '',
        presidentId: String(soutenance.presidentId ?? ''),
        rapporteurId: String(soutenance.rapporteurId ?? ''),
    }
}

export function FormulaireSoutenance({ stage, soutenance, enseignants, onFermer, onFait }) {
    const [valeurs, setValeurs] = useState(() => valeursInitiales(soutenance))
    const [manques, setManques] = useState({})
    const { occupe, erreur, envoyer } = useEnvoi()
    const jury = enseignants.filter((e) => e.id !== stage.encadrantId)

    const changer = (e) => setValeurs((v) => ({ ...v, [e.target.name]: e.target.value }))
    const message = (nom) => manques[nom] || erreur?.details?.[nom]

    const soumettre = (e) => {
        e.preventDefault()
        const m = {}
        if (!valeurs.date) m.date = 'Choisissez une date'
        if (!valeurs.heure) m.heure = 'Choisissez une heure'
        if (valeurs.date && valeurs.heure && new Date(`${valeurs.date}T${valeurs.heure}`) <= new Date()) {
            m.date = 'La date doit être dans le futur'
        }
        const duree = Number(valeurs.duree)
        if (!duree || duree < 15 || duree > 240) m.duree = 'Entre 15 et 240 minutes'
        if (!valeurs.salle.trim()) m.salle = 'La salle est obligatoire'
        if (!valeurs.presidentId) m.presidentId = 'Choisissez le président du jury'
        if (!valeurs.rapporteurId) m.rapporteurId = 'Choisissez le rapporteur'
        if (valeurs.presidentId && valeurs.presidentId === valeurs.rapporteurId) {
            m.rapporteurId = 'Le rapporteur doit être différent du président'
        }
        setManques(m)
        if (Object.keys(m).length > 0) return

        envoyer(
            () => api.put(`/stages/${stage.id}/soutenance`, {
                dateHeure: `${valeurs.date}T${valeurs.heure}`,
                dureeMinutes: duree,
                salle: valeurs.salle.trim(),
                presidentId: Number(valeurs.presidentId),
                rapporteurId: Number(valeurs.rapporteurId),
            }),
            () => onFait(soutenance
                ? 'Soutenance modifiée. L’étudiant et le jury sont prévenus.'
                : 'Soutenance planifiée. L’étudiant et le jury sont prévenus.'),
        )
    }

    return (
        <Tiroir titre={soutenance ? 'Modifier la soutenance' : 'Planifier la soutenance'}
                sousTitre={`${stage.etudiantNomComplet} · ${stage.sujet}`} onFermer={onFermer}>
            <form className="formulaire-tiroir" onSubmit={soumettre} noValidate>
                <div className="deux-champs">
                    <Champ id="date" libelle="Date" message={message('date')}>
                        <input id="date" name="date" type="date" value={valeurs.date} onChange={changer} />
                    </Champ>
                    <Champ id="heure" libelle="Heure" message={message('heure')}>
                        <input id="heure" name="heure" type="time" value={valeurs.heure} onChange={changer} />
                    </Champ>
                </div>
                <div className="deux-champs">
                    <Champ id="duree" libelle="Durée (minutes)" message={message('duree') || message('dureeMinutes')}>
                        <input id="duree" name="duree" type="number" min="15" max="240" step="5"
                               value={valeurs.duree} onChange={changer} />
                    </Champ>
                    <Champ id="salle" libelle="Salle" message={message('salle')}>
                        <input id="salle" name="salle" value={valeurs.salle} onChange={changer} placeholder="Ex. : A1" />
                    </Champ>
                </div>
                <Champ id="encadrant" libelle="Encadrant (membre du jury)">
                    <input id="encadrant" value={stage.encadrantNomComplet ?? ''} readOnly style={{ background: 'var(--bg)' }} />
                </Champ>
                <Champ id="presidentId" libelle="Président du jury" message={message('presidentId')}>
                    <select id="presidentId" name="presidentId" value={valeurs.presidentId} onChange={changer}>
                        <option value="">Choisir un enseignant…</option>
                        {jury.map((e) => <option key={e.id} value={e.id}>{e.prenom} {e.nom}</option>)}
                    </select>
                </Champ>
                <Champ id="rapporteurId" libelle="Rapporteur" message={message('rapporteurId')}>
                    <select id="rapporteurId" name="rapporteurId" value={valeurs.rapporteurId} onChange={changer}>
                        <option value="">Choisir un enseignant…</option>
                        {jury.map((e) => <option key={e.id} value={e.id}>{e.prenom} {e.nom}</option>)}
                    </select>
                </Champ>
                <p className="meta">Le jury réunit 3 enseignants différents : l’encadrant, le président et le rapporteur.</p>
                <Pied occupe={occupe} erreur={erreur} onFermer={onFermer}
                      libelle={soutenance ? 'Enregistrer' : 'Enregistrer et prévenir'} libelleOccupe="Enregistrement…" />
            </form>
        </Tiroir>
    )
}

export function MarquerSoutenu({ stage, onFermer, onFait }) {
    const { occupe, erreur, envoyer } = useEnvoi()
    const soumettre = (e) => {
        e.preventDefault()
        envoyer(
            () => api.put(`/stages/${stage.id}/soutenu`, {}),
            () => onFait(`Stage de ${stage.etudiantNomComplet} marqué comme soutenu.`),
        )
    }
    return (
        <Tiroir titre="Marquer comme soutenu ?" sousTitre={`${stage.etudiantNomComplet} · ${stage.sujet}`} onFermer={onFermer}>
            <form className="formulaire-tiroir" onSubmit={soumettre} noValidate>
                <p className="texte-suivi">Le stage passe au statut « Soutenu » et l’étudiant en est informé.</p>
                <Pied occupe={occupe} erreur={erreur} onFermer={onFermer} libelle="Confirmer" libelleOccupe="Enregistrement…" />
            </form>
        </Tiroir>
    )
}

export function AnnulerSoutenance({ stage, onFermer, onFait }) {
    const { occupe, erreur, envoyer } = useEnvoi()
    const soumettre = (e) => {
        e.preventDefault()
        envoyer(
            () => api.supprimer(`/stages/${stage.id}/soutenance`),
            () => onFait('Soutenance annulée. Le stage reste prêt à être replanifié.'),
        )
    }
    return (
        <Tiroir titre="Annuler cette soutenance ?" sousTitre={`${stage.etudiantNomComplet} · ${stage.sujet}`} onFermer={onFermer}>
            <form className="formulaire-tiroir" onSubmit={soumettre} noValidate>
                <p className="texte-suivi">La date et le jury seront supprimés. Vous pourrez en planifier une nouvelle.</p>
                <Pied occupe={occupe} erreur={erreur} onFermer={onFermer} danger
                      libelle="Annuler la soutenance" libelleOccupe="Annulation…" />
            </form>
        </Tiroir>
    )
}
