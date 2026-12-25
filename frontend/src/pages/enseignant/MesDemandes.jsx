import { useCallback, useState } from 'react'
import { api } from '../../api/client.js'
import { useAuth } from '../../auth/useAuth.js'
import Champ from '../../components/Champ.jsx'
import EtatRequete from '../../components/EtatRequete.jsx'
import { useEnvoi } from '../../hooks/useEnvoi.js'
import { useRequete } from '../../hooks/useRequete.js'
import { formaterDateHeure } from '../../utils/format.js'

export default function MesDemandes() {
    const { utilisateur } = useAuth()
    const charger = useCallback(() => api.get(`/demandes-encadrement?enseignantId=${utilisateur.id}`), [utilisateur.id])
    const { donnees, chargement, erreur, recharger } = useRequete(charger)
    const [message, setMessage] = useState('')
    const n = donnees?.length ?? 0

    const traitee = (texte) => {
        setMessage(texte)
        recharger()
    }

    return (
        <>
            <section className="bandeau-espace">
                <div>
                    <h1>Demandes d’encadrement</h1>
                    <p>
                        {donnees
                            ? `${n} demande${n > 1 ? 's' : ''} ${n > 1 ? 'attendent' : 'attend'} votre réponse. Si vous refusez, elle passe à l’enseignant suivant.`
                            : 'L’administration vous propose d’encadrer des stages'}
                    </p>
                </div>
            </section>

            {message && <div className="alerte-ok" role="status">{message}</div>}

            <EtatRequete chargement={chargement} erreur={erreur} onRecharger={recharger}>
                {donnees && (
                    donnees.length === 0
                        ? <section className="panneau"><p className="vide">Aucune demande en attente pour le moment.</p></section>
                        : (
                            <div className="liste-demandes">
                                {donnees.map((d) => (
                                    <CarteDemande key={d.id} demande={d} enseignantId={utilisateur.id} onFait={traitee} />
                                ))}
                            </div>
                        )
                )}
            </EtatRequete>
        </>
    )
}

function CarteDemande({ demande, enseignantId, onFait }) {
    const [refus, setRefus] = useState(false)
    const [motif, setMotif] = useState('')
    const { occupe, erreur, envoyer } = useEnvoi()

    const accepter = () => envoyer(
        () => api.put(`/demandes-encadrement/${demande.id}/accepter`, { enseignantId }),
        () => onFait(`Vous encadrez maintenant ${demande.etudiantNomComplet}. Le stage est en cours.`),
    )
    const refuser = () => envoyer(
        () => api.put(`/demandes-encadrement/${demande.id}/refuser`, { enseignantId, motif: motif.trim() || null }),
        () => onFait('Refus enregistré. La demande passe à l’enseignant suivant.'),
    )

    return (
        <article className="carte-demande">
            <h2>{demande.etudiantNomComplet}</h2>
            <p className="meta">{demande.stageSujet} · reçue le {formaterDateHeure(demande.dateEnvoi)}</p>
            <span className="rang-demande">Proposition n°{demande.ordre} dans l’ordre choisi par l’administration</span>

            {refus && (
                <Champ id={`motif-${demande.id}`} libelle="Motif du refus (facultatif, visible par l’administration)"
                       message={erreur?.details?.motif}>
                    <textarea id={`motif-${demande.id}`} rows={3} maxLength={500} value={motif}
                              onChange={(e) => setMotif(e.target.value)}
                              placeholder="Ex. : Je suis déjà complet ce semestre." />
                </Champ>
            )}
            {erreur && !erreur.details?.motif && <div className="alerte-erreur" role="alert">{erreur.message}</div>}

            <div className="actions-demande">
                {!refus ? (
                    <>
                        <button type="button" className="btn btn-primary btn-sm" disabled={occupe} onClick={accepter}>
                            {occupe ? 'Envoi…' : 'Accepter'}
                        </button>
                        <button type="button" className="btn btn-outline btn-sm" disabled={occupe} onClick={() => setRefus(true)}>
                            Refuser
                        </button>
                    </>
                ) : (
                    <>
                        <button type="button" className="btn btn-danger btn-sm" disabled={occupe} onClick={refuser}>
                            {occupe ? 'Envoi…' : 'Confirmer le refus'}
                        </button>
                        <button type="button" className="btn btn-outline btn-sm" disabled={occupe} onClick={() => setRefus(false)}>
                            Annuler
                        </button>
                    </>
                )}
            </div>
        </article>
    )
}
