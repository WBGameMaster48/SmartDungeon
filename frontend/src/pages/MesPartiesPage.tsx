import { useEffect, useState } from 'react'
import { Link } from 'react-router'
import CartePartie from '../components/CartePartie'
import { IconePlus } from '../components/Icones'
import { api, messageErreur } from '../services/api'
import type { PartieResumeDto } from '../types/api'
import './MesPartiesPage.css'

export default function MesPartiesPage() {
  const [parties, setParties] = useState<PartieResumeDto[] | null>(null)
  const [erreur, setErreur] = useState<string | null>(null)
  const [essai, setEssai] = useState(0) // +1 pour relancer le chargement

  useEffect(() => {
    let annule = false // évite de mettre à jour l'écran si on a déjà quitté la page
    api
      .listerParties()
      .then((liste) => {
        if (!annule) setParties(liste)
      })
      .catch((e) => {
        if (!annule) setErreur(messageErreur(e))
      })
    return () => {
      annule = true
    }
  }, [essai])

  function reessayer() {
    setErreur(null)
    setParties(null)
    setEssai((n) => n + 1)
  }

  async function abandonner(id: number) {
    try {
      await api.abandonnerPartie(id)
      setParties((liste) => liste?.map((p) => (p.id === id ? { ...p, statut: 'ABANDONNEE' } : p)) ?? null)
    } catch (e) {
      setErreur(messageErreur(e))
    }
  }

  const nbEnCours = parties?.filter((p) => p.statut === 'EN_COURS').length ?? 0

  return (
    <main className="mes-parties">
      <header className="mes-parties-entete">
        <div>
          <h1>Mes parties</h1>
          {parties && (
            <p>
              {parties.length} partie{parties.length > 1 ? 's' : ''} · {nbEnCours} en cours
            </p>
          )}
        </div>
        <Link to="/nouvelle-partie" className="bouton">
          <IconePlus />Nouvelle partie
        </Link>
      </header>

      {erreur && (
        <div className="message-erreur mes-parties-erreur" role="alert">
          <span>{erreur}</span>
          <button type="button" className="bouton bouton-secondaire" onClick={reessayer}>Réessayer</button>
        </div>
      )}

      {!parties && !erreur && (
        <div className="mes-parties-grille" aria-busy="true" aria-label="Chargement des parties">
          {[1, 2, 3].map((n) => <div key={n} className="carte-fantome panneau" />)}
        </div>
      )}

      {parties && parties.length === 0 && (
        <section className="mes-parties-vide panneau">
          <h2>Aucune partie pour l’instant</h2>
          <p>Crée ton premier survivant : le maître du jeu s’occupe du reste.</p>
          <Link to="/nouvelle-partie" className="bouton">Commencer une partie</Link>
        </section>
      )}

      {parties && parties.length > 0 && (
        <div className="mes-parties-grille">
          {parties.map((partie) => (
            <CartePartie key={partie.id} partie={partie} onAbandonner={abandonner} />
          ))}
        </div>
      )}
    </main>
  )
}
