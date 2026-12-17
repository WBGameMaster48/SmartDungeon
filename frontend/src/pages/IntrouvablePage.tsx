import { Link } from 'react-router'

export default function IntrouvablePage() {
  return (
    <main style={{ minHeight: '100vh', display: 'grid', placeItems: 'center', padding: 32, textAlign: 'center' }}>
      <div style={{ display: 'flex', flexDirection: 'column', gap: 16, alignItems: 'center' }}>
        <span className="etiquette">Erreur 404</span>
        <h1 style={{ fontSize: 34, fontWeight: 600 }}>Plus aucun signal ici.</h1>
        <p style={{ color: 'var(--texte-doux)' }}>Cette page n’existe pas, ou elle a été emportée avec le reste.</p>
        <Link to="/parties" className="bouton">Retour à mes parties</Link>
      </div>
    </main>
  )
}
