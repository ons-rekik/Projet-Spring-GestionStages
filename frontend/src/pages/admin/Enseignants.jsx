import { initiales } from '../../utils/format.js'
import PageGestion from './gestion/PageGestion.jsx'

const nomComplet = (x) => `${x.prenom} ${x.nom}`
const ou = (valeur) => valeur || '—'

const CONFIG = {
    url: '/enseignants',
    titre: 'Gestion des enseignants',
    titreListe: 'Liste des enseignants',
    sousTitre: 'Créez les comptes des enseignants encadrants',
    nouveau: 'Nouvel enseignant',
    modifier: 'Modifier l’enseignant',
    demonstratif: 'cet enseignant',
    singulier: 'enseignant',
    pluriel: 'enseignants',
    vide: 'Aucun enseignant enregistré pour le moment.',
    regleSuppression: 'Un enseignant qui encadre des stages ne peut pas être supprimé.',
    placeholderRecherche: 'Nom, prénom, email, spécialité ou département',
    messages: { cree: 'Enseignant créé.', modifie: 'Enseignant modifié.', supprime: 'Enseignant supprimé.' },
    nomAffiche: nomComplet,
    recherche: (x) => [x.nom, x.prenom, x.email, x.specialite, x.departement],
    colonnes: [
        {
            titre: 'Enseignant',
            rendu: (x) => (
                <div className="personne">
                    <span className="avatar-rond">{initiales(nomComplet(x))}</span>
                    <div><b>{nomComplet(x)}</b><small>{x.email}</small></div>
                </div>
            ),
        },
        { titre: 'Spécialité', rendu: (x) => ou(x.specialite) },
        { titre: 'Département', rendu: (x) => ou(x.departement) },
    ],
    champs: [
        { nom: 'prenom', libelle: 'Prénom', obligatoire: true },
        { nom: 'nom', libelle: 'Nom', obligatoire: true },
        { nom: 'email', libelle: 'Adresse email', type: 'email', obligatoire: true, placeholder: 'prenom.nom@iit.tn' },
        { nom: 'motDePasse', libelle: 'Mot de passe', type: 'password' },
        { nom: 'specialite', libelle: 'Spécialité', placeholder: 'Ex. : Développement web' },
        { nom: 'departement', libelle: 'Département', placeholder: 'Ex. : Informatique' },
    ],
}

export default function Enseignants() {
    return <PageGestion config={CONFIG} />
}