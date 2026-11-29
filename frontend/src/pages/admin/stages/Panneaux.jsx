import { useState } from 'react'
import { api } from '../../../api/client.js'
import Tiroir from '../../../components/Tiroir.jsx'
import { STATUTS } from '../../../utils/statuts.js'

function useEnvoi() {
    const [occupe, setOccupe] = useState(false)
    const [erreur, setErreur] = useState(null)

    const envoyer = async (action, onSucces) => {
        setOccupe(true)
        setErreur(null)
        try {
            await action()
            onSucces()
        } catch (err) {
            setErreur(err)
            setOccupe(false)
        }
    }
    return { occupe, erreur, envoyer }
}

function Alerte({ erreur }) {
    return erreur ? <div className="alerte-erreur" role="alert">{erreur.message}</div> : null
}

function Champ({ id, libelle, message, children }) {
    return (
        <div className={`champ${message ? ' invalide' : ''}`}>
            <label htmlFor={id}>{libelle}</label>
            {children}
            {message && <span className="msg-erreur">{message}</span>}
        </div>
    )
}

export function FormulaireStage({ etudiants, entreprises, onFermer, onFait }) {
    const [valeurs, setValeurs] = useState({ sujet: '', etudiantId: '', entrepriseId: '', dateDebut: '', dateFin: '' })
    const [manques, setManques] = useState({})
    const { occupe, erreur, envoyer } = useEnvoi()

    const changer = (e) => setValeurs((v) => ({ ...v, [e.target.name]: e.target.value }))
    const message = (nom) => manques[nom] || erreur?.details?.[nom]

    const soumettre = (e) => {
        e.preventDefault()
        const m = {}
        if (!valeurs.sujet.trim()) m.sujet = 'Le sujet est obligatoire'
        if (!valeurs.etudiantId) m.etudiantId = 'Choisissez un étudiant'
        if (!valeurs.entrepriseId) m.entrepriseId = 'Choisissez une entreprise'
        if (valeurs.dateDebut && valeurs.dateFin && valeurs.dateFin < valeurs.dateDebut) {
            m.dateFin = 'La date de fin doit suivre la date de début'
        }
        setManques(m)
        if (Object.keys(m).length > 0) return

        envoyer(
            () => api.post('/stages', {
                sujet: valeurs.sujet.trim(),
                dateDebut: valeurs.dateDebut || null,
                dateFin: valeurs.dateFin || null,
                etudiantId: Number(valeurs.etudiantId),
                entrepriseId: Number(valeurs.entrepriseId),
            }),
            () => onFait('Stage créé.'),
        )
    }

    return (
        <Tiroir titre="Nouveau stage" sousTitre="Renseignez les informations du stage" onFermer={onFermer}>
            <form className="formulaire-tiroir" onSubmit={soumettre} noValidate>
                <Champ id="sujet" libelle="Sujet du stage" message={message('sujet')}>
                    <input id="sujet" name="sujet" value={valeurs.sujet} onChange={changer}
                           placeholder="Ex. : Application Spring Boot" />
                </Champ>
                <Champ id="etudiantId" libelle="Étudiant" message={message('etudiantId')}>
                    <select id="etudiantId" name="etudiantId" value={valeurs.etudiantId} onChange={changer}>
                        <option value="">Choisir un étudiant…</option>
                        {etudiants.map((e) => (
                            <option key={e.id} value={e.id}>{e.prenom} {e.nom}{e.matricule ? ` (${e.matricule})` : ''}</option>
                        ))}
                    </select>
                </Champ>
                <Champ id="entrepriseId" libelle="Entreprise d’accueil" message={message('entrepriseId')}>
                    <select id="entrepriseId" name="entrepriseId" value={valeurs.entrepriseId} onChange={changer}>
                        <option value="">Choisir une entreprise…</option>
                        {entreprises.map((e) => <option key={e.id} value={e.id}>{e.nom}</option>)}
                    </select>
                </Champ>
                <div className="deux-champs">
                    <Champ id="dateDebut" libelle="Date de début" message={message('dateDebut')}>
                        <input id="dateDebut" name="dateDebut" type="date" value={valeurs.dateDebut} onChange={changer} />
                    </Champ>
                    <Champ id="dateFin" libelle="Date de fin" message={message('dateFin')}>
                        <input id="dateFin" name="dateFin" type="date" value={valeurs.dateFin} onChange={changer} />
                    </Champ>
                </div>
                <Alerte erreur={erreur} />
                <div className="tiroir-pied">
                    <button type="button" className="btn btn-outline btn-sm" onClick={onFermer}>Annuler</button>
                    <button type="submit" className="btn btn-primary btn-sm" disabled={occupe}>
                        {occupe ? 'Création…' : 'Créer le stage'}
                    </button>
                </div>
            </form>
        </Tiroir>
    )
}

export function AffecterEncadrant({ stage, stages, enseignants, onFermer, onFait }) {
    const [choix, setChoix] = useState(stage.encadrantId ?? null)
    const { occupe, erreur, envoyer } = useEnvoi()
    const charge = (id) => stages.filter((s) => s.encadrantId === id).length

    const confirmer = () => envoyer(
        () => api.put(`/stages/${stage.id}/encadrant`, { enseignantId: choix }),
        () => onFait(stage.statut === 'EN_ATTENTE' ? 'Encadrant affecté, le stage est en cours.' : 'Encadrant affecté.'),
    )

    return (
        <Tiroir titre="Affecter un encadrant" sousTitre={`${stage.etudiantNomComplet} · ${stage.sujet}`} onFermer={onFermer}>
            <div>
                {enseignants.length === 0 && <p className="vide">Aucun enseignant enregistré.</p>}
                {enseignants.map((e) => {
                    const n = charge(e.id)
                    return (
                        <label key={e.id} className={`option-choix${choix === e.id ? ' choisie' : ''}`}>
                            <input type="radio" name="enseignant" checked={choix === e.id} onChange={() => setChoix(e.id)} />
                            <span>
                                <b>{e.prenom} {e.nom}</b>
                                <small>{n} stagiaire{n > 1 ? 's' : ''} encadré{n > 1 ? 's' : ''}{e.specialite ? ` · ${e.specialite}` : ''}</small>
                            </span>
                        </label>
                    )
                })}
            </div>
            <Alerte erreur={erreur} />
            <div className="tiroir-pied">
                <button type="button" className="btn btn-outline btn-sm" onClick={onFermer}>Annuler</button>
                <button type="button" className="btn btn-primary btn-sm" disabled={choix === null || occupe} onClick={confirmer}>
                    {occupe ? 'Enregistrement…' : 'Confirmer'}
                </button>
            </div>
        </Tiroir>
    )
}

export function ChangerStatut({ stage, onFermer, onFait }) {
    const [choix, setChoix] = useState(stage.statut)
    const { occupe, erreur, envoyer } = useEnvoi()
    const sansEncadrant = !stage.encadrantId

    const confirmer = () => envoyer(
        () => api.put(`/stages/${stage.id}/statut`, { statut: choix }),
        () => onFait('Statut mis à jour.'),
    )

    return (
        <Tiroir titre="Changer le statut" sousTitre={`${stage.etudiantNomComplet} · ${stage.sujet}`} onFermer={onFermer}>
            {sansEncadrant && (
                <p className="astuce">Ce stage n’a pas d’encadrant : affectez-en un avant de le faire avancer.</p>
            )}
            <div>
                {Object.entries(STATUTS).map(([cle, s]) => {
                    const bloque = sansEncadrant && cle !== 'EN_ATTENTE'
                    return (
                        <label key={cle} className={`option-choix${choix === cle ? ' choisie' : ''}${bloque ? ' bloquee' : ''}`}>
                            <input type="radio" name="statut" disabled={bloque} checked={choix === cle} onChange={() => setChoix(cle)} />
                            <span className={`badge ${s.classe}`}>{s.libelle}</span>
                        </label>
                    )
                })}
            </div>
            <Alerte erreur={erreur} />
            <div className="tiroir-pied">
                <button type="button" className="btn btn-outline btn-sm" onClick={onFermer}>Annuler</button>
                <button type="button" className="btn btn-primary btn-sm" disabled={choix === stage.statut || occupe} onClick={confirmer}>
                    {occupe ? 'Enregistrement…' : 'Confirmer'}
                </button>
            </div>
        </Tiroir>
    )
}

export function SupprimerStage({ stage, onFermer, onFait }) {
    const { occupe, erreur, envoyer } = useEnvoi()

    const confirmer = () => envoyer(
        () => api.supprimer(`/stages/${stage.id}`),
        () => onFait('Stage supprimé.'),
    )

    return (
        <Tiroir titre="Supprimer ce stage ?" sousTitre={`${stage.etudiantNomComplet} · ${stage.sujet}`} onFermer={onFermer}>
            <p className="astuce">Cette action est définitive.</p>
            <Alerte erreur={erreur} />
            <div className="tiroir-pied">
                <button type="button" className="btn btn-outline btn-sm" onClick={onFermer}>Annuler</button>
                <button type="button" className="btn btn-danger btn-sm" disabled={occupe} onClick={confirmer}>
                    {occupe ? 'Suppression…' : 'Supprimer'}
                </button>
            </div>
        </Tiroir>
    )
}