import { initiales } from '../../utils/format.js'
import PageGestion from './gestion/PageGestion.jsx'

const ou = (valeur) => valeur || '—'

const CONFIG = {
    url: '/entreprises',
    titre: 'Gestion des entreprises',
    titreListe: 'Liste des entreprises d’accueil',
    sousTitre: 'Enregistrez les entreprises qui accueillent les stagiaires',
    nouveau: 'Nouvelle entreprise',
    modifier: 'Modifier l’entreprise',
    demonstratif: 'cette entreprise',
    singulier: 'entreprise',
    pluriel: 'entreprises',
    vide: 'Aucune entreprise enregistrée pour le moment.',
    regleSuppression: 'Une entreprise liée à des stages ne peut pas être supprimée.',
    placeholderRecherche: 'Nom, secteur, adresse ou tuteur',
    messages: { cree: 'Entreprise créée.', modifie: 'Entreprise modifiée.', supprime: 'Entreprise supprimée.' },
    nomAffiche: (x) => x.nom,
    recherche: (x) => [x.nom, x.secteur, x.adresse, x.tuteur],
    colonnes: [
        {
            titre: 'Entreprise',
            rendu: (x) => (
                <div className="personne">
                    <span className="avatar-rond">{initiales(x.nom)}</span>
                    <div><b>{x.nom}</b><small>{ou(x.adresse)}</small></div>
                </div>
            ),
        },
        { titre: 'Secteur', rendu: (x) => ou(x.secteur) },
        {
            titre: 'Contact',
            rendu: (x) => (
                <div>
                    {ou(x.tuteur)}
                    <small>{x.telephone || x.email || ''}</small>
                </div>
            ),
        },
    ],
    champs: [
        { nom: 'nom', libelle: 'Nom de l’entreprise', obligatoire: true },
        { nom: 'secteur', libelle: 'Secteur', placeholder: 'Ex. : Informatique' },
        { nom: 'adresse', libelle: 'Adresse' },
        { nom: 'tuteur', libelle: 'Tuteur en entreprise' },
        { nom: 'email', libelle: 'Email de contact', type: 'email' },
        { nom: 'telephone', libelle: 'Téléphone' },
    ],
}

export default function Entreprises() {
    return <PageGestion config={CONFIG} />
}