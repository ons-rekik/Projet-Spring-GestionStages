import { useEffect, useState } from 'react'
import { Link } from 'react-router-dom'
import { api } from '../api/client.js'
import { useAuth } from '../auth/useAuth.js'

export default function EspaceProvisoire({ titre }) {
    const { utilisateur, deconnecter } = useAuth()
    const [verif, setVerif] = useState('Vérification du jeton…')

    useEffect(() => {
        api.get('/auth/moi')
            .then((moi) => setVerif(`Jeton valide : ${moi.prenom} ${moi.nom} (${moi.role})`))
            .catch((e) => setVerif(`Erreur : ${e.message}`))
    }, [])

    return (
        <div className="container espace-provisoire">
            <p className="eyebrow">{titre.toUpperCase()}</p>
            <h1 className="titre-section">Bonjour, <span className="accent">{utilisateur.prenom}</span></h1>
            <p>Rôle : <b>{utilisateur.role}</b></p>
            <p>{verif}</p>
            <div style={{ display: 'flex', gap: 12 }}>
                <Link to="/" className="btn btn-outline">Accueil</Link>
                <button className="btn btn-primary" onClick={deconnecter}>Déconnexion</button>
            </div>
        </div>
    )
}