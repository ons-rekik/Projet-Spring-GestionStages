/** Filières de l'IIT Sfax (d'après iit.tn), proposées en liste de choix à la création d'un étudiant. */
export const FILIERES = [
    'Cycle préparatoire',
    'Génie Civil',
    'Génie Informatique',
    'Génie Mécanique',
    'Génie Industriel',
    'Génie des Procédés',
    'Architecture',
    'Licence Systèmes Électriques Intelligents & Énergies Renouvelables',
    'Licence Mécatronique & Systèmes Intelligents',
    'Licence Réseaux et Cybersécurité',
    'Licence Systèmes Embarqués & IoT',
    'Licence Big Data et Analyse de Données',
    'Licence Génie Logiciel et Systèmes Intelligents',
    'Mastère',
]

export const NIVEAUX = ['1re année', '2e année', '3e année']
export const NIVEAUX_MASTERE = ['Mastère 1', 'Mastère 2']

export const NIVEAUX_PREPA = ['1re année', '2e année']
export const NIVEAUX_ARCHITECTURE = ['1re année', '2e année', '3e année', '4e année', '5e année', '6e année']

/** Mastère : 1 et 2 ; cycle préparatoire : 1re et 2e année ; architecture (six ans) : 1re à 6e année ; autres : 1re à 3e année. */
export function niveauxPour(filiere) {
    if (filiere === 'Mastère') return NIVEAUX_MASTERE
    if (filiere === 'Cycle préparatoire') return NIVEAUX_PREPA
    if (filiere === 'Architecture') return NIVEAUX_ARCHITECTURE
    return NIVEAUX
}
