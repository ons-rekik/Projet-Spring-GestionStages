import { useCallback, useState } from 'react'
import { api } from '../../api/client.js'
import EtatRequete from '../../components/EtatRequete.jsx'
import Tiroir from '../../components/Tiroir.jsx'
import { useRequete } from '../../hooks/useRequete.js'
import { formaterDate, formaterTaille } from '../../utils/format.js'
import { iconeLivrable } from '../../utils/livrables.js'
import { STATUTS_ETAPE } from '../../utils/statuts.js'

const estLienWeb = (lien) => /^https?:\/\//i.test(lien ?? '')

/** Étape ouverte par l'encadrant : il consulte les livrables de cette étape avant de la valider ou de demander une correction. */
export default function PanneauEtape({ etape, onFermer, onValider, onCorriger }) {
    const charger = useCallback(() => api.get(`/etapes/${etape.id}/livrables`), [etape.id])
    const { donnees, chargement, erreur, recharger } = useRequete(charger)
    const [probleme, setProbleme] = useState('')

    const livrables = [...(donnees ?? [])].sort((a, b) => b.id - a.id)
    const decidable = etape.statut === 'TERMINEE' && !etape.validee
    const statut = etape.validee ? 'Validée' : (STATUTS_ETAPE[etape.statut]?.libelle ?? etape.statut)

    const telecharger = async (livrable) => {
        setProbleme('')
        try {
            await api.telecharger(`/livrables/${livrable.id}/fichier`, livrable.nomFichier)
        } catch (e) {
            setProbleme(e.message)
        }
    }

    return (
        <Tiroir titre={etape.titre} sousTitre={`${etape.description || 'Étape du stage'} · ${statut}`} onFermer={onFermer}>
            <div className="formulaire-tiroir">
                <h3 className="titre-livrables-etape">Livrables de cette étape ({livrables.length})</h3>
                {probleme && <div className="alerte-erreur" role="alert">{probleme}</div>}
                <EtatRequete chargement={chargement} erreur={erreur} onRecharger={recharger}>
                    {donnees && livrables.length === 0 && (
                        <p className="vide">L’étudiant n’a déposé aucun livrable pour cette étape.</p>
                    )}
                    {livrables.map((l) => {
                        const icone = iconeLivrable(l.nomFichier)
                        return (
                            <div className="element-suivi ligne ligne-livrable" key={l.id}>
                                <div className="livrable-gauche">
                                    <span className={`icone-fichier ${icone.classe}`}>{icone.texte}</span>
                                    <div style={{ minWidth: 0 }}>
                                        <b>{l.titre}</b>
                                        <small className="meta">
                                            {l.nomFichier ? `${l.nomFichier} · ${formaterTaille(l.tailleFichier)}` : (l.lien ?? 'Sans lien')}
                                        </small>
                                        <small className="meta">Déposé le {formaterDate(l.dateDepot)}</small>
                                    </div>
                                </div>
                                <div className="cote-droit">
                                    {l.nomFichier && <button type="button" className="btn-mini" onClick={() => telecharger(l)}>Télécharger</button>}
                                    {!l.nomFichier && estLienWeb(l.lien) && (
                                        <a className="btn-mini" href={l.lien} target="_blank" rel="noopener noreferrer">Ouvrir</a>
                                    )}
                                </div>
                            </div>
                        )
                    })}
                </EtatRequete>

                {decidable ? (
                    <div className="tiroir-pied">
                        <button type="button" className="btn btn-outline" onClick={() => onCorriger(etape)}>Demander une correction</button>
                        <button type="button" className="btn btn-primary" onClick={() => onValider(etape)}>Valider l’étape</button>
                    </div>
                ) : (
                    <div className="tiroir-pied">
                        <button type="button" className="btn btn-outline" onClick={onFermer}>Fermer</button>
                    </div>
                )}
            </div>
        </Tiroir>
    )
}
