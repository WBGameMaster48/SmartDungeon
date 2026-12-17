export type Etape = 'histoire' | 'questions' | 'apercu'

const ETAPES: { cle: Etape; libelle: string }[] = [
  { cle: 'histoire', libelle: 'Ton histoire' },
  { cle: 'questions', libelle: 'Questions du MJ' },
  { cle: 'apercu', libelle: 'Aperçu' },
]

/** Fil d'Ariane des 3 étapes de la création */
export default function EtapesCreation({ etape }: { etape: Etape }) {
  const index = ETAPES.findIndex((e) => e.cle === etape)
  return (
    <ol className="etapes" aria-label="Étapes de la création">
      {ETAPES.map((e, i) => (
        <li key={e.cle} className={i === index ? 'active' : i < index ? 'faite' : undefined} aria-current={i === index ? 'step' : undefined}>
          <span className="etapes-numero mono">{i < index ? '✓' : i + 1}</span>
          {e.libelle}
        </li>
      ))}
    </ol>
  )
}
