import { useState, type FormEvent } from 'react'
import { Link } from 'react-router'
import AuthLayout from '../components/AuthLayout'
import { useAuth } from '../context/AuthContext'
import { messageErreur } from '../services/api'

type Champ = 'pseudo' | 'email' | 'motDePasse' | 'confirmation'
const VIDE: Record<Champ, string> = { pseudo: '', email: '', motDePasse: '', confirmation: '' }

function verifier(valeurs: Record<Champ, string>): Partial<Record<Champ, string>> {
  const erreurs: Partial<Record<Champ, string>> = {}
  if (valeurs.pseudo.trim().length < 3) erreurs.pseudo = '3 caractères minimum.'
  if (!/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(valeurs.email.trim())) erreurs.email = 'Adresse e-mail invalide.'
  if (valeurs.motDePasse.length < 8) erreurs.motDePasse = '8 caractères minimum.'
  if (valeurs.confirmation !== valeurs.motDePasse) erreurs.confirmation = 'Les deux mots de passe sont différents.'
  return erreurs
}

export default function InscriptionPage() {
  const { inscrire } = useAuth()

  const [valeurs, setValeurs] = useState(VIDE)
  const [erreursChamps, setErreursChamps] = useState<Partial<Record<Champ, string>>>({})
  const [erreur, setErreur] = useState<string | null>(null)
  const [envoiEnCours, setEnvoiEnCours] = useState(false)

  function modifier(champ: Champ, valeur: string) {
    setValeurs((precedentes) => ({ ...precedentes, [champ]: valeur }))
    // L'erreur d'un champ disparaît dès qu'on le corrige
    setErreursChamps((precedentes) => ({ ...precedentes, [champ]: undefined }))
  }

  async function creerCompte(e: FormEvent<HTMLFormElement>) {
    e.preventDefault()
    const erreurs = verifier(valeurs)
    setErreursChamps(erreurs)
    if (Object.keys(erreurs).length > 0) return

    setErreur(null)
    setEnvoiEnCours(true)
    try {
      // Compte créé puis connexion automatique : RouteInvite redirige vers Mes parties
      await inscrire({ pseudo: valeurs.pseudo.trim(), email: valeurs.email.trim(), motDePasse: valeurs.motDePasse })
    } catch (err) {
      setErreur(messageErreur(err))
      setEnvoiEnCours(false)
    }
  }

  const champ = (nom: Champ, libelle: string, type: string, autoComplete: string) => (
    <div className="champ">
      <label htmlFor={nom}>{libelle}</label>
      <input
        id={nom}
        type={type}
        autoComplete={autoComplete}
        value={valeurs[nom]}
        onChange={(e) => modifier(nom, e.target.value)}
        aria-invalid={erreursChamps[nom] ? true : undefined}
        aria-describedby={erreursChamps[nom] ? `${nom}-erreur` : undefined}
      />
      {erreursChamps[nom] && <span id={`${nom}-erreur`} className="champ-aide" style={{ color: 'var(--echec)' }}>{erreursChamps[nom]}</span>}
    </div>
  )

  return (
    <AuthLayout>
      <div className="auth-titre">
        <h2>Créer un compte</h2>
        <p>Ton compte garde toutes tes parties, même celles qui finissent mal.</p>
      </div>

      <form onSubmit={creerCompte} noValidate>
        {champ('pseudo', 'Pseudo', 'text', 'username')}
        {champ('email', 'E-mail', 'email', 'email')}
        {champ('motDePasse', 'Mot de passe', 'password', 'new-password')}
        {champ('confirmation', 'Confirme le mot de passe', 'password', 'new-password')}

        {erreur && <p className="message-erreur" role="alert">{erreur}</p>}

        <button type="submit" className="bouton bouton-bloc" disabled={envoiEnCours}>
          {envoiEnCours ? 'Création du compte…' : 'Créer mon compte'}
        </button>
      </form>

      <div className="auth-separateur">déjà inscrit</div>
      <Link to="/connexion" className="bouton bouton-secondaire bouton-bloc">Se connecter</Link>
    </AuthLayout>
  )
}
