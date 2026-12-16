import { useEffect, useRef, useState, type FormEvent } from 'react'
import type { EntreeJournal } from '../types'

interface SceneProps {
  journal: EntreeJournal[]
  chargement: boolean
  onAction: (action: string) => void
}

const LIBELLES: Record<EntreeJournal['auteur'], string> = {
  mj: 'Maître du jeu',
  joueur: 'Vous',
  de: 'Jet de dé',
  erreur: 'Erreur',
}

export default function Scene({ journal, chargement, onAction }: SceneProps) {
  const [action, setAction] = useState('')
  const finJournal = useRef<HTMLDivElement>(null)

  // Fait défiler le journal jusqu'au dernier message
  useEffect(() => {
    finJournal.current?.scrollIntoView({ behavior: 'smooth' })
  }, [journal, chargement])

  function envoyer(e: FormEvent) {
    e.preventDefault()
    const texte = action.trim()
    if (!texte || chargement) return
    onAction(texte)
    setAction('')
  }

  return (
    <section className="scene panneau">
      <h2 className="titre-panneau">La scène</h2>

      <div className="journal">
        {journal.map((entree) => (
          <article key={entree.id} className={`entree entree-${entree.auteur}`}>
            <span className="entree-auteur">{LIBELLES[entree.auteur]}</span>
            <p>{entree.texte}</p>
          </article>
        ))}
        {chargement && <p className="mj-reflechit">Le maître du jeu réfléchit…</p>}
        <div ref={finJournal} />
      </div>

      <form className="formulaire-action" onSubmit={envoyer}>
        <input
          type="text"
          value={action}
          onChange={(e) => setAction(e.target.value)}
          placeholder="Que faites-vous ?"
          maxLength={1000}
          disabled={chargement}
          aria-label="Votre action"
        />
        <button type="submit" disabled={chargement || !action.trim()}>
          Agir
        </button>
      </form>
    </section>
  )
}
