const MOIS = ['Janv.', 'Févr.', 'Mars', 'Avr.', 'Mai', 'Juin', 'Juil.', 'Août', 'Sept.', 'Oct.', 'Nov.', 'Déc.']

function libelleMois(cle) {
    const [annee, mois] = cle.split('-')
    return `${MOIS[Number(mois) - 1] ?? cle} ${annee.slice(2)}`
}

function Tuile({ couleur, libelle, valeur, legende, alerte }) {
    return (
        <div className="tuile-stat" style={{ '--c': couleur }}>
            <small>{libelle}</small>
            <div className={`nb${alerte ? ' alerte' : ''}`}>{valeur}</div>
            <i>{legende}</i>
        </div>
    )
}

function Barres({ titre, sousTitre, lignes, couleur }) {
    const max = Math.max(1, ...lignes.map((l) => l.valeur))
    return (
        <section className="panneau">
            <h2>{titre}</h2>
            <p className="sous">{sousTitre}</p>
            {lignes.length === 0 ? (
                <p className="vide">Aucune donnée pour le moment.</p>
            ) : (
                <div className="barres">
                    {lignes.map((l) => (
                        <div className="barre-ligne" key={l.libelle}>
                            <span title={l.libelle}>{l.libelle}</span>
                            <div className="piste-barre"><i style={{ width: `${(l.valeur / max) * 100}%`, background: couleur }} /></div>
                            <b>{l.valeur}</b>
                        </div>
                    ))}
                </div>
            )}
        </section>
    )
}

export default function AnalyseDetaillee({ detail }) {
    const maxMois = Math.max(1, ...detail.parMois.map((m) => m.valeur))
    const maxCharge = Math.max(1, ...detail.chargeEncadrants.map((c) => c.actifs))

    return (
        <>
            <div>
                <h2 className="titre-section">Analyse détaillée</h2>
                <p className="sous">Répartition des stages, charge des encadrants et soutenances</p>
            </div>

            <section className="tuiles-stats">
                <Tuile couleur="#1f4fff" libelle="Soutenances à venir" valeur={detail.soutenancesAVenir} legende="Planifiées" />
                <Tuile couleur="#12b76a" libelle="Soutenances passées" valeur={detail.soutenancesPassees} legende="Déjà tenues" />
                <Tuile couleur="#b7791f" libelle="Prêts sans soutenance" valeur={detail.stagesPretsSansSoutenance}
                       legende="À planifier" alerte={detail.stagesPretsSansSoutenance > 0} />
                <Tuile couleur="#0891b2" libelle="Durée moyenne" valeur={`${detail.dureeMoyenneJours} j`} legende="Début → fin du stage" />
            </section>

            <section className="rangee egale">
                <Barres titre="Stages par entreprise" sousTitre="Top 5 des entreprises d’accueil"
                        lignes={detail.parEntreprise} couleur="#1f4fff" />
                <Barres titre="Stages par filière" sousTitre="D’après la filière de l’étudiant"
                        lignes={detail.parFiliere} couleur="#06b6d4" />
            </section>

            <section className="panneau">
                <h2>Stages par mois de début</h2>
                <p className="sous">Pour repérer les périodes chargées</p>
                {detail.parMois.length === 0 ? (
                    <p className="vide">Aucune date de début renseignée.</p>
                ) : (
                    <div className="histogramme" role="img" aria-label="Nombre de stages par mois de début">
                        {detail.parMois.map((m) => (
                            <div className="colonne-histo" key={m.libelle}>
                                <b>{m.valeur}</b>
                                <i style={{ height: `${Math.max(4, (m.valeur / maxMois) * 120)}px` }} />
                                <span>{libelleMois(m.libelle)}</span>
                            </div>
                        ))}
                    </div>
                )}
            </section>

            <section className="panneau">
                <h2>Charge des encadrants</h2>
                <p className="sous">Stages en cours ou terminés (en attente de soutenance) par enseignant</p>
                {detail.chargeEncadrants.length === 0 ? (
                    <p className="vide">Aucun enseignant enregistré.</p>
                ) : (
                    <div className="tableau-defile">
                        <table className="tableau compact">
                            <tbody>
                            {detail.chargeEncadrants.map((c) => (
                                <tr key={c.nom}>
                                    <td><b>{c.nom}</b></td>
                                    <td className="cellule-barre">
                                        <div className="piste-barre"><i style={{ width: `${(c.actifs / maxCharge) * 100}%`, background: '#1f4fff' }} /></div>
                                    </td>
                                    <td><b>{c.actifs}</b> en cours</td>
                                    <td>{c.total} au total</td>
                                </tr>
                            ))}
                            </tbody>
                        </table>
                    </div>
                )}
            </section>
        </>
    )
}
