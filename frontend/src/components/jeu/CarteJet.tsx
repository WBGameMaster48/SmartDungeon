import { useEffect, useState } from 'react'
import type { JetDto } from '../../types/api'
import { ABREV_CARACTERISTIQUE, LIBELLE_RESULTAT, NOM_CARACTERISTIQUE, signe } from '../../utils/libelles'

interface CarteJetProps {
  /** Dernier jet, null au tour 0 ou si l'action ne demandait pas de jet */
  jet: JetDto | null
  /** Vrai pendant que le back joue le tour : le dé roule */
  roule: boolean
  /** Vrai au tour 0 : aucun jet n'a encore été fait */
  debutDePartie: boolean
}

/** Carte du jet de dé (maquette C) : d20, modificateur, total, seuil et résultat */
export default function CarteJet({ jet, roule, debutDePartie }: CarteJetProps) {
  const [faceAuHasard, setFaceAuHasard] = useState(1)

  // Pendant l'attente, la face affichée change toutes les 80 ms
  useEffect(() => {
    if (!roule) return
    const minuteur = setInterval(() => setFaceAuHasard(1 + Math.floor(Math.random() * 20)), 80)
    return () => clearInterval(minuteur)
  }, [roule])

  const etat = roule ? 'roule' : !jet ? 'vide' : jet.reussi ? 'reussi' : 'rate'
  const face = roule ? faceAuHasard : jet?.de ?? '–'
  const critique = jet && (jet.resultat === 'REUSSITE_CRITIQUE' || jet.resultat === 'ECHEC_CRITIQUE')

  return (
    <section className={`panneau carte-jet carte-jet-${etat}`} aria-live="polite" aria-busy={roule}>
      <div className="carte-jet-haut">
        <div className={roule ? 'de de-roule' : 'de de-pose'} key={roule ? 'roule' : `${jet?.de}-${jet?.seuil}`}>
          <svg viewBox="0 0 200 200" role="img" aria-label={roule ? 'Le dé roule' : jet ? `Dé à vingt faces : ${jet.de}` : 'Aucun jet'}>
            <polygon points="100,8 180,54 180,146 100,192 20,146 20,54" className="de-contour" />
            <polygon points="100,50 150,136 50,136" className="de-face" />
            <g className="de-aretes">
              <line x1="100" y1="50" x2="20" y2="54" /><line x1="100" y1="50" x2="100" y2="8" /><line x1="100" y1="50" x2="180" y2="54" />
              <line x1="150" y1="136" x2="180" y2="54" /><line x1="150" y1="136" x2="180" y2="146" /><line x1="150" y1="136" x2="100" y2="192" />
              <line x1="50" y1="136" x2="100" y2="192" /><line x1="50" y1="136" x2="20" y2="146" /><line x1="50" y1="136" x2="20" y2="54" />
            </g>
          </svg>
          <span className="de-valeur mono" aria-hidden="true">{face}</span>
        </div>
        <div>
          <p className="etiquette">
            {roule ? 'Jet en cours' : jet ? `Jet ${/^[AEIOU]/.test(jet.caracteristique) ? 'd’' : 'de '}${NOM_CARACTERISTIQUE[jet.caracteristique].toLowerCase()}` : 'Jet de dé'}
          </p>
          <p className="carte-jet-titre">
            {roule ? 'Le dé roule…' : jet ? LIBELLE_RESULTAT[jet.resultat] : debutDePartie ? 'Pas encore de jet' : 'Pas de jet à ce tour'}
          </p>
        </div>
      </div>

      {jet || roule ? (
        <>
          <dl className="carte-jet-detail mono">
            <div><dt>dé</dt><dd>{roule ? '…' : jet?.de}</dd></div>
            <div><dt>{jet && !roule ? ABREV_CARACTERISTIQUE[jet.caracteristique] : 'mod'}</dt><dd>{roule ? '…' : jet && signe(jet.modificateur)}</dd></div>
            <div><dt>total</dt><dd>{roule ? '…' : jet?.total}</dd></div>
            <div><dt>seuil</dt><dd>{roule ? '…' : jet?.seuil}</dd></div>
          </dl>
          <p className="carte-jet-resultat">
            {roule || !jet
              ? 'Java lance le d20…'
              : `${jet.reussi ? 'RÉUSSITE' : 'ÉCHEC'}${critique ? ' CRITIQUE' : ''} · ${jet.total} ${jet.reussi ? '≥' : '<'} ${jet.seuil}`}
          </p>
        </>
      ) : (
        <p className="carte-jet-vide">
          {debutDePartie
            ? 'Décris ta première action : le MJ choisit la caractéristique et le seuil, Java lance le d20.'
            : 'Le MJ a jugé que cette action ne demandait pas de jet.'}
        </p>
      )}
    </section>
  )
}
