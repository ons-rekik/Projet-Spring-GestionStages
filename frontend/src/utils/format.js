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

export function formaterTaille(octets) {
    if (octets == null) return ''
    if (octets < 1024) return `${octets} o`
    if (octets < 1024 * 1024) return `${Math.round(octets / 1024)} Ko`
    return `${(octets / (1024 * 1024)).toFixed(1).replace('.', ',')} Mo`
}

const MOIS_COURTS = ['JANV.', 'FÉVR.', 'MARS', 'AVR.', 'MAI', 'JUIN', 'JUIL.', 'AOÛT', 'SEPT.', 'OCT.', 'NOV.', 'DÉC.']

/** Jour et mois abrégé d'une date ISO, pour les pastilles de calendrier. */
export function blocDate(iso) {
    const [annee, mois, jour] = (iso ?? '').split('T')[0].split('-')
    return { jour: jour ?? '—', mois: `${MOIS_COURTS[Number(mois) - 1] ?? ''} ${annee ?? ''}`.trim() }
}

/** Note sur 20 à la française : 16,5 ; 14 ; 11,25. */
export function formaterNote(note) {
    return Number(note).toLocaleString('fr-FR', { maximumFractionDigits: 2 })
}
