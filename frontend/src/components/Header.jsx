import { Link, NavLink } from 'react-router-dom'
import logo from '../assets/logo-iit.png'
import { useAuth } from '../auth/useAuth.js'

export default function Header() {
    const { utilisateur, deconnecter } = useAuth()

    return (
        <header className="header">
            <div className="header-in">
                <Link to="/" className="logo" aria-label="IIT, accueil">
                    <img src={logo} alt="Institut International de Technologie" />
                </Link>
                <nav className="nav" aria-label="Navigation principale">
                    <NavLink to="/" end>Accueil</NavLink>
                    <Link to="/#fonctionnalites">Fonctionnalités</Link>
                    <Link to="/#faq">FAQ</Link>
                    <NavLink to="/contact">Contact</NavLink>
                </nav>
                {utilisateur ? (
                    <div className="header-user">
                        <Link to="/espace" className="btn btn-outline btn-sm">Mon espace</Link>
                        <button className="btn btn-primary btn-sm" onClick={deconnecter}>Déconnexion</button>
                    </div>
                ) : (
                    <Link to="/connexion" className="btn btn-primary">Connexion</Link>
                )}
            </div>
        </header>
    )
}