import { Navigate, Route, Routes } from 'react-router-dom'
import Layout from './components/Layout.jsx'
import Accueil from './pages/Accueil.jsx'
import Contact from './pages/Contact.jsx'
import Connexion from './pages/Connexion.jsx'
import TableauDeBord from './pages/admin/TableauDeBord.jsx'
import EspaceLayout from './espace/EspaceLayout.jsx'
import RouteProtegee from './auth/RouteProtegee.jsx'
import RedirectionEspace from './auth/RedirectionEspace.jsx'
import Soutenances from './pages/admin/Soutenances.jsx'
import Stages from './pages/admin/Stages.jsx'
import Etudiants from './pages/admin/Etudiants.jsx'
import Enseignants from './pages/admin/Enseignants.jsx'
import Entreprises from './pages/admin/Entreprises.jsx'
import MesDemandes from './pages/enseignant/MesDemandes.jsx'
import MessagerieEnseignant from './pages/enseignant/Messagerie.jsx'
import MessagerieEtudiant from './pages/etudiant/Messagerie.jsx'
import MesStagiaires from './pages/enseignant/MesStagiaires.jsx'
import MesLivrables from './pages/etudiant/MesLivrables.jsx'
import MonStage from './pages/etudiant/MonStage.jsx'
import Suivi from './pages/etudiant/Suivi.jsx'
import Calendrier from './pages/Calendrier.jsx'
import Journal from './pages/admin/Journal.jsx'
import Profil from './pages/Profil.jsx'

export default function App() {
    return (
        <Routes>
            <Route element={<Layout />}>
                <Route path="/" element={<Accueil />} />
                <Route path="/contact" element={<Contact />} />
            </Route>

            <Route path="/connexion" element={<Connexion />} />

            <Route element={<RouteProtegee />}>
                <Route path="/espace" element={<RedirectionEspace />} />
            </Route>

            <Route element={<RouteProtegee roles={['ADMIN']} />}>
                <Route path="/espace/admin" element={<EspaceLayout />}>
                    <Route index element={<TableauDeBord />} />
                    <Route path="stages" element={<Stages />} />
                    <Route path="soutenances" element={<Soutenances />} />
                    <Route path="etudiants" element={<Etudiants />} />
                    <Route path="enseignants" element={<Enseignants />} />
                    <Route path="entreprises" element={<Entreprises />} />
                    <Route path="journal" element={<Journal />} />
                    <Route path="calendrier" element={<Calendrier />} />
                    <Route path="profil" element={<Profil />} />
                </Route>
            </Route>

            <Route element={<RouteProtegee roles={['ENSEIGNANT']} />}>
                <Route path="/espace/enseignant" element={<EspaceLayout />}>
                    <Route index element={<MesStagiaires />} />
                    <Route path="demandes" element={<MesDemandes />} />
                    <Route path="messagerie" element={<MessagerieEnseignant />} />
                    <Route path="calendrier" element={<Calendrier />} />
                    <Route path="profil" element={<Profil />} />
                </Route>
            </Route>
            <Route element={<RouteProtegee roles={['ETUDIANT']} />}>
                <Route path="/espace/etudiant" element={<EspaceLayout />}>
                    <Route index element={<MonStage />} />
                    <Route path="livrables" element={<MesLivrables />} />
                    <Route path="suivi" element={<Suivi />} />
                    <Route path="messagerie" element={<MessagerieEtudiant />} />
                    <Route path="calendrier" element={<Calendrier />} />
                    <Route path="profil" element={<Profil />} />
                </Route>
            </Route>

            <Route path="*" element={<Navigate to="/" replace />} />
        </Routes>
    )
}