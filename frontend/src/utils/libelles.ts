import type { Caracteristique, Etat, Resultat, StatutPartie } from '../types/api'

/** Ordre d'affichage des caractéristiques, avec leur nom complet et leur abréviation */
export const CARACTERISTIQUES: { cle: Caracteristique; nom: string; abrev: string }[] = [
  { cle: 'FORCE', nom: 'Force', abrev: 'FOR' },
  { cle: 'AGILITE', nom: 'Agilité', abrev: 'AGI' },
  { cle: 'PERCEPTION', nom: 'Perception', abrev: 'PER' },
  { cle: 'SANG_FROID', nom: 'Sang-froid', abrev: 'SFR' },
]

export const NOM_CARACTERISTIQUE: Record<Caracteristique, string> = {
  FORCE: 'Force',
  AGILITE: 'Agilité',
  PERCEPTION: 'Perception',
  SANG_FROID: 'Sang-froid',
}

export const ABREV_CARACTERISTIQUE: Record<Caracteristique, string> = {
  FORCE: 'FOR',
  AGILITE: 'AGI',
  PERCEPTION: 'PER',
  SANG_FROID: 'SFR',
}

export const LIBELLE_ETAT: Record<Etat, string> = {
  BLESSE: 'Blessé',
  AFFAME: 'Affamé',
  INFECTE: 'Infecté',
  EPUISE: 'Épuisé',
}

export const LIBELLE_STATUT: Record<StatutPartie, string> = {
  EN_COURS: 'En cours',
  VICTOIRE: 'Quête accomplie',
  MORT: 'Mort',
  ABANDONNEE: 'Abandonnée',
}

export const LIBELLE_RESULTAT: Record<Resultat, string> = {
  ECHEC_CRITIQUE: 'Échec critique',
  ECHEC: 'Échec',
  REUSSITE: 'Réussite',
  REUSSITE_CRITIQUE: 'Réussite critique',
}

/** +2, 0, -1 */
export function signe(n: number): string {
  return n > 0 ? `+${n}` : String(n)
}

const ROMAINS = ['I', 'II', 'III', 'IV', 'V', 'VI', 'VII', 'VIII', 'IX', 'X']
export function romain(n: number): string {
  return ROMAINS[n - 1] ?? String(n)
}

/** « il y a 25 minutes », « hier »… */
export function depuis(dateIso: string): string {
  const secondes = (new Date(dateIso).getTime() - Date.now()) / 1000
  if (Number.isNaN(secondes)) return ''
  const rtf = new Intl.RelativeTimeFormat('fr', { numeric: 'auto' })
  const unites: [Intl.RelativeTimeFormatUnit, number][] = [['day', 86400], ['hour', 3600], ['minute', 60]]
  for (const [unite, duree] of unites) {
    if (Math.abs(secondes) >= duree) return rtf.format(Math.round(secondes / duree), unite)
  }
  return 'à l’instant'
}

/** Coupe un texte trop long sur un mot entier */
export function tronquer(texte: string, max: number): string {
  if (texte.length <= max) return texte
  return texte.slice(0, texte.lastIndexOf(' ', max)) + '…'
}
