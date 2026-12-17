// Une fonction typée par route du contrat d'API (les 8 routes du dossier de conception + 2 pour la création guidée).
import type {
  ActionDto,
  ConnexionDto,
  CreationDto,
  InscriptionDto,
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

// Délais maximum : l'IA peut mettre 10 à 30 s à répondre, parfois plus sur un petit PC
const DELAI_COURT_MS = 15_000
const DELAI_IA_MS = 120_000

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

  abandonnerPartie: (id: number) => requete<void>('POST', `/api/parties/${id}/abandon`),
}

/** Forme commune au vrai client et aux bouchons */
export type ApiJeu = typeof apiHttp
