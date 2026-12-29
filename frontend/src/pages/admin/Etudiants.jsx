import { initiales } from '../../utils/format.js'
import { FILIERES, niveauxPour } from '../../utils/referentiel.js'
import PageGestion from './gestion/PageGestion.jsx'

const nomComplet = (x) => `${x.prenom} ${x.nom}`
const ou = (valeur) => valeur || '—'

const CONFIG = {
    url: '/etudiants',
    titre: 'Gestion des étudiants',
    titreListe: 'Liste des étudiants',
    sousTitre: 'Créez les comptes étudiants et mettez à jour leurs informations',
    nouveau: 'Nouvel étudiant',
    exportCsv: { url: '/export/etudiants.csv', nom: 'etudiants.csv' },
    importCsv: true,
    serveur: {
        url: '/etudiants',
        filtres: [
            { cle: 'filiere', libelle: 'Filière', toutes: 'Toutes', source: 'filieres' },
            { cle: 'niveau', libelle: 'Niveau', toutes: 'Tous', source: 'niveaux' },
        ],
    },
    modifier: 'Modifier l’étudiant',
    demonstratif: 'cet étudiant',
    singulier: 'étudiant',
    pluriel: 'étudiants',
    vide: 'Aucun étudiant enregistré pour le moment.',
    regleSuppression: 'Un étudiant qui a des stages ne peut pas être supprimé.',
    placeholderRecherche: 'Nom, e-mail, matricule…',
    messages: { cree: 'Étudiant créé.', modifie: 'Étudiant modifié.', supprime: 'Étudiant supprimé.' },
    nomAffiche: nomComplet,
    recherche: (x) => [x.nom, x.prenom, x.email, x.matricule, x.filiere],
    colonnes: [
        {
            titre: 'Étudiant',
            rendu: (x) => (
                <div className="personne">
                    <span className="avatar-rond">{initiales(nomComplet(x))}</span>
                    <div><b>{nomComplet(x)}</b><small>{x.email}</small></div>
                </div>
            ),
        },
        { titre: 'Matricule', rendu: (x) => ou(x.matricule) },
        { titre: 'Filière', rendu: (x) => ou(x.filiere) },
        { titre: 'Niveau', rendu: (x) => ou(x.niveau) },
    ],
    champs: [
        { nom: 'prenom', libelle: 'Prénom', obligatoire: true },
        { nom: 'nom', libelle: 'Nom', obligatoire: true },
        { nom: 'email', libelle: 'Adresse email', type: 'email', obligatoire: true, placeholder: 'prenom.nom@iit.tn' },
        { nom: 'motDePasse', libelle: 'Mot de passe', type: 'password' },
        { nom: 'matricule', libelle: 'Matricule' },
        { nom: 'filiere', libelle: 'Filière', type: 'select', options: FILIERES },
        { nom: 'niveau', libelle: 'Niveau', type: 'select', options: (v) => niveauxPour(v.filiere) },
    ],
}

export default function Etudiants() {
    return <PageGestion config={CONFIG} />
}