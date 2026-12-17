import { useCallback, useEffect, useRef, useState } from 'react'
import { Link, useParams } from 'react-router'
import BandeauRetournement from '../components/jeu/BandeauRetournement'
import CarteJet from '../components/jeu/CarteJet'
import FicheSurvivantMini from '../components/jeu/FicheSurvivantMini'
import FinDePartie from '../components/jeu/FinDePartie'
import FriseArcs from '../components/jeu/FriseArcs'
import RecitHistorique from '../components/jeu/RecitHistorique'
import SceneBanner from '../components/jeu/SceneBanner'
import ZoneAction from '../components/jeu/ZoneAction'
import { useChrono } from '../hooks/useChrono'
import { api, messageErreur } from '../services/api'
import type { ArcDto, JetDto, PartieDto, TourDto } from '../types/api'
import { LIBELLE_STATUT } from '../utils/libelles'
import './JeuPage.css'

/** Intègre la réponse d'un tour dans l'état de la partie affichée */
function appliquerTour(partie: PartieDto, tour: TourDto): PartieDto {
  return {
    ...partie,
    statut: tour.statut,
    numeroTour: tour.numero,
    lieuActuel: tour.lieuActuel ?? partie.lieuActuel,
    survivant: tour.survivant,
    arcs: tour.arcs,
    choix: tour.choix,
    tours: [
      ...partie.tours,
      { numero: tour.numero, actionJoueur: tour.actionJoueur, jet: tour.jet, narration: tour.narration, situation: tour.situation },
    ],
  }
}

export default function JeuPage() {
  const { id } = useParams()
  const partieId = Number(id)

  const [partie, setPartie] = useState<PartieDto | null>(null)
  const [erreurChargement, setErreurChargement] = useState<string | null>(null)
  const [essai, setEssai] = useState(0)

  const [enAttente, setEnAttente] = useState(false)
  const [actionEnvoyee, setActionEnvoyee] = useState<string | null>(null)
  // Pendant le tour (streaming) : le jet arrive d'abord, puis le récit morceau par morceau
  const [jetEnCours, setJetEnCours] = useState<JetDto | null>(null)
  const [recitEnCours, setRecitEnCours] = useState('')
  const [erreurTour, setErreurTour] = useState<string | null>(null)
  const [retournement, setRetournement] = useState<ArcDto | null>(null)
  const [finVisible, setFinVisible] = useState(false)
  const [historiqueOuvert, setHistoriqueOuvert] = useState(false)
  const secondes = useChrono(enAttente)
  const recitRef = useRef<HTMLElement>(null)
  const historiqueRef = useRef<HTMLElement>(null)

  // Chargement de la partie à l'ouverture de l'écran (et quand l'id change)
  useEffect(() => {
    if (!Number.isInteger(partieId)) return
    let annule = false
    api
      .recupererPartie(partieId)
      .then((p) => {
        if (annule) return
        setPartie(p)
        setHistoriqueOuvert(p.statut !== 'EN_COURS') // partie terminée : on ouvre directement le récit
      })
      .catch((e) => {
        if (!annule) setErreurChargement(messageErreur(e))
      })
    return () => {
      annule = true
    }
  }, [partieId, essai])

  async function jouer(texte: string): Promise<boolean> {
    if (!partie || enAttente) return false
    setEnAttente(true)
    setErreurTour(null)
    setActionEnvoyee(texte)
    try {
      const tour = await api.jouerTourEnFlux(partie.id, { texte }, {
        onJet: setJetEnCours,
        onMorceau: (morceau) => setRecitEnCours((r) => r + morceau),
      })
      // Un arc qui passe à TERMINE pendant ce tour = retournement à mettre en avant
      const arcTermine = tour.arcs.find(
        (a) => a.statut === 'TERMINE' && partie.arcs.find((avant) => avant.ordre === a.ordre)?.statut !== 'TERMINE',
      )
      setPartie((p) => (p ? appliquerTour(p, tour) : p))
      setRetournement(arcTermine ?? null)
      if (tour.statut === 'MORT' || tour.statut === 'VICTOIRE') setFinVisible(true)
      recitRef.current?.scrollIntoView({ behavior: 'smooth', block: 'nearest' })
      return true
    } catch (e) {
      setErreurTour(messageErreur(e))
      return false
    } finally {
      setEnAttente(false)
      setActionEnvoyee(null)
      setJetEnCours(null)
      setRecitEnCours('')
    }
  }

  const relireLeRecit = useCallback(() => {
    setFinVisible(false)
    setHistoriqueOuvert(true)
    setTimeout(() => historiqueRef.current?.scrollIntoView({ behavior: 'smooth', block: 'start' }), 50)
  }, [])

  // ---------- Chargement et erreurs ----------

  if (!Number.isInteger(partieId) || erreurChargement) {
    return (
      <main className="jeu-message">
        <p className="message-erreur" role="alert">{erreurChargement ?? 'Cette partie n’existe pas.'}</p>
        <div className="jeu-message-actions">
          {erreurChargement && (
            <button type="button" className="bouton bouton-secondaire" onClick={() => { setErreurChargement(null); setEssai((n) => n + 1) }}>
              Réessayer
            </button>
          )}
          <Link to="/parties" className="bouton">Retour à mes parties</Link>
        </div>
      </main>
    )
  }

  if (!partie) {
    return (
      <main className="jeu-message" aria-busy="true">
        <div className="jeu-fantome panneau" />
        <p className="jeu-chargement">Chargement de la partie…</p>
      </main>
    )
  }

  // ---------- Partie chargée ----------

  const dernierTour = partie.tours.at(-1)
  const enCours = partie.statut === 'EN_COURS'
  const toursPrecedents = partie.tours.length

  return (
    <div className="jeu">
      <title>{`${partie.survivant.nom} · Dernier Signal`}</title>

      <main className="jeu-principal">
        <SceneBanner lieu={partie.lieuActuel} numeroTour={partie.numeroTour} statut={partie.statut} />
        <FriseArcs arcs={partie.arcs} queteFinale={partie.queteFinale} />
        {retournement && <BandeauRetournement arc={retournement} onFermer={() => setRetournement(null)} />}

        <section className={enAttente ? 'recit recit-attente' : 'recit'} ref={recitRef} aria-live="polite" aria-label="Récit du maître du jeu">
          {dernierTour ? (
            <>
              <p className="recit-narration">{dernierTour.narration}</p>
              <p className="recit-situation">{dernierTour.situation}</p>
            </>
          ) : (
            <p className="recit-narration">Le maître du jeu n’a encore rien raconté.</p>
          )}
          {enAttente && actionEnvoyee && (
            <div className="recit-en-cours">
              <p className="recit-action">Toi : « {actionEnvoyee} »</p>
              {recitEnCours ? (
                <p className="recit-narration recit-flux">{recitEnCours}</p>
              ) : (
                <p className="recit-reflechit">
                  <span className="points-attente" aria-hidden="true"><span /><span /><span /></span>
                  Le maître du jeu réfléchit… <span className="mono">{secondes} s</span>
                </p>
              )}
            </div>
          )}
        </section>

        <section className="historique-bloc" ref={historiqueRef}>
          <button
            type="button"
            className="historique-bascule"
            aria-expanded={historiqueOuvert}
            onClick={() => setHistoriqueOuvert((o) => !o)}
          >
            {historiqueOuvert ? 'Masquer le récit' : `Relire le récit (${toursPrecedents} tour${toursPrecedents > 1 ? 's' : ''})`}
          </button>
          {historiqueOuvert && <RecitHistorique tours={partie.tours} />}
        </section>
      </main>

      <aside className="jeu-cote">
        <CarteJet
          jet={jetEnCours ?? dernierTour?.jet ?? null}
          roule={enAttente && !jetEnCours}
          debutDePartie={partie.numeroTour === 0 && !jetEnCours}
        />
        <FicheSurvivantMini survivant={partie.survivant} />
        {enCours ? (
          <ZoneAction onAgir={jouer} enAttente={enAttente} secondes={secondes} choix={partie.choix} erreur={erreurTour} />
        ) : (
          <section className={`panneau partie-terminee partie-terminee-${partie.statut}`}>
            <p className="etiquette">Partie terminée</p>
            <p className="partie-terminee-statut">{LIBELLE_STATUT[partie.statut]} · tour {partie.numeroTour}</p>
            <Link to="/parties" className="bouton bouton-secondaire bouton-bloc">Retour à mes parties</Link>
            <Link to="/nouvelle-partie" className="bouton bouton-bloc">Nouvelle partie</Link>
          </section>
        )}
      </aside>

      {finVisible && dernierTour && (
        <FinDePartie
          statut={partie.statut}
          nom={partie.survivant.nom}
          numeroTour={partie.numeroTour}
          derniereNarration={dernierTour.narration}
          onRelire={relireLeRecit}
        />
      )}
    </div>
  )
}
