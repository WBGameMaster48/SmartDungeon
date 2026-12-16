import react from '@vitejs/plugin-react'
import { defineConfig } from 'vite'

// https://vite.dev/config/
export default defineConfig({
  plugins: [react()],
  server: {
    // Les appels /api/... partent vers le backend Spring Boot (pas de souci de CORS)
    proxy: {
      '/api': 'http://localhost:8080',
    },
  },
})
