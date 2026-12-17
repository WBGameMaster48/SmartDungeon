import { useState, type FormEvent, type KeyboardEvent } from 'react'

interface ZoneActionProps {
  /** Envoie l'action ; renvoie vrai si le tour a été joué (la zone se vide alors) */
  onAgir: (texte: string) => Promise<boolean>
  enAttente: boolean
  secondes: number
  choix?: string[]
  erreur: string | null
}

/** Zone de saisie de l'action, avec les idées facultatives du MJ */
export default function ZoneAction({ onAgir, enAttente, secondes, choix, erreur }: ZoneActionProps) {
  const [texte, setTexte] = useState('')

  async function envoyer(e?: FormEvent<HTMLFormElement>) {
    e?.preventDefault()
    const action = texte.trim()
    if (!action || enAttente) return
    if (await onAgir(action)) setTexte('')
  }

  // Ctrl + Entrée (ou Cmd + Entrée sur Mac) envoie l'action
  function raccourci(e: KeyboardEvent<HTMLTextAreaElement>) {
    if (e.key === 'Enter' && (e.ctrlKey || e.metaKey)) {
      e.preventDefault()
      void envoyer()
    }
  }

  return (
    <form className="panneau zone-action" onSubmit={envoyer}>
      <label htmlFor="action" className="etiquette">Ton action</label>
      <textarea
        id="action"
        rows={4}
        maxLength={1000}
        placeholder="Décris précisément ce que tu fais…"
        value={texte}
        onChange={(e) => setTexte(e.target.value)}
        onKeyDown={raccourci}
        disabled={enAttente}
      />

      {choix && choix.length > 0 && (
        <>
          <p className="zone-action-aide">Idées du MJ (facultatif)</p>
          <div className="zone-action-choix">
            {choix.map((idee) => (
              <button key={idee} type="button" onClick={() => setTexte(idee)} disabled={enAttente}>
                {idee}
              </button>
            ))}
          </div>
        </>
      )}

      {erreur && <p className="message-erreur" role="alert">{erreur}</p>}

      <button type="submit" className="bouton" disabled={enAttente || !texte.trim()}>
        {enAttente ? (
          <>Le MJ réfléchit… <span className="mono">{secondes} s</span></>
        ) : (
          'Agir'
        )}
      </button>
      <p className="zone-action-aide">Ctrl + Entrée pour envoyer · la réponse peut prendre jusqu’à 30 s</p>
    </form>
  )
}
