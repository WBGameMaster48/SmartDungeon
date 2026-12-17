import { useEffect, useRef } from 'react'
import { Link } from 'react-router'
import type { StatutPartie } from '../../types/api'

interface FinDePartieProps {
  statut: StatutPartie
  nom: string
  numeroTour: number
  derniereNarration: string
  onRelire: () => void
}

/** Fenêtre affichée quand la partie se termine pendant le jeu (mort ou quête accomplie) */
export default function FinDePartie({ statut, nom, numeroTour, derniereNarration, onRelire }: FinDePartieProps) {
  const premierBouton = useRef<HTMLButtonElement>(null)
  const victoire = statut === 'VICTOIRE'

  useEffect(() => {
    premierBouton.current?.focus()
    const echap = (e: globalThis.KeyboardEvent) => {
      if (e.key === 'Escape') onRelire()
    }
    window.addEventListener('keydown', echap)
    return () => window.removeEventListener('keydown', echap)
  }, [onRelire])

  return (
    <div className="fin-fond">
      <div className={`panneau fin fin-${statut}`} role="dialog" aria-modal="true" aria-labelledby="fin-titre">
        <p className="etiquette">{nom} · tour {numeroTour}</p>
        <h2 id="fin-titre">{victoire ? 'Quête accomplie.' : 'Tu es mort.'}</h2>
        <p className="fin-recit">{derniereNarration}</p>
        <div className="fin-actions">
          <button ref={premierBouton} type="button" className="bouton bouton-secondaire" onClick={onRelire}>
            Relire le récit
          </button>
          <Link to="/parties" className="bouton">Retour à mes parties</Link>
        </div>
      </div>
    </div>
  )
}
