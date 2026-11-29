import { useCallback, useEffect, useMemo, useState } from 'react'
import { api, definirSurNonAutorise, effacerSession, enregistrerSession, lireSession } from '../api/client.js'
import { AuthContext } from './contexte.js'

export default function AuthProvider({ children }) {
    const [session, setSession] = useState(() => lireSession())

    const deconnecter = useCallback(() => {
        effacerSession()
        setSession(null)
    }, [])

    useEffect(() => {
        definirSurNonAutorise(deconnecter)
    }, [deconnecter])

    useEffect(() => {
        if (!session) return undefined
        const reste = new Date(session.expireLe).getTime() - Date.now()
        const minuteur = setTimeout(deconnecter, Math.max(reste, 0))
        return () => clearTimeout(minuteur)
    }, [session, deconnecter])

    const connecter = useCallback(async (email, motDePasse) => {
        const reponse = await api.post('/auth/connexion', { email, motDePasse })
        const nouvelle = { token: reponse.token, expireLe: reponse.expireLe, utilisateur: reponse.utilisateur }
        enregistrerSession(nouvelle)
        setSession(nouvelle)
        return nouvelle.utilisateur
    }, [])

    const valeur = useMemo(
        () => ({ utilisateur: session?.utilisateur ?? null, connecter, deconnecter }),
        [session, connecter, deconnecter],
    )

    return <AuthContext.Provider value={valeur}>{children}</AuthContext.Provider>
}