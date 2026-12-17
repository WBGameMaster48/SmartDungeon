import { createContext, useContext } from 'react'
import type { InscriptionDto } from '../types/api'

export interface AuthValeur {
  /** Pseudo du joueur connecté, null si personne n'est connecté */
  pseudo: string | null
  estConnecte: boolean
  connecter: (identifiant: string, motDePasse: string) => Promise<void>
  /** Crée le compte puis connecte directement le joueur */
  inscrire: (dto: InscriptionDto) => Promise<void>
  deconnecter: () => void
}

export const AuthContext = createContext<AuthValeur | null>(null)

export function useAuth(): AuthValeur {
  const valeur = useContext(AuthContext)
  if (!valeur) throw new Error('useAuth doit être utilisé à l’intérieur de <AuthProvider>')
  return valeur
}
