import { useState, type FormEvent } from 'react'
import { Link } from 'react-router'
import AuthLayout from '../components/AuthLayout'
import { useAuth } from '../context/AuthContext'
import { MODE_BOUCHONS, messageErreur } from '../services/api'

export default function ConnexionPage() {
  const { connecter } = useAuth()
  const [identifiant, setIdentifiant] = useState('')
  const [motDePasse, setMotDePasse] = useState('')
  const [erreur, setErreur] = useState<string | null>(null)
  const [envoiEnCours, setEnvoiEnCours] = useState(false)

  async function seConnecter(e: FormEvent<HTMLFormElement>) {
    e.preventDefault()
    if (!identifiant.trim() || !motDePasse) {
      setErreur('Renseigne ton pseudo (ou ton e-mail) et ton mot de passe.')
      return
    }
    setErreur(null)
    setEnvoiEnCours(true)
    try {
      // Une fois connecté, RouteInvite redirige vers la page demandée (ou Mes parties)
      await connecter(identifiant.trim(), motDePasse)
    } catch (err) {
      setErreur(messageErreur(err))
      setEnvoiEnCours(false)
    }
  }

  return (
    <AuthLayout>
      <div className="auth-titre">
        <h2>Connexion</h2>
        <p>Reprends ta partie là où tu l’as laissée.</p>
      </div>

      <form onSubmit={seConnecter} noValidate>
        <div className="champ">
          <label htmlFor="identifiant">Pseudo ou e-mail</label>
          <input
            id="identifiant"
            type="text"
            autoComplete="username"
            placeholder="lea.marchand"
            value={identifiant}
            onChange={(e) => setIdentifiant(e.target.value)}
            autoFocus
          />
        </div>
        <div className="champ">
          <label htmlFor="mot-de-passe">Mot de passe</label>
          <input
            id="mot-de-passe"
            type="password"
            autoComplete="current-password"
            placeholder="••••••••"
            value={motDePasse}
            onChange={(e) => setMotDePasse(e.target.value)}
          />
        </div>

        {erreur && <p className="message-erreur" role="alert">{erreur}</p>}
        {MODE_BOUCHONS && !erreur && (
          <p className="champ-aide">Mode démo : n’importe quel pseudo et mot de passe fonctionnent.</p>
        )}

        <button type="submit" className="bouton bouton-bloc" disabled={envoiEnCours}>
          {envoiEnCours ? 'Connexion…' : 'Se connecter'}
        </button>
      </form>

      <div className="auth-separateur">pas encore de compte</div>
      <Link to="/inscription" className="bouton bouton-secondaire bouton-bloc">Créer un compte</Link>
    </AuthLayout>
  )
}
