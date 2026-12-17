import { useEffect, useState } from 'react'

/** Secondes écoulées tant que `actif` est vrai, remises à 0 à chaque nouveau départ : « Le MJ réfléchit… 12 s » */
export function useChrono(actif: boolean): number {
  const [secondes, setSecondes] = useState(0)
  const [actifPrecedent, setActifPrecedent] = useState(actif)

  // Remise à zéro pendant le rendu, quand `actif` change (méthode conseillée par React plutôt qu'un effet)
  if (actif !== actifPrecedent) {
    setActifPrecedent(actif)
    setSecondes(0)
  }

  useEffect(() => {
    if (!actif) return
    const debut = Date.now()
    const minuteur = setInterval(() => setSecondes(Math.floor((Date.now() - debut) / 1000)), 1000)
    return () => clearInterval(minuteur)
  }, [actif])

  return secondes
}
