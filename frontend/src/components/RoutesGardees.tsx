import { Navigate, Outlet, useLocation } from 'react-router'
import { useAuth } from '../context/AuthContext'

/** Pages réservées aux joueurs connectés : sinon, direction /connexion (en retenant la page demandée) */
export function RouteProtegee() {
  const { estConnecte } = useAuth()
  const location = useLocation()
  if (!estConnecte) return <Navigate to="/connexion" replace state={{ depuis: location.pathname }} />
  return <Outlet />
}

/**
 * Connexion et inscription. Dès que le joueur est connecté, c'est ce composant (et lui seul)
 * qui le redirige : vers la page demandée avant la connexion, sinon vers Mes parties.
 */
export function RouteInvite() {
  const { estConnecte } = useAuth()
  const location = useLocation()
  if (estConnecte) {
    const depuis = (location.state as { depuis?: string } | null)?.depuis
    return <Navigate to={depuis ?? '/parties'} replace />
  }
  return <Outlet />
}
