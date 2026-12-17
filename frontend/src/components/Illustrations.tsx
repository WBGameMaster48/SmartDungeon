// Silhouettes de ville en ruine reprises des maquettes (SVG décoratifs, ignorés par les lecteurs d'écran)
import type { StatutPartie } from '../types/api'

const accent = { fill: 'var(--accent)' }

/** Grande vue de ville : écran de connexion et bannière de la scène */
export function VilleEnRuine({ format }: { format: 'portrait' | 'bandeau' }) {
  if (format === 'portrait') {
    return (
      <svg className="illustration" viewBox="0 0 720 900" preserveAspectRatio="xMidYMax slice" aria-hidden="true">
        <rect width="720" height="900" fill="#1B1A22" />
        <circle cx="540" cy="210" r="46" fill="#34333F" />
        <polygon fill="#15141B" points="0,900 0,520 70,520 70,470 130,470 130,540 200,540 200,430 250,430 262,450 276,436 286,560 360,560 360,500 420,500 420,900" />
        <polygon fill="#15141B" points="440,900 440,480 500,480 500,430 535,446 560,425 560,520 630,520 630,470 720,470 720,900" />
        <polygon fill="#0C0C10" points="0,900 0,660 110,660 110,620 160,620 180,642 200,624 200,900" />
        <polygon fill="#0C0C10" points="180,900 180,640 330,640 346,628 362,642 560,642 560,662 640,662 640,900" />
        <polygon fill="#0C0C10" points="620,900 620,690 680,690 694,672 708,694 720,694 720,900" />
        <rect x="560" y="676" width="140" height="22" rx="2" fill="#141419" />
        <rect x="570" y="684" width="46" height="6" style={accent} />
        <rect x="622" y="684" width="18" height="6" fill="#3A3944" />
        <rect x="646" y="684" width="44" height="6" style={accent} opacity="0.45" />
        <Pluie lignes={[[40, 40], [150, 120], [260, 20], [350, 200], [440, 60], [620, 120], [680, 260], [90, 300], [400, 320], [220, 260], [580, 330]]} />
      </svg>
    )
  }
  return (
    <svg className="illustration" viewBox="0 0 900 280" preserveAspectRatio="xMidYMid slice" aria-hidden="true">
      <rect width="900" height="280" fill="#1B1A22" />
      <circle cx="730" cy="70" r="30" fill="#34333F" />
      <polygon fill="#15141B" points="0,280 0,140 50,140 50,110 100,110 100,150 160,150 160,85 205,85 215,100 228,88 235,160 300,160 300,120 345,120 345,280" />
      <polygon fill="#15141B" points="560,280 560,130 610,130 610,100 640,112 660,96 660,150 720,150 720,118 790,118 790,140 840,140 840,105 900,105 900,280" />
      <polygon fill="#0C0C10" points="0,280 0,205 80,205 80,180 120,180 136,196 150,182 150,280" />
      <polygon fill="#0C0C10" points="300,280 300,176 420,176 432,168 446,178 640,178 640,190 700,190 700,280" />
      <polygon fill="#0C0C10" points="760,280 760,200 820,200 834,186 846,206 900,206 900,280" />
      <rect x="440" y="190" width="150" height="20" rx="2" fill="#141419" />
      <rect x="452" y="197" width="46" height="6" style={accent} />
      <rect x="506" y="197" width="18" height="6" fill="#3A3944" />
      <rect x="530" y="197" width="48" height="6" style={accent} opacity="0.45" />
      <Pluie lignes={[[40, 0], [130, 20], [220, 0], [310, 30], [400, 0], [480, 40], [560, 0], [650, 20], [820, 10], [880, 50], [260, 90], [520, 100]]} />
    </svg>
  )
}

function Pluie({ lignes }: { lignes: [number, number][] }) {
  return (
    <g stroke="#2E2D38" strokeWidth="1">
      {lignes.map(([x, y]) => <line key={`${x}-${y}`} x1={x} y1={y} x2={x - 13} y2={y + 65} />)}
    </g>
  )
}

/** Petite vignette en haut des cartes de Mes parties, selon l'issue de la partie */
export function VignettePartie({ statut }: { statut: StatutPartie }) {
  return (
    <svg className="vignette" viewBox="0 0 400 120" preserveAspectRatio="xMidYMax slice" aria-hidden="true">
      <rect width="400" height="120" fill="#1B1A22" />
      {statut === 'MORT' && (
        <>
          <circle cx="80" cy="40" r="14" fill="#34333F" />
          <polygon fill="#0C0C10" points="0,120 0,96 400,96 400,120" />
          <polygon fill="#15141B" points="40,96 60,70 120,70 140,96" />
          <polygon fill="#15141B" points="160,96 180,64 260,64 290,96" />
          <polygon fill="#15141B" points="300,96 316,76 380,76 400,96" />
        </>
      )}
      {statut === 'VICTOIRE' && (
        <>
          <circle cx="200" cy="34" r="18" fill="#3E3D4A" />
          <polygon fill="#0C0C10" points="0,120 0,88 120,88 120,66 280,66 280,88 400,88 400,120" />
          <rect x="150" y="74" width="100" height="8" fill="#86D9A2" opacity="0.7" />
        </>
      )}
      {(statut === 'EN_COURS' || statut === 'ABANDONNEE') && (
        <>
          <circle cx="320" cy="36" r="16" fill="#34333F" />
          <polygon fill="#0C0C10" points="0,120 0,78 60,78 60,60 96,60 108,72 120,62 120,84 200,84 214,74 228,86 300,86 300,70 350,70 350,90 400,90 400,120" />
          <rect x="200" y="94" width="40" height="5" style={statut === 'EN_COURS' ? accent : { fill: '#3A3944' }} />
        </>
      )}
    </svg>
  )
}
