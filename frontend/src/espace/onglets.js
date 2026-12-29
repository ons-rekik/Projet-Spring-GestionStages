export const ONGLETS = {
    ADMIN: [
        { to: '/espace/admin', label: 'Tableau de bord', end: true },
        { to: '/espace/admin/stages', label: 'Stages' },
        { to: '/espace/admin/soutenances', label: 'Soutenances' },
        { to: '/espace/admin/etudiants', label: 'Étudiants' },
        { to: '/espace/admin/enseignants', label: 'Enseignants' },
        { to: '/espace/admin/entreprises', label: 'Entreprises' },
        { to: '/espace/admin/calendrier', label: 'Calendrier' },
        { to: '/espace/admin/journal', label: 'Journal' },
    ],
    ENSEIGNANT: [
        { to: '/espace/enseignant', label: 'Mes stagiaires', end: true },
        { to: '/espace/enseignant/demandes', label: 'Mes demandes' },
        { to: '/espace/enseignant/calendrier', label: 'Calendrier' },
        { to: '/espace/enseignant/messagerie', label: 'Messagerie' },
    ],
    ETUDIANT: [
        { to: '/espace/etudiant', label: 'Mon stage', end: true },
        { to: '/espace/etudiant/livrables', label: 'Livrables' },
        { to: '/espace/etudiant/suivi', label: 'Suivi' },
        { to: '/espace/etudiant/calendrier', label: 'Calendrier' },
        { to: '/espace/etudiant/messagerie', label: 'Messagerie' },
    ],
}