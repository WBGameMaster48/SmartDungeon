import type { SurvivantGenere } from '../../types/api'
import { CARACTERISTIQUES, signe } from '../../utils/libelles'
import type { Etape } from './EtapesCreation'

export type Attente = 'aucune' | 'questions' | 'apercu' | 'aleatoire' | 'creation'

const MESSAGES_ATTENTE: Record<Exclude<Attente, 'aucune' | 'creation'>, string> = {
  questions: 'Le MJ lit ton histoire…',
  apercu: 'Le MJ imagine ton survivant…',
  aleatoire: 'Le MJ invente un survivant de toutes pièces…',
}

interface ApercuSurvivantProps {
  etape: Etape
  attente: Attente
  secondes: number
  nom: string | null
  apercu: SurvivantGenere | null
  /** Le joueur a changé son nom ou son histoire depuis la génération */
  obsolete: boolean
  onRegenerer: () => void
  onCommencer: () => void
}

function Attendre({ texte, secondes }: { texte: string; secondes: number }) {
  return (
    <div className="apercu-attente">
      <span className="points-attente" aria-hidden="true"><span /><span /><span /></span>
      <p>{texte} <span className="mono">{secondes} s</span></p>
    </div>
  )
}

/** Panneau de droite : ce que le MJ a déduit de l'histoire (maquette 3) */
export default function ApercuSurvivant(props: ApercuSurvivantProps) {
  const { etape, attente, secondes, nom, apercu, obsolete, onRegenerer, onCommencer } = props
  const attenteGeneration = attente === 'questions' || attente === 'apercu' || attente === 'aleatoire'

  return (
    <section className="panneau apercu" aria-live="polite" aria-busy={attente !== 'aucune'}>
      <div className="apercu-entete">
        <h2 className="etiquette">Aperçu du maître du jeu</h2>
        {apercu && attente === 'aucune' && <span className="mono apercu-etat">généré</span>}
      </div>

      {attenteGeneration && <Attendre texte={MESSAGES_ATTENTE[attente]} secondes={secondes} />}

      {!attenteGeneration && !apercu && (
        <p className="apercu-vide">
          {etape === 'questions'
            ? 'Réponds aux questions du MJ (ou passe-les), puis génère ton survivant.'
            : 'Écris ton histoire puis clique sur Continuer : s’il lui manque quelque chose, le MJ te posera quelques questions. Rien n’est enregistré tant que tu n’as pas commencé la partie.'}
        </p>
      )}

      {!attenteGeneration && apercu && nom && (
        <>
          <div>
            <p className="apercu-nom">{nom}</p>
            {apercu.metier && <p className="apercu-metier">{apercu.metier}</p>}
            {obsolete && <p className="apercu-obsolete">Tu as modifié ton histoire : régénère pour mettre l’aperçu à jour.</p>}
          </div>

          <div className="apercu-stats">
            {CARACTERISTIQUES.map(({ cle, nom: libelle }) => (
              <div key={cle} className="apercu-stat">
                <div className="apercu-stat-ligne">
                  <span>{libelle}</span>
                  <span className="mono">{signe(apercu.caracteristiques[cle])}</span>
                </div>
                {apercu.justifications?.[cle] && <p className="apercu-stat-raison">{apercu.justifications[cle]}</p>}
              </div>
            ))}
          </div>

          <div>
            <h3 className="etiquette apercu-sous-titre">Inventaire de départ</h3>
            <ul className="puces">
              {apercu.inventaire.map((objet, i) => <li key={`${objet}-${i}`}>{objet}</li>)}
            </ul>
          </div>

          <div className="apercu-quete">
            <h3 className="etiquette">Quête finale</h3>
            <p>{apercu.queteFinale}</p>
          </div>

          {attente === 'creation' ? (
            <Attendre texte="Le MJ prépare ton scénario et ses trois arcs…" secondes={secondes} />
          ) : (
            <div className="apercu-actions">
              <button type="button" className="bouton bouton-secondaire" onClick={onRegenerer}>Régénérer</button>
              <button type="button" className="bouton" onClick={onCommencer} disabled={obsolete}>Commencer la partie</button>
            </div>
          )}
        </>
      )}
    </section>
  )
}
