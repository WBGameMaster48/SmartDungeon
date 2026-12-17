// Types du contrat d'API (voir CONTRAT_API.md à la racine du front).
// Mêmes noms de champs que les records Java du package com.smartdungeon.dto.
// Les enums Java arrivent en JSON sous forme de chaînes : on les décrit avec des unions.

export type Caracteristique = 'FORCE' | 'AGILITE' | 'PERCEPTION' | 'SANG_FROID'
export type StatutPartie = 'EN_COURS' | 'VICTOIRE' | 'MORT' | 'ABANDONNEE'
export type StatutArc = 'VERROUILLE' | 'EN_COURS' | 'TERMINE'
export type Etat = 'BLESSE' | 'AFFAME' | 'INFECTE' | 'EPUISE'
export type Resultat = 'ECHEC_CRITIQUE' | 'ECHEC' | 'REUSSITE' | 'REUSSITE_CRITIQUE'

export type Caracteristiques = Record<Caracteristique, number>

// ---------- Authentification ----------

/** POST /api/auth/inscription */
export interface InscriptionDto {
  pseudo: string
  email: string
  motDePasse: string
}

/** Réponse de l'inscription */
export interface JoueurDto {
  id: number
  pseudo: string
  email: string
}

/** POST /api/auth/connexion : identifiant = pseudo ou e-mail */
export interface ConnexionDto {
  identifiant: string
  motDePasse: string
}

/** Réponse de la connexion : le jeton part ensuite dans l'en-tête Authorization */
export interface JetonDto {
  jeton: string
  pseudo: string
}

// ---------- Parties ----------

export interface ObjectifDto {
  ordre: number
  libelle: string
  atteint: boolean
}

export interface ArcDto {
  ordre: number
  titre: string
  statut: StatutArc
  /** Rempli quand l'arc est TERMINE : le texte du retournement */
  retournement: string | null
  objectifs: ObjectifDto[]
}

export interface ObjetDto {
  nom: string
  description: string | null
  quantite: number
}

export interface SurvivantDto {
  nom: string
  histoire: string
  pv: number
  pvMax: number
  /** La valeur est directement le modificateur (+2, 0, -1…) */
  caracteristiques: Caracteristiques
  etats: Etat[]
  inventaire: ObjetDto[]
}

export interface JetDto {
  caracteristique: Caracteristique
  de: number
  modificateur: number
  seuil: number
  total: number
  reussi: boolean
  resultat: Resultat
}

/** Un tour de l'historique (tour 0 = situation de départ, sans action ni jet) */
export interface TourHistoriqueDto {
  numero: number
  actionJoueur: string | null
  jet: JetDto | null
  narration: string
  situation: string
}

/** Carte de l'écran Mes parties : GET /api/parties */
export interface PartieResumeDto {
  id: number
  nomSurvivant: string
  lieuActuel: string
  numeroTour: number
  statut: StatutPartie
  pv: number
  pvMax: number
  /** Arc en cours, ou dernier arc atteint pour une partie terminée */
  arc: { ordre: number; titre: string; objectifsAtteints: number; objectifsTotal: number } | null
  /** Dernier récit du MJ, affiché en résumé sur les parties terminées */
  derniereNarration: string | null
  dateDerniereAction: string
}

/** POST /api/parties/questions, /api/parties/apercu et /api/parties */
export interface CreationDto {
  nom: string
  histoire: string
  /** Réponses aux questions du MJ (création guidée), à glisser dans le prompt */
  reponses?: ReponseCreationDto[]
  /** Survivant vu dans l'aperçu : le back le réutilise au lieu d'en régénérer un autre */
  survivant?: SurvivantGenere
}

/** Réponse de l'aperçu (record SurvivantGenere côté Java), rien n'est sauvegardé */
export interface SurvivantGenere {
  caracteristiques: Caracteristiques
  /** Raison courte de chaque valeur, tirée de l'histoire (ex. AGILITE : « réflexes des urgences ») */
  justifications?: Partial<Record<Caracteristique, string>>
  /** Métier ou rôle d'avant la chute (« Infirmière ») */
  metier?: string | null
  inventaire: string[]
  queteFinale: string
}

// ---------- Création guidée ----------

/** Une question du MJ pour compléter l'histoire */
export interface QuestionCreationDto {
  /** Repère stable : METIER, BUT, FORCE_FAIBLESSE, EQUIPEMENT… */
  id: string
  question: string
  /** 2 ou 3 réponses possibles, cliquables (le joueur peut aussi écrire la sienne) */
  suggestions: string[]
}

/** Réponse de POST /api/parties/questions : complet = rien ne manque, on passe à l'aperçu */
export interface QuestionsCreationDto {
  complet: boolean
  questions: QuestionCreationDto[]
}

export interface ReponseCreationDto {
  question: string
  reponse: string
}

/** Réponse de POST /api/parties/aleatoire : un survivant complet inventé par le MJ */
export interface SurvivantAleatoireDto {
  nom: string
  histoire: string
  survivant: SurvivantGenere
}

/** État complet d'une partie : GET /api/parties/{id} et réponse 201 de POST /api/parties */
export interface PartieDto {
  id: number
  statut: StatutPartie
  lieuActuel: string
  numeroTour: number
  queteFinale: string
  survivant: SurvivantDto
  arcs: ArcDto[]
  /** Du plus ancien au plus récent ; le dernier donne la narration et la situation affichées */
  tours: TourHistoriqueDto[]
  /** Idées d'actions proposées par le MJ (facultatif) */
  choix?: string[]
}

/** POST /api/parties/{id}/tours */
export interface ActionDto {
  texte: string
}

/** Réponse d'un tour joué */
export interface TourDto {
  numero: number
  actionJoueur: string
  narration: string
  situation: string
  jet: JetDto | null
  survivant: SurvivantDto
  arcs: ArcDto[]
  statut: StatutPartie
  choix?: string[]
  /** Lieu à la fin du tour (le MJ peut faire changer de lieu) */
  lieuActuel?: string
}
