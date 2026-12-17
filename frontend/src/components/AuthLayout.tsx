import type { ReactNode } from 'react'
import { MODE_BOUCHONS } from '../services/api'
import { VilleEnRuine } from './Illustrations'
import './AuthLayout.css'

/** Écran partagé par Connexion et Créer un compte (maquette 1) : illustration à gauche, formulaire à droite */
export default function AuthLayout({ children }: { children: ReactNode }) {
  return (
    <div className="auth">
      <section className="auth-visuel">
        <VilleEnRuine format="portrait" />
        <div className="auth-marque">
          <div className="auth-logo">DS</div>
          <span>DERNIER SIGNAL</span>
        </div>
        <div className="auth-accroche">
          <h1>Le monde est tombé. Ton histoire, elle, s’écrit encore.</h1>
          <p>Un maître du jeu IA invente chaque situation. À toi de décrire comment tu t’en sors.</p>
        </div>
      </section>

      <section className="auth-formulaire">
        <div className="auth-contenu">
          {children}
          <p className="auth-statut mono">
            <span className={MODE_BOUCHONS ? 'pastille pastille-demo' : 'pastille'} />
            {MODE_BOUCHONS ? 'Mode démo · données factices, sans back' : 'MJ · Ollama en local'}
          </p>
        </div>
      </section>
    </div>
  )
}
