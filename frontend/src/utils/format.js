export function initiales(nom = '') {
    const mots = nom.trim().split(/\s+/).filter(Boolean)
    return ((mots[0]?.[0] ?? '') + (mots[1]?.[0] ?? '')).toUpperCase()
}