import { defineConfig } from '@playwright/test'

/**
 * Captures d'écran et contrôles de rendu sur la pile Docker locale (phase 3b).
 * Pré-requis : `docker compose up -d` avec les données de démo fraîches (`scripts/demo-reset`).
 * Lancement : `npm run e2e` (E2E_BASE_URL pour viser une autre adresse que http://localhost:3000).
 */
export default defineConfig({
  testDir: './e2e',
  outputDir: './test-results',
  fullyParallel: false,
  workers: 1,
  timeout: 60_000,
  expect: { timeout: 10_000 },
  reporter: [['list']],
  use: {
    baseURL: process.env.E2E_BASE_URL ?? 'http://localhost:3000',
    browserName: 'chromium',
    trace: 'retain-on-failure',
  },
})
