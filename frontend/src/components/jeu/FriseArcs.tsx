import { Fragment } from 'react'
import type { ArcDto } from '../../types/api'
import { romain, tronquer } from '../../utils/libelles'

interface FriseArcsProps {
  arcs: ArcDto[]
  queteFinale: string
}

/** Frise des 3 arcs + objectifs de l'arc en cours. Un arc verrouillé garde son titre secret. */
export default function FriseArcs({ arcs, queteFinale }: FriseArcsProps) {
  const tries = [...arcs].sort((a, b) => a.ordre - b.ordre)
  const enCours = tries.find((a) => a.statut === 'EN_COURS')

  return (
    <section className="frise" aria-label="Progression de l'histoire">
      <ol className="frise-arcs">
        {tries.map((arc) => {
          const atteints = arc.objectifs.filter((o) => o.atteint).length
          return (
            <Fragment key={arc.ordre}>
              <li className={`frise-arc frise-arc-${arc.statut}`}>
                <span className="frise-point" aria-hidden="true" />
                Arc {romain(arc.ordre)} · {arc.statut === 'VERROUILLE' ? '???' : arc.titre}
                {arc.statut === 'EN_COURS' && <> · {atteints}/{arc.objectifs.length}</>}
                <span className="visuellement-cache">
                  {arc.statut === 'TERMINE' ? ' (terminé)' : arc.statut === 'EN_COURS' ? ' (en cours)' : ' (verrouillé)'}
                </span>
              </li>
              <li className="frise-trait" aria-hidden="true" />
            </Fragment>
          )
        })}
        <li className="frise-quete" title={queteFinale}>Quête : {tronquer(queteFinale, 60)}</li>
      </ol>

      {enCours && (
        <ul className="frise-objectifs" aria-label={`Objectifs de l'arc ${romain(enCours.ordre)}`}>
          {[...enCours.objectifs].sort((a, b) => a.ordre - b.ordre).map((o) => (
            <li key={o.ordre} className={o.atteint ? 'atteint' : undefined}>
              <span aria-hidden="true">{o.atteint ? '✓' : '○'}</span> {o.libelle}
              {o.atteint && <span className="visuellement-cache"> (atteint)</span>}
            </li>
          ))}
        </ul>
      )}
    </section>
  )
}
