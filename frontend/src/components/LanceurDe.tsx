import { useState } from 'react'
import { lancerDes } from '../api/client'
import type { ResultatDe } from '../types'

interface LanceurDeProps {
  dernierJet: ResultatDe | null
  onResultat: (resultat: ResultatDe) => void
  onErreur: (message: string) => void
}

const FACES = [4, 6, 8, 10, 12, 20, 100]

export default function LanceurDe({ dernierJet, onResultat, onErreur }: LanceurDeProps) {
  const [nombreDes, setNombreDes] = useState(1)
  const [nombreFaces, setNombreFaces] = useState(20)
  const [enCours, setEnCours] = useState(false)

  async function lancer() {
    setEnCours(true)
    try {
      onResultat(await lancerDes(nombreDes, nombreFaces))
    } catch (e) {
      onErreur((e as Error).message)
    } finally {
      setEnCours(false)
    }
  }

  return (
    <aside className="lanceur panneau">
      <h2 className="titre-panneau">Jet de dé</h2>

      <div className="resultat-de" aria-live="polite">
        <span className="total">{dernierJet ? dernierJet.total : '–'}</span>
        {dernierJet && (
          <span className="detail">
            {dernierJet.nombreDes}d{dernierJet.nombreFaces}
            {dernierJet.des.length > 1 && ` : ${dernierJet.des.join(' + ')}`}
          </span>
        )}
      </div>

      <div className="choix-de">
        <label>
          Dés
          <select value={nombreDes} onChange={(e) => setNombreDes(Number(e.target.value))}>
            {[1, 2, 3, 4, 5].map((n) => (
              <option key={n} value={n}>{n}</option>
            ))}
          </select>
        </label>
        <label>
          Faces
          <select value={nombreFaces} onChange={(e) => setNombreFaces(Number(e.target.value))}>
            {FACES.map((f) => (
              <option key={f} value={f}>d{f}</option>
            ))}
          </select>
        </label>
      </div>

      <button className="bouton-lancer" onClick={lancer} disabled={enCours}>
        {enCours ? '…' : `Lancer ${nombreDes}d${nombreFaces}`}
      </button>

      <p className="aide">Le résultat est joint automatiquement à votre prochaine action.</p>
    </aside>
  )
}
