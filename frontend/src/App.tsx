import { Navigate, Route, Routes } from 'react-router'
import AppLayout from './components/AppLayout'
import { RouteInvite, RouteProtegee } from './components/RoutesGardees'
import ConnexionPage from './pages/ConnexionPage'
import InscriptionPage from './pages/InscriptionPage'
import IntrouvablePage from './pages/IntrouvablePage'
import JeuPage from './pages/JeuPage'
import MesPartiesPage from './pages/MesPartiesPage'
import NouvellePartiePage from './pages/NouvellePartiePage'

export default function App() {
  return (
    <Routes>
      <Route index element={<Navigate to="/parties" replace />} />

      {/* Pages accessibles sans être connecté */}
      <Route element={<RouteInvite />}>
        <Route path="/connexion" element={<ConnexionPage />} />
        <Route path="/inscription" element={<InscriptionPage />} />
      </Route>

      {/* Pages du jeu : connexion obligatoire, barre de navigation à gauche */}
      <Route element={<RouteProtegee />}>
        <Route element={<AppLayout />}>
          <Route path="/parties" element={<MesPartiesPage />} />
          <Route path="/nouvelle-partie" element={<NouvellePartiePage />} />
          <Route path="/jeu/:id" element={<JeuPage />} />
        </Route>
      </Route>

      <Route path="*" element={<IntrouvablePage />} />
    </Routes>
  )
}
