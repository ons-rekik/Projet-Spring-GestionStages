import { Link, NavLink, Outlet, useNavigate } from 'react-router-dom'
import logo from '../assets/logo-iit.png'
import { useAuth } from '../auth/useAuth.js'
import Cloche from '../components/Cloche.jsx'
import { ONGLETS } from './onglets.js'

const LIBELLE_ROLE = {
    ADMIN: 'Administrateur',
    ENSEIGNANT: 'Enseignant',
    ETUDIANT: 'Étudiant',
}

export default function EspaceLayout() {
    const { utilisateur, deconnecter } = useAuth()
    const naviguer = useNavigate()

    if (!utilisateur) return null

    const onglets = ONGLETS[utilisateur.role] ?? []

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
                        <NavLink key={o.to} to={o.to} end={o.end}>{o.label}</NavLink>
                    ))}
                </nav>
                <div className="espace-utilisateur">
                    <Cloche />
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