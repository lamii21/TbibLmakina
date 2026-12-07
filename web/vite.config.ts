import path from 'node:path'
import tailwindcss from '@tailwindcss/vite'
import react from '@vitejs/plugin-react'
import { defineConfig } from 'vite'
import { configDefaults } from 'vitest/config'

export default defineConfig({
  plugins: [react(), tailwindcss()],
  resolve: {
    alias: { '@': path.resolve(import.meta.dirname, './src') },
  },
  server: {
    port: 5173,
    // En développement, /api est relayé vers l'API Spring Boot locale.
    proxy: {
      '/api': { target: process.env.VITE_API_PROXY ?? 'http://localhost:8080', changeOrigin: true },
    },
  },
  test: {
    environment: 'jsdom',
    globals: true,
    setupFiles: ['./src/test/setup.ts'],
    css: false,
    // Les tests d'interaction (userEvent) dépassent 5 s quand tous les fichiers tournent en parallèle
    // sur un poste chargé (pile Docker, CI) : 15 s laissent la marge sans masquer un vrai blocage.
    testTimeout: 15_000,
    // Les specs Playwright (e2e/) visent la pile Docker : `npm run e2e`, pas Vitest.
    exclude: [...configDefaults.exclude, 'e2e/**'],
  },
})
