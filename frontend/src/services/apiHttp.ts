// Une fonction typée par route du contrat d'API (les 8 routes du dossier de conception + 2 pour la création guidée).
import type {
  ActionDto,
  ConnexionDto,
  CreationDto,
  InscriptionDto,
  JetDto,
  JetonDto,
  JoueurDto,
  PartieDto,
  PartieResumeDto,
  QuestionsCreationDto,
  SurvivantAleatoireDto,
  SurvivantGenere,
  TourDto,
} from '../types/api'
import { ErreurApi } from './erreurs'
import { lireSession } from './jeton'

const URL_API = import.meta.env.VITE_API_URL ?? ''

// Délais maximum : sur un PC sans carte graphique, une création (scénario) peut dépasser 2 min.
// Aligné sur le délai du streaming et sur spring.mvc.async.request-timeout (5 min) côté back.
const DELAI_COURT_MS = 15_000
const DELAI_IA_MS = 300_000

// Appelé sur une réponse 401 (jeton absent ou expiré) : l'AuthProvider s'y abonne pour déconnecter
let surNonAutorise: (() => void) | null = null
export function definirSurNonAutorise(callback: (() => void) | null): void {
  surNonAutorise = callback
}

// Quand le back ne donne pas de détail (502 = le proxy de Vite ne trouve pas le back sur le port 8080)
const MESSAGES_PAR_DEFAUT: Record<number, string> = {
  401: 'Identifiant ou mot de passe incorrect.',
  404: 'Introuvable : cette partie n’existe pas ou n’est pas à toi.',
  502: 'Le serveur ne répond pas : le back est-il lancé sur le port 8080 ?',
  503: 'Le maître du jeu est indisponible : Ollama est-il lancé ?',
  504: 'Le maître du jeu met trop de temps à répondre. Réessaie dans un instant.',
}

async function requete<T>(methode: 'GET' | 'POST', chemin: string, corps?: unknown, delaiMs = DELAI_COURT_MS): Promise<T> {
  const entetes: Record<string, string> = { Accept: 'application/json' }
  if (corps !== undefined) entetes['Content-Type'] = 'application/json'
  const session = lireSession()
  if (session) entetes.Authorization = `Bearer ${session.jeton}`

  let reponse: Response
  try {
    reponse = await fetch(URL_API + chemin, {
      method: methode,
      headers: entetes,
      body: corps === undefined ? undefined : JSON.stringify(corps),
      signal: AbortSignal.timeout(delaiMs),
    })
  } catch (e) {
    if (e instanceof DOMException && e.name === 'TimeoutError') {
      throw new ErreurApi('Le maître du jeu met trop de temps à répondre. Réessaie dans un instant.', 504)
    }
    throw new ErreurApi('Le serveur ne répond pas : le back est-il lancé ?', 0)
  }

  // 401 sur /api/auth/connexion = mauvais identifiants ; ailleurs = jeton absent ou expiré
  if (reponse.status === 401 && !chemin.startsWith('/api/auth/')) {
    surNonAutorise?.()
    throw new ErreurApi('Ta session a expiré, reconnecte-toi.', 401)
  }
  if (!reponse.ok) {
    // Le back renvoie un ProblemDetail : { status, title, detail }
    const erreur = await reponse.json().catch(() => null)
    throw new ErreurApi(erreur?.detail ?? erreur?.message ?? MESSAGES_PAR_DEFAUT[reponse.status] ?? `Erreur ${reponse.status}`, reponse.status)
  }
  if (reponse.status === 204) return undefined as T
  return (await reponse.json()) as T
}

/** Ce que l'écran de jeu reçoit pendant un tour en streaming */
export interface EcouteTour {
  /** Le jet de dé, dès que Java l'a lancé (avant que le MJ écrive) */
  onJet?: (jet: JetDto) => void
  /** Un morceau du récit, au fur et à mesure qu'Ollama l'écrit */
  onMorceau?: (texte: string) => void
}

// Un tour en streaming peut durer plus longtemps qu'une réponse d'un coup : le texte arrive en continu
const DELAI_FLUX_MS = 300_000

/**
 * Route 7 en streaming (Server-Sent Events) : événements "jet", puis "morceau" (×N), puis "tour".
 * La promesse renvoie le TourDto final, exactement comme jouerTour.
 */
async function jouerTourEnFlux(id: number, dto: ActionDto, ecoute: EcouteTour = {}): Promise<TourDto> {
  const chemin = `/api/parties/${id}/tours/stream`
  const entetes: Record<string, string> = {
    Accept: 'text/event-stream, application/json',
    'Content-Type': 'application/json',
  }
  const session = lireSession()
  if (session) entetes.Authorization = `Bearer ${session.jeton}`

  let reponse: Response
  try {
    reponse = await fetch(URL_API + chemin, {
      method: 'POST',
      headers: entetes,
      body: JSON.stringify(dto),
      signal: AbortSignal.timeout(DELAI_FLUX_MS),
    })
  } catch {
    throw new ErreurApi('Le serveur ne répond pas : le back est-il lancé ?', 0)
  }
  if (reponse.status === 401) {
    surNonAutorise?.()
    throw new ErreurApi('Ta session a expiré, reconnecte-toi.', 401)
  }
  if (!reponse.ok || !reponse.body) {
    const erreur = await reponse.json().catch(() => null)
    throw new ErreurApi(erreur?.detail ?? MESSAGES_PAR_DEFAUT[reponse.status] ?? `Erreur ${reponse.status}`, reponse.status)
  }

  const lecteur = reponse.body.pipeThrough(new TextDecoderStream()).getReader()
  let tampon = ''
  try {
    for (;;) {
      const { value, done } = await lecteur.read()
      if (done) break
      tampon += value
      // Un événement SSE se termine par une ligne vide
      let fin = tampon.search(/\r?\n\r?\n/)
      while (fin !== -1) {
        const bloc = tampon.slice(0, fin)
        tampon = tampon.slice(fin).replace(/^\r?\n\r?\n/, '')
        const { nom, donnees } = lireEvenement(bloc)
        if (nom === 'jet') ecoute.onJet?.(donnees as JetDto)
        else if (nom === 'morceau') ecoute.onMorceau?.((donnees as { texte: string }).texte)
        else if (nom === 'tour') return donnees as TourDto
        else if (nom === 'erreur') throw new ErreurApi((donnees as { message: string }).message, 503)
        fin = tampon.search(/\r?\n\r?\n/)
      }
    }
  } catch (e) {
    if (e instanceof ErreurApi) throw e
    if (e instanceof DOMException && e.name === 'TimeoutError') {
      throw new ErreurApi('Le maître du jeu met trop de temps à répondre. Réessaie dans un instant.', 504)
    }
    throw new ErreurApi('La connexion avec le serveur a été coupée.', 0)
  }
  throw new ErreurApi('La réponse du maître du jeu a été coupée. Recharge la partie.', 0)
}

function lireEvenement(bloc: string): { nom: string; donnees: unknown } {
  let nom = 'message'
  const lignes: string[] = []
  for (const ligne of bloc.split(/\r?\n/)) {
    if (ligne.startsWith('event:')) nom = ligne.slice(6).trim()
    else if (ligne.startsWith('data:')) lignes.push(ligne.slice(5).replace(/^ /, ''))
  }
  return { nom, donnees: lignes.length ? JSON.parse(lignes.join('\n')) : null }
}

export const apiHttp = {
  inscrire: (dto: InscriptionDto) => requete<JoueurDto>('POST', '/api/auth/inscription', dto),

  connecter: (dto: ConnexionDto) => requete<JetonDto>('POST', '/api/auth/connexion', dto),

  listerParties: () => requete<PartieResumeDto[]>('GET', '/api/parties'),

  /** Le MJ lit l'histoire et pose 0 à 3 questions sur ce qui manque */
  questionsCreation: (dto: CreationDto) =>
    requete<QuestionsCreationDto>('POST', '/api/parties/questions', dto, DELAI_IA_MS),

  /** Le MJ invente un survivant complet (nom, histoire, caractéristiques cohérentes) */
  survivantAleatoire: () => requete<SurvivantAleatoireDto>('POST', '/api/parties/aleatoire', {}, DELAI_IA_MS),

  apercuSurvivant: (dto: CreationDto) =>
    requete<SurvivantGenere>('POST', '/api/parties/apercu', dto, DELAI_IA_MS),

  creerPartie: (dto: CreationDto) => requete<PartieDto>('POST', '/api/parties', dto, DELAI_IA_MS),

  recupererPartie: (id: number) => requete<PartieDto>('GET', `/api/parties/${id}`),

  jouerTour: (id: number, dto: ActionDto) =>
    requete<TourDto>('POST', `/api/parties/${id}/tours`, dto, DELAI_IA_MS),

  /** Même chose en streaming : le récit s'affiche pendant que le MJ l'écrit */
  jouerTourEnFlux,

  abandonnerPartie: (id: number) => requete<void>('POST', `/api/parties/${id}/abandon`),
}

/** Forme commune au vrai client et aux bouchons */
export type ApiJeu = typeof apiHttp
