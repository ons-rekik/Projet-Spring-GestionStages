import { Navigate, Outlet, useLocation } from 'react-router-dom'
import { useAuth } from './useAuth.js'

export default function RouteProtegee({ roles }) {
    const { utilisateur } = useAuth()
    const lieu = useLocation()

    if (!utilisateur) {
        return <Navigate to="/connexion" replace state={{ depuis: lieu.pathname }} />
    }
    if (roles && !roles.includes(utilisateur.role)) {
        return <Navigate to="/espace" replace />
    }
    return <Outlet />
}