import { Navigate } from 'react-router-dom'
import { useAuth } from './useAuth.js'
import { ESPACE } from './roles.js'

export default function RedirectionEspace() {
    const { utilisateur } = useAuth()
    return <Navigate to={ESPACE[utilisateur.role] ?? '/'} replace />
}