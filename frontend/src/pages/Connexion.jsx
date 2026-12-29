import { useState } from 'react'
import { Link, useLocation, useNavigate } from 'react-router-dom'
import logo from '../assets/logo-iit.png'
import { useAuth } from '../auth/useAuth.js'
import { ESPACE } from '../auth/roles.js'

export default function Connexion() {
    const { connecter } = useAuth()
    const navigate = useNavigate()
    const lieu = useLocation()
    const [email, setEmail] = useState('')
    const [motDePasse, setMotDePasse] = useState('')
    const [erreur, setErreur] = useState('')
    const [enCours, setEnCours] = useState(false)

    const soumettre = async (e) => {
        e.preventDefault()
        setErreur('')
        setEnCours(true)
        try {
            const utilisateur = await connecter(email, motDePasse)
            navigate(lieu.state?.depuis ?? ESPACE[utilisateur.role] ?? '/', { replace: true })
        } catch (err) {
            setErreur(err.message)
        } finally {
            setEnCours(false)
        }
    }

    return (
        <div className="connexion-page">
            <div className="orbe orbe-1" />
            <div className="orbe orbe-2" />
            <header className="connexion-entete">
                <Link to="/" aria-label="IIT, accueil">
                    <img src={logo} alt="Institut International de Technologie" />
                </Link>
                <Link to="/" className="lien-retour">← Retour à l’accueil</Link>
            </header>

            <div className="connexion-centre">
                <form className="carte-connexion" onSubmit={soumettre}>
                    <div>
                        <h1>Bon retour <span className="accent">parmi nous</span></h1>
                        <p className="intro">Connecte-toi pour accéder à ton espace de suivi des stages.</p>
                    </div>

                    <div className="champ">
                        <label htmlFor="email">Adresse email</label>
                        <input id="email" type="email" value={email} onChange={(e) => setEmail(e.target.value)}
                               placeholder="prenom.nom@iit.tn" autoComplete="username" required />
                    </div>

                    <div className="champ">
                        <label htmlFor="motdepasse">Mot de passe</label>
                        <input id="motdepasse" type="password" value={motDePasse} onChange={(e) => setMotDePasse(e.target.value)}
                               placeholder="••••••••" autoComplete="current-password" required />
                    </div>

                    {erreur && <div className="alerte-erreur" role="alert">{erreur}</div>}

                    <button type="submit" className="btn btn-primary" disabled={enCours}>
                        {enCours ? 'Connexion…' : 'Se connecter'}
                    </button>
                    <p className="intro" style={{ fontSize: 13 }}>
                        Ton espace s’adapte à ton profil : étudiant, enseignant ou administrateur.
                    </p>
                </form>
            </div>
        </div>
    )
}