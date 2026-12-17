import type { StatutPartie } from '../../types/api'
import { LIBELLE_STATUT } from '../../utils/libelles'
import { VilleEnRuine } from '../Illustrations'

interface SceneBannerProps {
  lieu: string
  numeroTour: number
  statut: StatutPartie
}

/** Bandeau du haut : illustration, lieu et numéro du tour */
export default function SceneBanner({ lieu, numeroTour, statut }: SceneBannerProps) {
  return (
    <header className="scene-banner">
      <VilleEnRuine format="bandeau" />
      <div className="scene-banner-texte">
        <h1>{lieu}</h1>
        <p className="mono">
          {numeroTour === 0 ? 'Début de la partie' : `Tour ${numeroTour}`}
          {statut !== 'EN_COURS' && <> · {LIBELLE_STATUT[statut]}</>}
        </p>
      </div>
    </header>
  )
}
