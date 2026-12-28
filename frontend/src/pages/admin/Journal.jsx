import { useCallback, useState } from 'react'
import { api } from '../../api/client.js'
import EtatRequete from '../../components/EtatRequete.jsx'
import Pagination from '../../components/Pagination.jsx'
import { useRequete } from '../../hooks/useRequete.js'
import { formaterDateHeure } from '../../utils/format.js'

const FILTRES_VIDES = { action: '', stageId: '', du: '', au: '' }

export default function Journal() {
    const [criteres, setCriteres] = useState({ ...FILTRES_VIDES, page: 1, taille: 10 })
    const charger = useCallback(() => {
        const requete = new URLSearchParams()
        Object.entries(criteres).forEach(([cle, valeur]) => {
            if (valeur !== '' && valeur != null) requete.set(cle, valeur)
        })
        return api.get(`/journal?${requete}`)
    }, [criteres])
    const { donnees, chargement, erreur, recharger } = useRequete(charger)
    const chargerOptions = useCallback(() => Promise.all([api.get('/journal/actions'), api.get('/stages')]), [])
    const options = useRequete(chargerOptions)
    const [actions, stages] = options.donnees ?? [[], []]

    const changer = (modif) => setCriteres((c) => ({ ...c, ...modif, page: 1 }))
    const actifs = Object.keys(FILTRES_VIDES).some((cle) => criteres[cle])
    const effacer = () => changer(FILTRES_VIDES)
    const stagesTries = [...stages].sort((a, b) => a.sujet.localeCompare(b.sujet, 'fr'))

    return (
        <>
            <section className="bandeau-espace">
                <div>
                    <h1>Journal d’activité</h1>
                    <p>Qui a fait quoi, sur quel stage et quand</p>
                </div>
            </section>

            <EtatRequete chargement={chargement} erreur={erreur} onRecharger={recharger}>
                {donnees && (
                    <section className="panneau">
                        <h2>Dernières actions</h2>
                        <p className="sous">Réservé à l’administration. Aucun mot de passe ni donnée sensible n’est enregistré.</p>
                        <div className="barre-filtres">
                            <div className="champ">
                                <label htmlFor="filtre-action">Action</label>
                                <select id="filtre-action" value={criteres.action} onChange={(e) => changer({ action: e.target.value })}>
                                    <option value="">Toutes</option>
                                    {actions.map((a) => <option key={a.code} value={a.code}>{a.libelle}</option>)}
                                </select>
                            </div>
                            <div className="champ">
                                <label htmlFor="filtre-stage">Stage</label>
                                <select id="filtre-stage" value={criteres.stageId} onChange={(e) => changer({ stageId: e.target.value })}>
                                    <option value="">Tous les stages</option>
                                    {stagesTries.map((s) => (
                                        <option key={s.id} value={s.id}>{s.sujet} · {s.etudiantNomComplet}</option>
                                    ))}
                                </select>
                            </div>
                            <div className="champ">
                                <label htmlFor="filtre-du">Du</label>
                                <input id="filtre-du" type="date" value={criteres.du} max={criteres.au || undefined}
                                       onChange={(e) => changer({ du: e.target.value })} />
                            </div>
                            <div className="champ">
                                <label htmlFor="filtre-au">Au</label>
                                <input id="filtre-au" type="date" value={criteres.au} min={criteres.du || undefined}
                                       onChange={(e) => changer({ au: e.target.value })} />
                            </div>
                            {actifs && <button type="button" className="lien-effacer" onClick={effacer}>Effacer les filtres</button>}
                        </div>

                        {donnees.totalElements === 0 && !actifs && <p className="vide">Aucune action enregistrée pour le moment.</p>}
                        {donnees.totalElements === 0 && actifs && (
                            <div className="aucun-resultat">
                                <h3>Aucune action ne correspond à votre recherche</h3>
                                <p>Retirez un filtre ou élargissez la période.</p>
                                <button type="button" className="btn btn-primary btn-sm" onClick={effacer}>Effacer les filtres</button>
                            </div>
                        )}
                        {donnees.totalElements > 0 && (
                            <div className="tableau-defile">
                                <table className="tableau large">
                                    <thead>
                                    <tr><th>Date</th><th>Acteur</th><th>Action</th><th>Détail</th><th>Stage</th></tr>
                                    </thead>
                                    <tbody>
                                    {donnees.contenu.map((h) => (
                                        <tr key={h.id}>
                                            <td className="cellule-date">{formaterDateHeure(h.date)}</td>
                                            <td>{h.acteurNom}</td>
                                            <td><span className="badge badge-bleu">{h.libelle}</span></td>
                                            <td>{h.description}</td>
                                            <td className="cellule-stage">
                                                {h.stageSujet
                                                    ? <><b>{h.stageSujet}</b><small>{h.etudiantNom}</small></>
                                                    : <span className="muet">Stage supprimé</span>}
                                            </td>
                                        </tr>
                                    ))}
                                    </tbody>
                                </table>
                            </div>
                        )}
                        <Pagination page={donnees.page} totalPages={donnees.totalPages} totalElements={donnees.totalElements}
                                    taille={donnees.taille} onPage={(p) => setCriteres((c) => ({ ...c, page: p }))}
                                    onTaille={(t) => changer({ taille: t })} />
                    </section>
                )}
            </EtatRequete>
        </>
    )
}
