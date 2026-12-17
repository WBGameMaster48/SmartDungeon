// Icônes des maquettes (traits 24×24, couleur héritée du texte)
import type { SVGProps } from 'react'

function Icone(props: SVGProps<SVGSVGElement>) {
  return (
    <svg width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="1.8"
      strokeLinecap="round" strokeLinejoin="round" aria-hidden="true" {...props} />
  )
}

export const IconeRecit = () => <Icone><path d="M5 4h11l3 3v13H5z" /><path d="M9 10h7M9 14h7" /></Icone>
export const IconeParties = () => <Icone><rect x="4" y="4" width="16" height="16" rx="2" /><path d="M8 4v6h8V4" /></Icone>
export const IconePlus = () => <Icone strokeWidth="2.2"><path d="M12 5v14M5 12h14" /></Icone>
export const IconeQuitter = () => <Icone><path d="M14 4h5v16h-5" /><path d="M10 8l-4 4 4 4M6 12h10" /></Icone>
export const IconeDe = () => <Icone strokeWidth="1.6"><path d="M12 2l8.5 5v10L12 22l-8.5-5V7z" /><path d="M12 2v20M3.5 7l17 10M20.5 7l-17 10" /></Icone>
export const IconeSac = () => <Icone><path d="M6 8h12l-1 13H7z" /><path d="M9 8a3 3 0 0 1 6 0" /></Icone>
export const IconeRetour = () => <Icone><path d="M15 6l-6 6 6 6" /></Icone>
