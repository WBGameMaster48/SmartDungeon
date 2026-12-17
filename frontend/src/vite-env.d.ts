/// <reference types="vite/client" />

interface ImportMetaEnv {
  /** URL du back. Vide = même origine : Vite redirige /api vers localhost:8080 (voir vite.config.ts) */
  readonly VITE_API_URL?: string
  /** "true" = le front tourne sur des données factices, sans back */
  readonly VITE_MOCK?: string
}

interface ImportMeta {
  readonly env: ImportMetaEnv
}
