import { useCallback, useState } from 'react'
import { api } from '../api/client.js'
import EtatRequete from '../components/EtatRequete.jsx'
import { useRequete } from '../hooks/useRequete.js'

const JOURS = ['Lun', 'Mar', 'Mer', 'Jeu', 'Ven', 'Sam', 'Dim']
const MOIS_COURTS = ['JANV.', 'FÉVR.', 'MARS', 'AVR.', 'MAI', 'JUIN', 'JUIL.', 'AOÛT', 'SEPT.', 'OCT.', 'NOV.', 'DÉC.']
const MAX_PUCES = 2

const deux = (n) => String(n).padStart(2, '0')
const cleJour = (d) => `${d.getFullYear()}-${deux(d.getMonth() + 1)}-${deux(d.getDate())}`
const heureLocale = (d, h, m, s) => `${cleJour(d)}T${deux(h)}:${deux(m)}:${deux(s)}`

function premierDuMois(date) {
    return new Date(date.getFullYear(), date.getMonth(), 1)
}

function libelleMois(date) {
    const texte = new Intl.DateTimeFormat('fr-FR', { month: 'long', year: 'numeric' }).format(date)
    return texte.charAt(0).toUpperCase() + texte.slice(1)
}

/** Les 7 colonnes commencent le lundi : on calcule les cases vides avant le 1er du mois. */
function casesDuMois(mois, evenementsParJour, aujourdhui) {
    const nbJours = new Date(mois.getFullYear(), mois.getMonth() + 1, 0).getDate()
    const decalage = (mois.getDay() + 6) % 7
    const cases = Array.from({ length: decalage }, (_, i) => ({ cle: `vide-${i}`, vide: true }))
    for (let jour = 1; jour <= nbJours; jour++) {
        const date = new Date(mois.getFullYear(), mois.getMonth(), jour)
        const cle = cleJour(date)
        cases.push({ cle, jour, evenements: evenementsParJour[cle] ?? [], aujourdhui: cle === aujourdhui })
    }
    return cases
}

function grouperParJour(evenements) {
    const groupes = {}
    for (const e of evenements) {
        const cle = e.dateHeure.slice(0, 10)
        ;(groupes[cle] ??= []).push(e)
    }
    return groupes
}

function heure(e) {
    return e.dateHeure.slice(11, 16)
}

function libellePuce(e) {
    return e.type === 'SOUTENANCE' ? `${heure(e)} ${e.lieu || 'Soutenance'}` : `${heure(e)} Réunion`
}

export default function Calendrier() {
    const [mois, setMois] = useState(() => premierDuMois(new Date()))
    const [erreurExport, setErreurExport] = useState('')

    const charger = useCallback(async () => {
        const maintenant = new Date()
        const dernier = new Date(mois.getFullYear(), mois.getMonth() + 1, 0)
        const dans4Mois = new Date(maintenant.getFullYear(), maintenant.getMonth() + 4, maintenant.getDate())
        const [duMois, aVenir] = await Promise.all([
            api.get(`/calendrier?debut=${heureLocale(mois, 0, 0, 0)}&fin=${heureLocale(dernier, 23, 59, 59)}`),
            api.get(`/calendrier?debut=${heureLocale(maintenant, maintenant.getHours(), maintenant.getMinutes(), 0)}&fin=${heureLocale(dans4Mois, 23, 59, 59)}`),
        ])
        return { duMois, aVenir: aVenir.slice(0, 5), aujourdhui: cleJour(maintenant), maintenant }
    }, [mois])
    const { donnees, chargement, erreur, recharger } = useRequete(charger)

    const changerMois = (decalage) => setMois((m) => new Date(m.getFullYear(), m.getMonth() + decalage, 1))
    const revenirAujourdhui = () => setMois(premierDuMois(new Date()))

    const exporter = async () => {
        setErreurExport('')
        const debut = new Date()
        debut.setDate(debut.getDate() - 30)
        const fin = new Date()
        fin.setFullYear(fin.getFullYear() + 1)
        try {
            await api.telecharger(
                `/calendrier/export.ics?debut=${heureLocale(debut, 0, 0, 0)}&fin=${heureLocale(fin, 23, 59, 59)}`,
                'calendrier-stages.ics',
            )
        } catch (err) {
            setErreurExport(err.message)
        }
    }

    return (
        <>
            <section className="bandeau-espace">
                <div>
                    <h1>Calendrier</h1>
                    <p>Vos réunions de suivi et les soutenances de stage</p>
                </div>
                <button type="button" className="btn btn-blanc" onClick={exporter}>
                    Ajouter à mon agenda (.ics)
                </button>
            </section>
            {erreurExport && <div className="alerte-erreur" role="alert">{erreurExport}</div>}

            <EtatRequete chargement={chargement} erreur={erreur} onRecharger={recharger}>
                {donnees && (
                    <div className="grille-calendrier">
                        <section className="panneau">
                            <div className="cal-entete">
                                <div className="cal-navigation">
                                    <button type="button" className="cal-fleche" aria-label="Mois précédent" onClick={() => changerMois(-1)}>‹</button>
                                    <h2 aria-live="polite">{libelleMois(mois)}</h2>
                                    <button type="button" className="cal-fleche" aria-label="Mois suivant" onClick={() => changerMois(1)}>›</button>
                                    <button type="button" className="btn btn-outline btn-sm" onClick={revenirAujourdhui}>Aujourd’hui</button>
                                </div>
                                <div className="cal-legende">
                                    <span><i className="point reunion" />Réunion de suivi</span>
                                    <span><i className="point soutenance" />Soutenance</span>
                                </div>
                            </div>
                            <Grille mois={mois} evenements={donnees.duMois} aujourdhui={donnees.aujourdhui} />
                        </section>
                        <AVenir evenements={donnees.aVenir} />
                    </div>
                )}
            </EtatRequete>
        </>
    )
}

function Grille({ mois, evenements, aujourdhui }) {
    const cases = casesDuMois(mois, grouperParJour(evenements), aujourdhui)
    return (
        <div className="cal-grille" role="grid" aria-label={`Calendrier de ${libelleMois(mois)}`}>
            {JOURS.map((j) => <div key={j} className="cal-nom-jour" role="columnheader">{j}</div>)}
            {cases.map((c) => (
                c.vide ? <div key={c.cle} className="cal-case vide" role="gridcell" aria-hidden="true" /> : (
                    <div key={c.cle} className="cal-case" role="gridcell">
                        <span className={`cal-jour${c.aujourdhui ? ' aujourdhui' : ''}`}>{c.jour}</span>
                        {c.evenements.slice(0, MAX_PUCES).map((e, i) => (
                            <span key={i} className={`cal-puce ${e.type === 'SOUTENANCE' ? 'soutenance' : 'reunion'}`} title={`${e.titre} · ${e.lieu || 'lieu non précisé'}`}>
                                {libellePuce(e)}
                            </span>
                        ))}
                        {c.evenements.length > MAX_PUCES && (
                            <span className="cal-plus">+{c.evenements.length - MAX_PUCES} autre(s)</span>
                        )}
                    </div>
                )
            ))}
        </div>
    )
}

function AVenir({ evenements }) {
    return (
        <section className="panneau">
            <h2>À venir</h2>
            <p className="sous">Vos prochains rendez-vous</p>
            {evenements.length === 0 ? (
                <p className="meta">Aucun rendez-vous prévu pour le moment.</p>
            ) : (
                <ul className="cal-liste">
                    {evenements.map((e, i) => {
                        const d = new Date(e.dateHeure)
                        return (
                            <li key={i}>
                                <div className={`cal-bloc ${e.type === 'SOUTENANCE' ? 'soutenance' : 'reunion'}`}>
                                    <b>{deux(d.getDate())}</b>
                                    <span>{MOIS_COURTS[d.getMonth()]}</span>
                                </div>
                                <div>
                                    <strong>{e.titre}</strong>
                                    <small className="meta">{heure(e)}{e.lieu ? ` · ${e.lieu}` : ''}</small>
                                </div>
                            </li>
                        )
                    })}
                </ul>
            )}
        </section>
    )
}
