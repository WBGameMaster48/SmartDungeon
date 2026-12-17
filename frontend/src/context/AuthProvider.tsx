import { useCallback, useEffect, useMemo, useState, type ReactNode } from 'react'
import { api, definirSurNonAutorise } from '../services/api'
import { effacerSession, enregistrerSession, lireSession, type Session } from '../services/jeton'
import type { InscriptionDto } from '../types/api'
import { AuthContext, type AuthValeur } from './AuthContext'

export default function AuthProvider({ children }: { children: ReactNode }) {
  // La session est relue depuis le navigateur : on reste connecté après un rechargement
  const [session, setSession] = useState<Session | null>(() => lireSession())

  const connecter = useCallback(async (identifiant: string, motDePasse: string) => {
    const { jeton, pseudo } = await api.connecter({ identifiant, motDePasse })
    const nouvelle = { jeton, pseudo }
    enregistrerSession(nouvelle)
    setSession(nouvelle)
  }, [])

  const inscrire = useCallback(
    async (dto: InscriptionDto) => {
      await api.inscrire(dto)
      await connecter(dto.pseudo, dto.motDePasse)
    },
    [connecter],
  )

  const deconnecter = useCallback(() => {
    effacerSession()
    setSession(null)
  }, [])

  // Une réponse 401 du back (jeton expiré) déconnecte le joueur : RouteProtegee le renvoie vers /connexion
  useEffect(() => {
    definirSurNonAutorise(deconnecter)
    return () => definirSurNonAutorise(null)
  }, [deconnecter])

  const valeur = useMemo<AuthValeur>(
    () => ({ pseudo: session?.pseudo ?? null, estConnecte: session !== null, connecter, inscrire, deconnecter }),
    [session, connecter, inscrire, deconnecter],
  )

  return <AuthContext value={valeur}>{children}</AuthContext>
}
