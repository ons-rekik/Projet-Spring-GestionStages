import { Link, NavLink, Outlet, useLocation, useNavigate } from 'react-router-dom'
import logo from '../assets/logo-iit.png'
import { useAuth } from '../auth/useAuth.js'
import Cloche from '../components/Cloche.jsx'
import { useMessagesNonLus } from '../hooks/useMessagesNonLus.js'
import { useMessagesNonVus } from '../hooks/useMessagesNonVus.js'
import { initiales } from '../utils/format.js'
import { ONGLETS } from './onglets.js'

const ONGLET_SUIVI = '/espace/etudiant/suivi'

const LIBELLE_ROLE = {
    ADMIN: 'Administrateur',
    ENSEIGNANT: 'Enseignant',
    ETUDIANT: 'Étudiant',
}

export default function EspaceLayout() {
    const { utilisateur, deconnecter } = useAuth()
    const naviguer = useNavigate()
    const { pathname } = useLocation()
    const messagesNonVus = useMessagesNonVus(utilisateur, pathname === ONGLET_SUIVI)
    const messagerie = useMessagesNonLus(utilisateur)

    if (!utilisateur) return null

    const onglets = ONGLETS[utilisateur.role] ?? []
    const cheminProfil = `/espace/${utilisateur.role.toLowerCase()}/profil`
    const initialesUtilisateur = utilisateur.role === 'ADMIN' ? 'AD' : initiales(`${utilisateur.prenom} ${utilisateur.nom}`)

    const quitter = () => {
        naviguer('/', { replace: true })
        deconnecter()
    }

    return (
        <div className="espace">
            <header className="espace-entete">
                <Link to="/" className="logo" aria-label="IIT, accueil">
                    <img src={logo} alt="Institut International de Technologie" />
                </Link>
                <nav className="espace-onglets" aria-label="Navigation de l’espace">
                    {onglets.map((o) => (
                        <NavLink key={o.to} to={o.to} end={o.end}>
                            {o.label}
                            {o.to.endsWith('/messagerie') && messagerie.total > 0 && (
                                <span
                                    className="pastille-onglet"
                                    title={`${messagerie.total} message(s) non lu(s)`}
                                    aria-label={`${messagerie.total} message(s) non lu(s)`}
                                >
                                    {messagerie.total}
                                </span>
                            )}
                            {o.to === ONGLET_SUIVI && messagesNonVus > 0 && (
                                <span
                                    className="pastille-onglet"
                                    title={`${messagesNonVus} nouveau(x) message(s) de votre encadrant`}
                                    aria-label={`${messagesNonVus} nouveau(x) message(s)`}
                                >
                                    {messagesNonVus}
                                </span>
                            )}
                        </NavLink>
                    ))}
                </nav>
                <div className="espace-utilisateur">
                    <Cloche />
                    <NavLink to={cheminProfil} className="bouton-profil" aria-label="Mon profil" title="Mon profil">
                        {initialesUtilisateur}
                    </NavLink>
                    <span className="puce-role">{LIBELLE_ROLE[utilisateur.role]}</span>
                    <button className="btn btn-outline btn-sm" onClick={quitter}>Déconnexion</button>
                </div>
            </header>

            <main className="espace-contenu">
                <Outlet />
            </main>

            <footer className="espace-pied">
                <span><b>IIT</b> · Plateforme de suivi des stages</span>
                <span>© 2026 · Technopole El Ons, Sfax</span>
            </footer>
        </div>
    )
}
