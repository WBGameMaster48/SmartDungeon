import { Outlet } from 'react-router'
import NavRail from './NavRail'
import './AppLayout.css'

/** Gabarit des pages connectées : barre de navigation à gauche, contenu à droite */
export default function AppLayout() {
  return (
    <div className="app-layout">
      <NavRail />
      <div className="app-contenu">
        <Outlet />
      </div>
    </div>
  )
}
