import { screen } from '@testing-library/react'
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import i18n from '@/i18n'
import { TECHNICIAN_PERMISSIONS, fakeUser, jsonResponse, renderWithProviders } from '@/test/utils'
import { App } from './App'

describe('App : pages chargées à la demande (code splitting par route)', () => {
  beforeEach(async () => {
    await i18n.changeLanguage('fr')
    vi.stubGlobal('fetch', vi.fn(() => Promise.resolve(jsonResponse({ content: [], page: 0, size: 20, totalElements: 0, totalPages: 0 }))))
  })
  afterEach(() => vi.unstubAllGlobals())

  it('affiche la page de connexion après le chargement de son morceau', async () => {
    renderWithProviders(<App />, { route: '/login' })
    expect(await screen.findByRole('button', { name: 'Se connecter' })).toBeInTheDocument()
  })

  it('ouvre le portail opérateur hors du back-office (connexion matricule + PIN)', async () => {
    renderWithProviders(<App />, { route: '/portal' })
    expect(await screen.findByRole('heading', { name: 'Signaler une panne' })).toBeInTheDocument()
    // Le menu du back-office n'est pas chargé sur le portail.
    expect(screen.queryByRole('link', { name: 'Ordres de travail' })).not.toBeInTheDocument()
  })

  it('charge le layout puis la page demandée dans le back-office', async () => {
    renderWithProviders(<App />, { route: '/stock', user: fakeUser(['TECHNICIAN'], TECHNICIAN_PERMISSIONS) })
    expect(await screen.findByRole('heading', { name: 'Pièces détachées', level: 1 })).toBeInTheDocument()
    expect(screen.getByRole('link', { name: 'Ordres de travail' })).toBeInTheDocument()
  })
})
