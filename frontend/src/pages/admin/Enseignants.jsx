import { api } from '../../api/client.js'
import { CAPACITE_PAR_DEFAUT, classeCharge, libelleCharge } from '../../utils/charge.js'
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
    // la liste affiche aussi la charge d'encadrement (stages en cours / capacité)
    charger: async () => {
        const [liste, charges] = await Promise.all([api.get('/enseignants'), api.get('/enseignants/charges')])
        const parId = new Map(charges.map((c) => [c.enseignantId, c]))
        return liste.map((e) => ({
            ...e,
            charge: parId.get(e.id)?.charge ?? 0,
            capacite: parId.get(e.id)?.capaciteMax ?? CAPACITE_PAR_DEFAUT,
        }))
    },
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
        {
            titre: 'Charge',
            rendu: (x) => <span className={`badge ${classeCharge(x.charge, x.capacite)}`}>{libelleCharge(x.charge, x.capacite)}</span>,
        },
    ],
    champs: [
        { nom: 'prenom', libelle: 'Prénom', obligatoire: true },
        { nom: 'nom', libelle: 'Nom', obligatoire: true },
        { nom: 'email', libelle: 'Adresse email', type: 'email', obligatoire: true, placeholder: 'prenom.nom@iit.tn' },
        { nom: 'motDePasse', libelle: 'Mot de passe', type: 'password' },
        { nom: 'specialite', libelle: 'Spécialité', placeholder: 'Ex. : Développement web' },
        { nom: 'departement', libelle: 'Département', placeholder: 'Ex. : Informatique' },
        {
            nom: 'capaciteMax', libelle: 'Capacité d’encadrement', type: 'number', min: 1, max: 10, placeholder: '10',
            aide: 'Nombre maximum de stagiaires, de 1 à 10. Vide = 10.',
        },
    ],
}

export default function Enseignants() {
    return <PageGestion config={CONFIG} />
}