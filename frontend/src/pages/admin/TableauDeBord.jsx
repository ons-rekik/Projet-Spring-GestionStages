import { api } from '../../api/client.js'
import { useAuth } from '../../auth/useAuth.js'
import BoutonExport from '../../components/BoutonExport.jsx'
import EtatRequete from '../../components/EtatRequete.jsx'
import Icone from '../../components/Icone.jsx'
import { useRequete } from '../../hooks/useRequete.js'
import { initiales } from '../../utils/format.js'
import { STATUTS } from '../../utils/statuts.js'
import { Link } from 'react-router-dom'
import AnalyseDetaillee from './AnalyseDetaillee.jsx'

const charger = () => Promise.all([api.get('/statistiques'), api.get('/stages'), api.get('/statistiques/detail')])

function degrade(parStatut, total) {
    if (total === 0) return '#eef1f6'
    let cumul = 0
    const parts = Object.entries(STATUTS)
        .filter(([cle]) => (parStatut[cle] ?? 0) > 0)
        .map(([cle, s]) => {
            const debut = cumul
            cumul += (parStatut[cle] / total) * 100
            return `${s.couleur} ${debut}% ${cumul}%`
        })
    return `conic-gradient(${parts.join(', ')})`
}

export default function TableauDeBord() {
    const { utilisateur } = useAuth()
    const { donnees, chargement, erreur, recharger } = useRequete(charger)

    return (
        <>
            <section className="bandeau-espace">
                <div>
                    <h1>Bonjour {utilisateur.prenom}, voici l’état des stages</h1>
                    <p>Année universitaire 2026/2027 · Vue d’ensemble de l’administration</p>
                </div>
                <div className="actions-bandeau">
                    <BoutonExport url="/export/stages.csv" nom="stages.csv" libelle="Exporter les stages (CSV)" />
                    <Link to="/espace/admin/stages?nouveau=1" className="btn btn-blanc">+ Nouveau stage</Link>
                </div>
            </section>

            <EtatRequete chargement={chargement} erreur={erreur} onRecharger={recharger}>
                {donnees && <Contenu stats={donnees[0]} stages={donnees[1]} detail={donnees[2]} />}
            </EtatRequete>
        </>
    )
}

function Tuile({ icone, couleur, fond, libelle, valeur, legende, alerte }) {
    return (
        <div className="tuile-stat" style={{ '--c': couleur }}>
            <span className="icone-rond" style={{ background: fond, color: couleur }}>
                <Icone nom={icone} />
            </span>
            <small>{libelle}</small>
            <div className={`nb${alerte ? ' alerte' : ''}`}>{valeur}</div>
            <i>{legende}</i>
        </div>
    )
}

function Contenu({ stats, stages, detail }) {
    const parStatut = stats.stagesParStatut
    const total = Object.values(parStatut).reduce((somme, n) => somme + n, 0)
    const recents = [...stages].sort((a, b) => b.id - a.id).slice(0, 5)
    const sansEncadrant = stages.filter((s) => !s.encadrantId).slice(0, 3)

    return (
        <>
            <section className="tuiles-stats">
                <Tuile icone="mallette" couleur="#1f4fff" fond="#e8eeff" libelle="Stages au total"
                       valeur={stats.totalStages} legende="Tous statuts confondus" />
                <Tuile icone="tendance" couleur="#0891b2" fond="#ddf6fb" libelle="En cours"
                       valeur={parStatut.EN_COURS ?? 0} legende="Suivi actif" />
                <Tuile icone="horloge" couleur="#b7791f" fond="#fff1d6" libelle="En attente"
                       valeur={parStatut.EN_ATTENTE ?? 0} legende="Pas encore démarrés" />
                <Tuile icone="utilisateurAbsent" couleur="#d92d20" fond="#fdecec" libelle="Sans encadrant"
                       valeur={stats.stagesSansEncadrant} legende="À affecter" alerte={stats.stagesSansEncadrant > 0} />
            </section>

            <section className="rangee">
                <div className="panneau">
                    <h2>Répartition des stages</h2>
                    <p className="sous">Par statut d’avancement</p>
                    <div className="repartition">
                        <div className="donut" style={{ background: degrade(parStatut, total) }}
                             role="img" aria-label="Répartition des stages par statut">
                            <span>{total}<small>stages</small></span>
                        </div>
                        <div className="legende">
                            {Object.entries(STATUTS).map(([cle, s]) => (
                                <span key={cle}><i style={{ background: s.couleur }} />{s.libelle} ({parStatut[cle] ?? 0})</span>
                            ))}
                        </div>
                    </div>
                    <div className="totaux">
                        <div><small>Étudiants</small><b>{stats.totalEtudiants}</b></div>
                        <div><small>Enseignants</small><b>{stats.totalEnseignants}</b></div>
                        <div><small>Entreprises</small><b>{stats.totalEntreprises}</b></div>
                    </div>
                </div>

                <div className="a-affecter">
                    <h2>À affecter</h2>
                    <p className="sous">Stages sans encadrant</p>
                    {sansEncadrant.length === 0 ? (
                        <p className="vide">Tous les stages ont un encadrant.</p>
                    ) : (
                        sansEncadrant.map((s) => (
                            <div className="ligne-liste" key={s.id}>
                                <div><b>{s.etudiantNomComplet}</b><small>{s.sujet}</small></div>
                                <Link to="/espace/admin/stages?filtre=sans" className="btn btn-primary btn-sm">Affecter</Link>
                            </div>
                        ))
                    )}
                </div>
            </section>

            <section className="panneau">
                <h2>Stages récents</h2>
                <p className="sous">Les 5 derniers stages enregistrés</p>
                {recents.length === 0 ? (
                    <p className="vide">Aucun stage pour le moment.</p>
                ) : (
                    <div className="tableau-defile">
                        <table className="tableau">
                            <thead>
                            <tr><th>Étudiant et sujet</th><th>Entreprise</th><th>Encadrant</th><th>Statut</th></tr>
                            </thead>
                            <tbody>
                            {recents.map((s) => (
                                <tr key={s.id}>
                                    <td>
                                        <div className="personne">
                                            <span className="avatar-rond">{initiales(s.etudiantNomComplet)}</span>
                                            <div><b>{s.etudiantNomComplet}</b><small>{s.sujet}</small></div>
                                        </div>
                                    </td>
                                    <td>{s.entrepriseNom}</td>
                                    <td>{s.encadrantNomComplet || <span className="muet">Non affecté</span>}</td>
                                    <td><span className={`badge ${STATUTS[s.statut]?.classe ?? ''}`}>{STATUTS[s.statut]?.libelle ?? s.statut}</span></td>
                                </tr>
                            ))}
                            </tbody>
                        </table>
                    </div>
                )}
            </section>
            <AnalyseDetaillee detail={detail} />

            <section className="actions-rapides">
                <Link to="/espace/admin/stages?filtre=sans" className="btn btn-outline">Affecter un encadrant</Link>
                <Link to="/espace/admin/etudiants?nouveau=1" className="btn btn-outline">Ajouter un étudiant</Link>
                <Link to="/espace/admin/entreprises?nouveau=1" className="btn btn-outline">Ajouter une entreprise</Link>
            </section>
        </>
    )
}