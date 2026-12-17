// Jeton de connexion gardé dans le navigateur (localStorage), avec le pseudo.
// Les try/catch évitent un plantage si le stockage est bloqué (navigation privée stricte…).

const CLE_JETON = 'dernier-signal.jeton'
const CLE_PSEUDO = 'dernier-signal.pseudo'

export interface Session {
  jeton: string
  pseudo: string
}

export function lireSession(): Session | null {
  try {
    const jeton = localStorage.getItem(CLE_JETON)
    const pseudo = localStorage.getItem(CLE_PSEUDO)
    return jeton && pseudo ? { jeton, pseudo } : null
  } catch {
    return null
  }
}

export function enregistrerSession(session: Session): void {
  try {
    localStorage.setItem(CLE_JETON, session.jeton)
    localStorage.setItem(CLE_PSEUDO, session.pseudo)
  } catch {
    // Pas de stockage : la session ne survivra pas à un rechargement, ce n'est pas bloquant
  }
}

export function effacerSession(): void {
  try {
    localStorage.removeItem(CLE_JETON)
    localStorage.removeItem(CLE_PSEUDO)
  } catch {
    // rien à faire
  }
}
