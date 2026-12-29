export const TAILLE_MAX = 10 * 1024 * 1024
export const EXTENSIONS_OK = ['pdf', 'doc', 'docx', 'ppt', 'pptx', 'zip', 'png', 'jpg', 'jpeg']
export const ACCEPT_FICHIERS = EXTENSIONS_OK.map((e) => `.${e}`).join(',')

function extension(nom = '') {
    const point = nom.lastIndexOf('.')
    return point < 0 ? '' : nom.slice(point + 1).toLowerCase()
}

/** Même contrôle que le serveur, pour répondre tout de suite sans envoyer le fichier. */
export function verifierFichier(fichier) {
    if (!EXTENSIONS_OK.includes(extension(fichier.name))) {
        return 'Type de fichier non autorisé : PDF, Word, PowerPoint, ZIP ou image uniquement.'
    }
    if (fichier.size === 0) return 'Ce fichier est vide.'
    if (fichier.size > TAILLE_MAX) {
        return 'Fichier trop volumineux : 10 Mo maximum. Compressez-le ou déposez un lien à la place.'
    }
    return ''
}

const ICONES = {
    pdf: { texte: 'PDF', classe: 'pdf' },
    doc: { texte: 'DOC', classe: 'doc' },
    docx: { texte: 'DOC', classe: 'doc' },
    ppt: { texte: 'PPT', classe: 'ppt' },
    pptx: { texte: 'PPT', classe: 'ppt' },
    zip: { texte: 'ZIP', classe: 'zip' },
    png: { texte: 'IMG', classe: 'img' },
    jpg: { texte: 'IMG', classe: 'img' },
    jpeg: { texte: 'IMG', classe: 'img' },
}

/** Étiquette colorée affichée devant un livrable : son type de fichier, ou URL pour un lien. */
export function iconeLivrable(nomFichier) {
    if (!nomFichier) return { texte: 'URL', classe: 'url' }
    return ICONES[extension(nomFichier)] ?? { texte: 'FICHIER', classe: 'url' }
}

/** « Rapport v1.pdf » devient « Rapport v1 » : titre proposé quand l'étudiant n'en a pas saisi. */
export function titreDepuisNom(nom = '') {
    const point = nom.lastIndexOf('.')
    return (point > 0 ? nom.slice(0, point) : nom).trim()
}
