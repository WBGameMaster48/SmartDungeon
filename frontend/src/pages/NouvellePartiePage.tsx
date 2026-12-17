import { useEffect, useRef, useState, type FormEvent } from 'react'
import { useNavigate } from 'react-router'
import ApercuSurvivant, { type Attente } from '../components/creation/ApercuSurvivant'
import EtapesCreation, { type Etape } from '../components/creation/EtapesCreation'
import QuestionsMJ from '../components/creation/QuestionsMJ'
import { IconeDe } from '../components/Icones'
import { useChrono } from '../hooks/useChrono'
import { api, messageErreur } from '../services/api'
import type { QuestionCreationDto, ReponseCreationDto, SurvivantGenere } from '../types/api'
import { tronquer } from '../utils/libelles'
import './NouvellePartiePage.css'

const MAX_HISTOIRE = 1000
const MIN_HISTOIRE = 20

/** Ce dont le MJ a besoin pour construire la partie : affiché comme repères pendant l'écriture */
const REPERES = [
  'Ce que tu faisais avant la chute',
  'Qui ou quoi tu cherches à retrouver',
  'Une force et une faiblesse',
  'Ce que tu as emporté en fuyant',
]

/** Nom, histoire et réponses qui ont servi à générer l'aperçu affiché */
interface Source {
  nom: string
  histoire: string
  reponses: ReponseCreationDto[]
}

export default function NouvellePartiePage() {
  const navigate = useNavigate()

  const [etape, setEtape] = useState<Etape>('histoire')
  const [nom, setNom] = useState('')
  const [histoire, setHistoire] = useState('')
  const [questions, setQuestions] = useState<QuestionCreationDto[]>([])
  const [reponses, setReponses] = useState<Record<string, string>>({})
  const [apercu, setApercu] = useState<SurvivantGenere | null>(null)
  const [source, setSource] = useState<Source | null>(null)
  const [attente, setAttente] = useState<Attente>('aucune')
  const [erreur, setErreur] = useState<string | null>(null)
  const secondes = useChrono(attente !== 'aucune')
  const apercuRef = useRef<HTMLElement>(null)

  // Sur téléphone, l'aperçu est sous le formulaire : on y descend dès qu'il est prêt
  useEffect(() => {
    if (apercu && window.matchMedia('(max-width: 980px)').matches) {
      apercuRef.current?.scrollIntoView({ behavior: 'smooth', block: 'start' })
    }
  }, [apercu])

  const occupe = attente !== 'aucune'
  const obsolete = source !== null && (source.nom !== nom.trim() || source.histoire !== histoire.trim())

  // Réponses non vides, avec le texte de la question pour que l'IA ait le contexte
  const listeReponses: ReponseCreationDto[] = questions
    .map((q) => ({ question: q.question, reponse: (reponses[q.id] ?? '').trim() }))
    .filter((r) => r.reponse)

  /** Encadre un appel au back : état d'attente + message d'erreur */
  async function attendre(type: Attente, action: () => Promise<void>) {
    setErreur(null)
    setAttente(type)
    try {
      await action()
    } catch (e) {
      setErreur(messageErreur(e))
    } finally {
      setAttente('aucune')
    }
  }

  async function genererApercu(reps: ReponseCreationDto[]) {
    const demande = { nom: nom.trim(), histoire: histoire.trim(), reponses: reps }
    setApercu(await api.apercuSurvivant(demande))
    setSource(demande)
    setEtape('apercu')
  }

  // Étape 1 → le MJ lit l'histoire : soit il pose des questions, soit il passe directement à l'aperçu
  function continuer(e: FormEvent<HTMLFormElement>) {
    e.preventDefault()
    if (nom.trim().length < 2 || histoire.trim().length < MIN_HISTOIRE) {
      setErreur(`Donne un nom à ton survivant et raconte son histoire (${MIN_HISTOIRE} caractères minimum).`)
      return
    }
    void attendre('questions', async () => {
      const resultat = await api.questionsCreation({ nom: nom.trim(), histoire: histoire.trim() })
      if (resultat.complet || resultat.questions.length === 0) {
        setQuestions([])
        setAttente('apercu')
        await genererApercu([])
      } else {
        // On garde les réponses déjà données aux questions qui reviennent
        setQuestions(resultat.questions)
        setEtape('questions')
      }
    })
  }

  function surprendreMoi() {
    void attendre('aleatoire', async () => {
      const aleatoire = await api.survivantAleatoire()
      setNom(aleatoire.nom)
      setHistoire(aleatoire.histoire)
      setQuestions([])
      setReponses({})
      setApercu(aleatoire.survivant)
      setSource({ nom: aleatoire.nom, histoire: aleatoire.histoire, reponses: [] })
      setEtape('apercu')
    })
  }

  function commencer() {
    if (!apercu || !source) return
    void attendre('creation', async () => {
      // On renvoie le survivant de l'aperçu pour que le back ne le régénère pas autrement
      const partie = await api.creerPartie({ ...source, survivant: apercu })
      navigate(`/jeu/${partie.id}`)
    })
  }

  return (
    <div className="nouvelle-partie">
      <title>Nouvelle partie · Dernier Signal</title>

      <main className="nouvelle-partie-formulaire">
        <div className="nouvelle-partie-entete">
          <div>
            <p className="etiquette nouvelle-partie-surtitre">Nouvelle partie</p>
            <h1>Qui étais-tu avant la chute ?</h1>
            <p className="nouvelle-partie-intro">
              Donne un nom à ton survivant et raconte son histoire en quelques lignes. Le maître du jeu en déduit ses
              caractéristiques, son inventaire de départ et sa quête.
            </p>
          </div>
          <div className="hasard">
            <button type="button" className="bouton bouton-secondaire" onClick={surprendreMoi} disabled={occupe}>
              <IconeDe />Survivant au hasard
            </button>
            <span>Pas d’inspiration ? Le MJ invente nom, histoire et caractéristiques : idéal pour tester ou présenter.</span>
          </div>
        </div>

        <EtapesCreation etape={etape} />

        {erreur && <p className="message-erreur" role="alert">{erreur}</p>}

        {etape === 'questions' ? (
          <section className="etape-questions" aria-labelledby="titre-questions">
            <div className="rappel-histoire panneau">
              <div>
                <p className="rappel-nom">{nom}</p>
                <p className="rappel-texte">{tronquer(histoire, 180)}</p>
              </div>
              <button type="button" className="lien-discret" onClick={() => setEtape('histoire')} disabled={occupe}>
                Modifier mon histoire
              </button>
            </div>

            <div>
              <h2 id="titre-questions" className="etape-titre">Le MJ a besoin d’en savoir un peu plus</h2>
              <p className="etape-aide">
                Choisis une idée ou réponds avec tes mots. Une question laissée vide, le MJ l’improvisera.
              </p>
            </div>

            <QuestionsMJ
              questions={questions}
              reponses={reponses}
              onRepondre={(id, reponse) => setReponses((r) => ({ ...r, [id]: reponse }))}
              desactive={occupe}
            />

            <div className="etape-actions">
              <button type="button" className="bouton" onClick={() => void attendre('apercu', () => genererApercu(listeReponses))} disabled={occupe}>
                <IconeDe />Générer mon survivant
              </button>
              <button type="button" className="bouton bouton-secondaire" onClick={() => void attendre('apercu', () => genererApercu([]))} disabled={occupe}>
                Passer les questions
              </button>
            </div>
          </section>
        ) : (
          <form onSubmit={continuer} noValidate>
            <div className="champ">
              <label htmlFor="nom">Nom du survivant</label>
              <input id="nom" type="text" maxLength={60} placeholder="Léa Marchand" value={nom}
                onChange={(e) => setNom(e.target.value)} disabled={occupe} />
            </div>
            <div className="champ">
              <label htmlFor="histoire">Ton histoire</label>
              <textarea
                id="histoire"
                rows={7}
                maxLength={MAX_HISTOIRE}
                placeholder="Infirmière aux urgences de Rouen. Le soir où les sirènes se sont tues, j'ai aidé à charger les patients dans le convoi de l'hôpital…"
                value={histoire}
                onChange={(e) => setHistoire(e.target.value)}
                disabled={occupe}
                aria-describedby="histoire-aide reperes"
              />
              <div id="histoire-aide" className="champ-aide">
                <span>Plus ton histoire est précise, plus le MJ s’en servira.</span>
                <span className="mono">{histoire.length} / {MAX_HISTOIRE}</span>
              </div>
            </div>

            <div id="reperes" className="reperes">
              <p className="etiquette">Ce qui aide le MJ</p>
              <ul>
                {REPERES.map((r) => <li key={r}>{r}</li>)}
              </ul>
              <p className="reperes-note">Il manque quelque chose ? Pas de souci : le MJ te posera la question.</p>
            </div>

            {etape === 'apercu' && listeReponses.length > 0 && (
              <div className="reponses-donnees">
                <p className="etiquette">Tes réponses au MJ</p>
                <ul>
                  {listeReponses.map((r) => <li key={r.question}><span>{r.question}</span> {r.reponse}</li>)}
                </ul>
                <button type="button" className="lien-discret" onClick={() => setEtape('questions')} disabled={occupe}>
                  Modifier mes réponses
                </button>
              </div>
            )}

            <button type="submit" className={etape === 'apercu' ? 'bouton bouton-secondaire nouvelle-partie-continuer' : 'bouton nouvelle-partie-continuer'} disabled={occupe}>
              {etape === 'apercu' ? 'Relancer le MJ sur mon histoire' : 'Continuer'}
            </button>
          </form>
        )}
      </main>

      <aside className="nouvelle-partie-apercu" ref={apercuRef}>
        <ApercuSurvivant
          etape={etape}
          attente={attente}
          secondes={secondes}
          nom={source?.nom ?? null}
          apercu={apercu}
          obsolete={obsolete}
          onRegenerer={() => void attendre('apercu', () => genererApercu(obsolete ? listeReponses : source?.reponses ?? []))}
          onCommencer={commencer}
        />
      </aside>
    </div>
  )
}
