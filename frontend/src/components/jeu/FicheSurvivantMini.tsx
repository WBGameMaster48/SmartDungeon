import type { SurvivantDto } from '../../types/api'
import { CARACTERISTIQUES, LIBELLE_ETAT, signe } from '../../utils/libelles'
import BarrePv from '../BarrePv'

/** Fiche résumée du survivant : PV, caractéristiques, états et sac */
export default function FicheSurvivantMini({ survivant }: { survivant: SurvivantDto }) {
  return (
    <section className="panneau fiche" aria-label="Fiche du survivant">
      <div className="fiche-ligne">
        <h2 className="fiche-nom">{survivant.nom}</h2>
        <span className="mono fiche-pv">PV {survivant.pv}/{survivant.pvMax}</span>
      </div>
      <BarrePv pv={survivant.pv} pvMax={survivant.pvMax} />
      <ul className="fiche-stats mono">
        {CARACTERISTIQUES.map(({ cle, nom, abrev }) => (
          <li key={cle} title={nom}>
            <abbr title={nom}>{abrev}</abbr> {signe(survivant.caracteristiques[cle])}
          </li>
        ))}
      </ul>

      {survivant.etats.length > 0 && (
        <ul className="fiche-etats" aria-label="États">
          {survivant.etats.map((etat) => <li key={etat}>{LIBELLE_ETAT[etat]}</li>)}
        </ul>
      )}

      <details className="fiche-sac">
        <summary>Sac · {survivant.inventaire.reduce((total, o) => total + o.quantite, 0)} objet(s)</summary>
        {survivant.inventaire.length === 0 ? (
          <p className="fiche-sac-vide">Ton sac est vide.</p>
        ) : (
          <ul className="puces">
            {survivant.inventaire.map((o) => (
              <li key={o.nom} title={o.description ?? undefined}>
                {o.nom}{o.quantite > 1 && ` ×${o.quantite}`}
              </li>
            ))}
          </ul>
        )}
      </details>
    </section>
  )
}
