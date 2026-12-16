import type { NarrationResponse, ResultatDe } from '../types'

// Appel générique : renvoie le JSON, ou lève une erreur avec le message du backend
async function post<T>(url: string, corps: unknown): Promise<T> {
  let reponse: Response
  try {
    reponse = await fetch(url, {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify(corps),
    })
  } catch {
    throw new Error('Le serveur ne répond pas : le backend est-il lancé ?')
  }
  if (!reponse.ok) {
    // Le backend renvoie un ProblemDetail : { status, title, detail }
    const erreur = await reponse.json().catch(() => null)
    throw new Error(erreur?.detail ?? `Erreur ${reponse.status}`)
  }
  return reponse.json() as Promise<T>
}

export function lancerDes(nombreDes: number, nombreFaces: number): Promise<ResultatDe> {
  return post<ResultatDe>('/api/des/lancer', { nombreDes, nombreFaces })
}

export function envoyerAction(partieId: string, action: string): Promise<NarrationResponse> {
  return post<NarrationResponse>(`/api/parties/${partieId}/actions`, { action })
}
