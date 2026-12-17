import type { ArcDto } from '../../types/api'
import { romain } from '../../utils/libelles'

/** Mise en avant du retournement quand un arc vient de se terminer */
export default function BandeauRetournement({ arc, onFermer }: { arc: ArcDto; onFermer: () => void }) {
  return (
    <section className="retournement" role="status">
      <div>
        <p className="etiquette">Retournement · Arc {romain(arc.ordre)} terminé</p>
        <h2>{arc.titre}</h2>
        {arc.retournement && <p className="retournement-texte">{arc.retournement}</p>}
      </div>
      <button type="button" className="retournement-fermer" onClick={onFermer} aria-label="Fermer le retournement">×</button>
    </section>
  )
}
