import { NavLink, useMatch, useNavigate } from 'react-router'
import { useAuth } from '../context/AuthContext'
import { MODE_BOUCHONS } from '../services/api'
import { IconeParties, IconePlus, IconeQuitter, IconeRecit } from './Icones'

/** Barre de navigation partagée (maquette C), en bas de l'écran sur mobile */
export default function NavRail() {
  const { pseudo, deconnecter } = useAuth()
  const navigate = useNavigate()
  const surPartie = useMatch('/jeu/:id')

  function quitter() {
    deconnecter()
    navigate('/connexion', { replace: true })
  }

  return (
    <nav className="navrail" aria-label="Navigation du jeu">
      <div className="navrail-logo" title={pseudo ? `Connecté : ${pseudo}` : undefined}>
        DS
        {MODE_BOUCHONS && <span className="navrail-demo">démo</span>}
      </div>

      {surPartie && (
        <NavLink to={surPartie.pathname} className="navrail-lien">
          <IconeRecit />Récit
        </NavLink>
      )}
      <NavLink to="/parties" className="navrail-lien">
        <IconeParties />Parties
      </NavLink>
      <NavLink to="/nouvelle-partie" className="navrail-lien">
        <IconePlus />Nouvelle
      </NavLink>

      <button type="button" className="navrail-lien navrail-quitter" onClick={quitter}>
        <IconeQuitter />Quitter
      </button>
    </nav>
  )
}
