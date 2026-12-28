/** Charge d'encadrement d'un enseignant : stages en cours / capacité maximale (10 par défaut). */
export const CAPACITE_PAR_DEFAUT = 10

export function classeCharge(charge, capacite) {
    if (charge >= capacite) return 'badge-rouge'
    if (charge >= capacite - 2) return 'badge-ambre'
    return 'badge-bleu'
}

export function libelleCharge(charge, capacite) {
    return charge >= capacite ? `${charge}/${capacite} · Complet` : `${charge}/${capacite}`
}
