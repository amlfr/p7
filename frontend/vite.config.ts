import react from '@vitejs/plugin-react'
import { defineConfig } from 'vite'

// Backend Spring Boot ciblé par le proxy de développement (surcharge possible via BACKEND_URL)
const backend = process.env.BACKEND_URL ?? 'http://localhost:8080'

// https://vite.dev/config/
export default defineConfig({
  plugins: [react()],
  server: {
    port: 5173,
    proxy: {
      '/api': backend,
      '/ws': { target: backend, ws: true },
    },
  },
})
