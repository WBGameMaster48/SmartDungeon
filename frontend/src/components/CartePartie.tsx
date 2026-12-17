import { useState } from 'react'
import { Link } from 'react-router'
import type { PartieResumeDto } from '../types/api'
import { LIBELLE_STATUT, depuis, romain, tronquer } from '../utils/libelles'
import BarrePv from './BarrePv'
import { VignettePartie } from './Illustrations'

interface CartePartieProps {
  partie: PartieResumeDto
  onAbandonner: (id: number) => Promise<void>
}

/** Une carte de l'écran Mes parties (maquette 2) */
export default function CartePartie({ partie, onAbandonner }: CartePartieProps) {
  const [confirmation, setConfirmation] = useState(false)
  const [abandonEnCours, setAbandonEnCours] = useState(false)
  const enCours = partie.statut === 'EN_COURS'
  const arc = partie.arc

  async function abandonner() {
    setAbandonEnCours(true)
    try {
      await onAbandonner(partie.id)
    } finally {
      setAbandonEnCours(false)
      setConfirmation(false)
    }
  }

  return (
    <article className="carte-partie panneau">
      <VignettePartie statut={partie.statut} />
      <div className="carte-partie-corps">
        <div className="carte-partie-titre">
          <h2>{partie.nomSurvivant}</h2>
          <span className={`badge badge-${partie.statut}`}>{LIBELLE_STATUT[partie.statut]}</span>
        </div>
        <p className="carte-partie-lieu mono">
          {partie.lieuActuel} · tour {partie.numeroTour}
        </p>

        {enCours ? (
          <>
            {arc && (
              <p className="carte-partie-arc">
                Arc {romain(arc.ordre)} · {arc.titre}{' '}
                <span>({arc.objectifsAtteints}/{arc.objectifsTotal})</span>
              </p>
            )}
            <div className="carte-partie-pv mono">
              <BarrePv pv={partie.pv} pvMax={partie.pvMax} />
              PV {partie.pv}/{partie.pvMax}
            </div>
          </>
        ) : (
          <p className="carte-partie-resume">
            {partie.derniereNarration ? tronquer(partie.derniereNarration, 140) : 'Aucun récit enregistré.'}
            {arc && <> Arc {romain(arc.ordre)} atteint.</>}
          </p>
        )}

        <p className="carte-partie-date">Dernière action {depuis(partie.dateDerniereAction)}</p>

        <div className="carte-partie-actions">
          {enCours ? (
            confirmation ? (
              <div className="carte-partie-confirmation" role="group" aria-label="Confirmer l'abandon">
                <span>Abandonner {partie.nomSurvivant} ? C’est définitif.</span>
                <div>
                  <button type="button" className="bouton bouton-danger" onClick={abandonner} disabled={abandonEnCours}>
                    {abandonEnCours ? 'Abandon…' : 'Oui, abandonner'}
                  </button>
                  <button type="button" className="bouton bouton-secondaire" onClick={() => setConfirmation(false)} disabled={abandonEnCours}>
                    Non
                  </button>
                </div>
              </div>
            ) : (
              <>
                <Link to={`/jeu/${partie.id}`} className="bouton bouton-bloc">Reprendre</Link>
                <button type="button" className="carte-partie-abandon" onClick={() => setConfirmation(true)}>
                  Abandonner la partie
                </button>
              </>
            )
          ) : (
            <Link to={`/jeu/${partie.id}`} className="bouton bouton-secondaire bouton-bloc">Relire le récit</Link>
          )}
        </div>
      </div>
    </article>
  )
}
