import { useState } from 'react'
import { api } from '../../api/client.js'
import { useAuth } from '../../auth/useAuth.js'
import Champ from '../../components/Champ.jsx'
import Tiroir from '../../components/Tiroir.jsx'
import { useEnvoi } from '../../hooks/useEnvoi.js'

function PiedFormulaire({ occupe, erreur, onFermer, libelle, libelleOccupe }) {
    return (
        <>
            {erreur && <div className="alerte-erreur" role="alert">{erreur.message}</div>}
            <div className="tiroir-pied">
                <button type="button" className="btn btn-outline btn-sm" onClick={onFermer}>Annuler</button>
                <button type="submit" className="btn btn-primary btn-sm" disabled={occupe}>
                    {occupe ? libelleOccupe : libelle}
                </button>
            </div>
        </>
    )
}

export function FormulaireEtape({ stageId, onFermer, onFait }) {
    const [valeurs, setValeurs] = useState({ titre: '', description: '' })
    const [manque, setManque] = useState('')
    const { occupe, erreur, envoyer } = useEnvoi()
    const changer = (e) => setValeurs((v) => ({ ...v, [e.target.name]: e.target.value }))

    const soumettre = (e) => {
        e.preventDefault()
        if (!valeurs.titre.trim()) {
            setManque('Le titre est obligatoire')
            return
        }
        setManque('')
        envoyer(
            () => api.post(`/stages/${stageId}/etapes`, {
                titre: valeurs.titre.trim(),
                description: valeurs.description.trim() || null,
            }),
            () => onFait('Étape ajoutée.'),
        )
    }

    return (
        <Tiroir titre="Nouvelle étape" sousTitre="Ex. : analyse des besoins, développement, rapport final" onFermer={onFermer}>
            <form className="formulaire-tiroir" onSubmit={soumettre} noValidate>
                <Champ id="titre" libelle="Titre de l’étape" message={manque || erreur?.details?.titre}>
                    <input id="titre" name="titre" value={valeurs.titre} onChange={changer} />
                </Champ>
                <Champ id="description" libelle="Description (facultatif)" message={erreur?.details?.description}>
                    <textarea id="description" name="description" rows={4} value={valeurs.description} onChange={changer} />
                </Champ>
                <PiedFormulaire occupe={occupe} erreur={erreur} onFermer={onFermer}
                                libelle="Ajouter l’étape" libelleOccupe="Ajout…" />
            </form>
        </Tiroir>
    )
}

export function FormulaireReunion({ stageId, reunion, onFermer, onFait }) {
    const edition = Boolean(reunion)
    const [valeurs, setValeurs] = useState({
        date: reunion?.date?.slice(0, 16) ?? '',
        lieu: reunion?.lieu ?? '',
        compteRendu: reunion?.compteRendu ?? '',
    })
    const [manque, setManque] = useState('')
    const { occupe, erreur, envoyer } = useEnvoi()
    const changer = (e) => setValeurs((v) => ({ ...v, [e.target.name]: e.target.value }))

    const soumettre = (e) => {
        e.preventDefault()
        if (!valeurs.date) {
            setManque('La date et l’heure sont obligatoires')
            return
        }
        setManque('')
        const corps = {
            date: valeurs.date,
            lieu: valeurs.lieu.trim() || null,
            compteRendu: valeurs.compteRendu.trim() || null,
        }
        envoyer(
            () => (edition ? api.put(`/reunions/${reunion.id}`, corps) : api.post(`/stages/${stageId}/reunions`, corps)),
            () => onFait(edition ? 'Réunion mise à jour.' : 'Réunion planifiée.'),
        )
    }

    return (
        <Tiroir titre={edition ? 'Modifier la réunion' : 'Planifier une réunion'}
                sousTitre={edition ? 'Ajoutez le compte rendu après la réunion' : 'Date et lieu (compte rendu à remplir après la réunion)'}
                onFermer={onFermer}>
            <form className="formulaire-tiroir" onSubmit={soumettre} noValidate>
                <Champ id="date" libelle="Date et heure" message={manque || erreur?.details?.date}>
                    <input id="date" name="date" type="datetime-local" value={valeurs.date} onChange={changer} />
                </Champ>
                <Champ id="lieu" libelle="Lieu (facultatif)" message={erreur?.details?.lieu}>
                    <input id="lieu" name="lieu" value={valeurs.lieu} onChange={changer} placeholder="Ex. : IIT Sfax, salle B12" />
                </Champ>
                <Champ id="compteRendu" libelle="Compte rendu (facultatif)" message={erreur?.details?.compteRendu}>
                    <textarea id="compteRendu" name="compteRendu" rows={5} value={valeurs.compteRendu} onChange={changer} />
                </Champ>
                <PiedFormulaire occupe={occupe} erreur={erreur} onFermer={onFermer}
                                libelle={edition ? 'Enregistrer' : 'Planifier'} libelleOccupe="Enregistrement…" />
            </form>
        </Tiroir>
    )
}

export function FormulaireObservation({ stageId, onFermer, onFait }) {
    const { utilisateur } = useAuth()
    const [valeurs, setValeurs] = useState({ contenu: '', recommandation: '' })
    const [manque, setManque] = useState('')
    const { occupe, erreur, envoyer } = useEnvoi()
    const changer = (e) => setValeurs((v) => ({ ...v, [e.target.name]: e.target.value }))

    const soumettre = (e) => {
        e.preventDefault()
        if (!valeurs.contenu.trim()) {
            setManque('Écrivez votre observation')
            return
        }
        setManque('')
        envoyer(
            () => api.post(`/stages/${stageId}/observations`, {
                contenu: valeurs.contenu.trim(),
                recommandation: valeurs.recommandation.trim() || null,
                auteurId: utilisateur.id,
            }),
            () => onFait('Observation publiée.'),
        )
    }

    return (
        <Tiroir titre="Nouvelle observation" sousTitre="L’étudiant la verra dans son espace" onFermer={onFermer}>
            <form className="formulaire-tiroir" onSubmit={soumettre} noValidate>
                <Champ id="contenu" libelle="Observation" message={manque || erreur?.details?.contenu}>
                    <textarea id="contenu" name="contenu" rows={5} value={valeurs.contenu} onChange={changer}
                              placeholder="Ex. : Très bon travail sur l’analyse." />
                </Champ>
                <Champ id="recommandation" libelle="Recommandation (facultatif)" message={erreur?.details?.recommandation}>
                    <textarea id="recommandation" name="recommandation" rows={3} value={valeurs.recommandation}
                              onChange={changer} placeholder="Ex. : Pense à ajouter des tests." />
                </Champ>
                <PiedFormulaire occupe={occupe} erreur={erreur} onFermer={onFermer}
                                libelle="Publier" libelleOccupe="Publication…" />
            </form>
        </Tiroir>
    )
}

export function ConfirmerValidation({ etape, onFermer, onFait }) {
    const { occupe, erreur, envoyer } = useEnvoi()

    const soumettre = (e) => {
        e.preventDefault()
        envoyer(
            () => api.put(`/etapes/${etape.id}/validation`, {}),
            () => onFait(`Étape « ${etape.titre} » validée.`),
        )
    }

    return (
        <Tiroir titre="Valider cette étape ?" sousTitre={etape.titre} onFermer={onFermer}>
            <form className="formulaire-tiroir" onSubmit={soumettre} noValidate>
                <p className="texte-suivi">
                    Une fois validée, l’étape est verrouillée : l’étudiant ne pourra plus la modifier.
                    Il en sera informé.
                </p>
                <PiedFormulaire occupe={occupe} erreur={erreur} onFermer={onFermer}
                                libelle="Valider l’étape" libelleOccupe="Validation…" />
            </form>
        </Tiroir>
    )
}

export function FormulaireCorrection({ etape, onFermer, onFait }) {
    const [commentaire, setCommentaire] = useState('')
    const [manque, setManque] = useState('')
    const { occupe, erreur, envoyer } = useEnvoi()

    const soumettre = (e) => {
        e.preventDefault()
        if (!commentaire.trim()) {
            setManque('Expliquez ce que l’étudiant doit corriger')
            return
        }
        setManque('')
        envoyer(
            () => api.put(`/etapes/${etape.id}/correction`, { commentaire: commentaire.trim() }),
            () => onFait(`Étape « ${etape.titre} » renvoyée en correction.`),
        )
    }

    return (
        <Tiroir titre="Demander une correction" sousTitre={etape.titre} onFermer={onFermer}>
            <form className="formulaire-tiroir" onSubmit={soumettre} noValidate>
                <Champ id="commentaire" libelle="Message à l’étudiant" message={manque || erreur?.details?.commentaire}>
                    <textarea id="commentaire" rows={5} value={commentaire} maxLength={1500}
                              onChange={(e) => setCommentaire(e.target.value)}
                              placeholder="Ex. : Ajoute des tests unitaires avant de redéclarer l’étape terminée." />
                </Champ>
                <p className="meta">L’étape repasse « En cours » et le message apparaît dans les observations.</p>
                <PiedFormulaire occupe={occupe} erreur={erreur} onFermer={onFermer}
                                libelle="Envoyer la demande" libelleOccupe="Envoi…" />
            </form>
        </Tiroir>
    )
}

export function ConfirmerPretSoutenance({ stage, etapesRestantes, onFermer, onFait }) {
    const { occupe, erreur, envoyer } = useEnvoi()

    const soumettre = (e) => {
        e.preventDefault()
        envoyer(
            () => api.put(`/stages/${stage.id}/pret-soutenance`, {}),
            () => onFait('Stage déclaré prêt pour la soutenance. L’administration est prévenue.'),
        )
    }

    return (
        <Tiroir titre="Prêt pour la soutenance ?" sousTitre={`${stage.etudiantNomComplet} · ${stage.sujet}`} onFermer={onFermer}>
            <form className="formulaire-tiroir" onSubmit={soumettre} noValidate>
                <p className="texte-suivi">
                    L’administration sera prévenue et planifiera la date de soutenance.
                </p>
                {etapesRestantes > 0 && (
                    <p className="astuce">
                        {etapesRestantes} étape{etapesRestantes > 1 ? 's ne sont' : ' n’est'} pas encore validée{etapesRestantes > 1 ? 's' : ''}.
                        Vous pouvez tout de même continuer.
                    </p>
                )}
                <PiedFormulaire occupe={occupe} erreur={erreur} onFermer={onFermer}
                                libelle="Confirmer" libelleOccupe="Envoi…" />
            </form>
        </Tiroir>
    )
}
