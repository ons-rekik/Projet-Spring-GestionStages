export function initiales(nom = '') {
    const mots = nom.trim().split(/\s+/).filter(Boolean)
    return ((mots[0]?.[0] ?? '') + (mots[1]?.[0] ?? '')).toUpperCase()
}

export function formaterDate(iso) {
    if (!iso) return '—'
    const [annee, mois, jour] = iso.split('-')
    return `${jour}/${mois}/${annee}`
}

export function formaterDateHeure(iso) {
    if (!iso) return '—'
    const [date, heure = ''] = iso.split('T')
    return `${formaterDate(date)} à ${heure.slice(0, 5)}`
}