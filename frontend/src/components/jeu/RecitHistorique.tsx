import type { TourHistoriqueDto } from '../../types/api'
import { ABREV_CARACTERISTIQUE, LIBELLE_RESULTAT, signe } from '../../utils/libelles'

/** « Relire le récit » : tous les tours renvoyés par le back, du plus ancien au plus récent */
export default function RecitHistorique({ tours }: { tours: TourHistoriqueDto[] }) {
  return (
    <ol className="historique">
      {tours.map((tour) => (
        <li key={tour.numero} className="historique-tour">
          <p className="etiquette">{tour.numero === 0 ? 'Début' : `Tour ${tour.numero}`}</p>
          {tour.actionJoueur && <p className="historique-action">« {tour.actionJoueur} »</p>}
          {tour.jet && (
            <p className={`historique-jet mono ${tour.jet.reussi ? 'reussi' : 'rate'}`}>
              {ABREV_CARACTERISTIQUE[tour.jet.caracteristique]} · d20 {tour.jet.de} {signe(tour.jet.modificateur)} = {tour.jet.total} / seuil {tour.jet.seuil} · {LIBELLE_RESULTAT[tour.jet.resultat]}
            </p>
          )}
          <p className="historique-narration">{tour.narration}</p>
        </li>
      ))}
    </ol>
  )
}
