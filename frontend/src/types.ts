// Types partagés, calqués sur les DTO du backend (com.smartdungeon.dto)

export interface ResultatDe {
  nombreDes: number
  nombreFaces: number
  des: number[]
  total: number
}

export interface NarrationResponse {
  partieId: string
  narration: string
}

export type Auteur = 'mj' | 'joueur' | 'de' | 'erreur'

export interface EntreeJournal {
  id: number
  auteur: Auteur
  texte: string
}
