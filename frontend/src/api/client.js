const CLE_SESSION = 'iit_session'

export class ErreurApi extends Error {
    constructor(message, statut, details = {}) {
        super(message)
        this.statut = statut
        this.details = details
    }
}

export function lireSession() {
    try {
        const brut = localStorage.getItem(CLE_SESSION)
        if (!brut) return null
        const session = JSON.parse(brut)
        if (new Date(session.expireLe) <= new Date()) {
            localStorage.removeItem(CLE_SESSION)
            return null
        }
        return session
    } catch {
        return null
    }
}

export function enregistrerSession(session) {
    localStorage.setItem(CLE_SESSION, JSON.stringify(session))
}

export function effacerSession() {
    localStorage.removeItem(CLE_SESSION)
}

let surNonAutorise = () => {}
export function definirSurNonAutorise(fonction) {
    surNonAutorise = fonction
}

function messageParDefaut(statut) {
    switch (statut) {
        case 401: return 'Session expirée ou identifiants invalides'
        case 403: return 'Accès refusé : droits insuffisants'
        case 404: return 'Ressource introuvable'
        case 409: return 'Opération impossible dans l’état actuel'
        case 429: return 'Trop de tentatives, réessayez dans quelques minutes'
        default: return `Erreur ${statut}`
    }
}

function lireJson(texte) {
    if (!texte) return null
    try {
        return JSON.parse(texte)
    } catch {
        return null
    }
}

async function appeler(methode, url, corps) {
    const entetes = {}
    const session = lireSession()
    if (session) entetes.Authorization = `Bearer ${session.token}`
    if (corps !== undefined) entetes['Content-Type'] = 'application/json'

    let reponse
    try {
        reponse = await fetch(`/api${url}`, {
            method: methode,
            headers: entetes,
            body: corps !== undefined ? JSON.stringify(corps) : undefined,
        })
    } catch {
        throw new ErreurApi('Serveur injoignable', 0)
    }

    if (reponse.status === 204) return null

    const donnees = lireJson(await reponse.text())

    if (!reponse.ok) {
        if (reponse.status === 401 && url !== '/auth/connexion') surNonAutorise()
        throw new ErreurApi(
            donnees?.message || messageParDefaut(reponse.status),
            reponse.status,
            donnees?.details || {},
        )
    }
    return donnees
}

export const api = {
    get: (url) => appeler('GET', url),
    post: (url, corps) => appeler('POST', url, corps),
    put: (url, corps) => appeler('PUT', url, corps),
    supprimer: (url) => appeler('DELETE', url),
}