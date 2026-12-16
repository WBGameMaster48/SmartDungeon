import { useRef, useState } from 'react'
import './App.css'
import { envoyerAction } from './api/client'
import LanceurDe from './components/LanceurDe'
import Scene from './components/Scene'
import type { Auteur, EntreeJournal, ResultatDe } from './types'

const INTRO =
  "La radio grésille une dernière fois, puis plus rien. Devant vous, la porte rouillée d'un bunker. Que faites-vous ?"

export default function App() {
  const [partieId, setPartieId] = useState(() => crypto.randomUUID())
  const [journal, setJournal] = useState<EntreeJournal[]>([{ id: 0, auteur: 'mj', texte: INTRO }])
  const [chargement, setChargement] = useState(false)
  const [dernierJet, setDernierJet] = useState<ResultatDe | null>(null)
  const [jetEnAttente, setJetEnAttente] = useState<ResultatDe | null>(null)
  const prochainId = useRef(1)

  function ajouter(auteur: Auteur, texte: string) {
    const id = prochainId.current++
    setJournal((precedent) => [...precedent, { id, auteur, texte }])
  }

  async function jouer(action: string) {
    ajouter('joueur', action)
    // Le dernier jet est envoyé avec l'action pour que le MJ en tienne compte
    const message = jetEnAttente
      ? `${action}\n[Jet de dé : ${jetEnAttente.nombreDes}d${jetEnAttente.nombreFaces} = ${jetEnAttente.total}]`
      : action
    setJetEnAttente(null)
    setChargement(true)
    try {
      const reponse = await envoyerAction(partieId, message)
      ajouter('mj', reponse.narration)
    } catch (e) {
      ajouter('erreur', (e as Error).message)
    } finally {
      setChargement(false)
    }
  }

  function nouveauJet(resultat: ResultatDe) {
    setDernierJet(resultat)
    setJetEnAttente(resultat)
    ajouter('de', `${resultat.nombreDes}d${resultat.nombreFaces} → ${resultat.total}`)
  }

  function nouvellePartie() {
    setPartieId(crypto.randomUUID())
    setJournal([{ id: 0, auteur: 'mj', texte: INTRO }])
    prochainId.current = 1
    setDernierJet(null)
    setJetEnAttente(null)
  }

  return (
    <div className="app">
      <header className="entete">
        <h1>SmartDungeon</h1>
        <button className="bouton-secondaire" onClick={nouvellePartie} disabled={chargement}>
          Nouvelle partie
        </button>
      </header>

      <main className="plateau">
        <Scene journal={journal} chargement={chargement} onAction={jouer} />
        <LanceurDe
          dernierJet={dernierJet}
          onResultat={nouveauJet}
          onErreur={(message) => ajouter('erreur', message)}
        />
      </main>
    </div>
  )
}
