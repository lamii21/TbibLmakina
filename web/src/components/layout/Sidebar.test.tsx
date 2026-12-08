import { screen } from '@testing-library/react'
import { beforeEach, describe, expect, it } from 'vitest'
import i18n from '@/i18n'
import {
  ADMIN_PERMISSIONS,
  OPERATOR_PERMISSIONS,
  STOREKEEPER_PERMISSIONS,
  TECHNICIAN_PERMISSIONS,
  fakeUser,
  renderWithProviders,
} from '@/test/utils'
import { Sidebar } from './Sidebar'

describe('Sidebar', () => {
  beforeEach(async () => {
    await i18n.changeLanguage('fr')
  })

  it("montre l'administration des utilisateurs à l'administrateur", () => {
    renderWithProviders(<Sidebar />, { user: fakeUser(['ADMIN'], ADMIN_PERMISSIONS) })

    expect(screen.getByRole('link', { name: 'Utilisateurs' })).toHaveAttribute('href', '/admin/users')
    expect(screen.getByText('Administration')).toBeInTheDocument()
  })

  it("cache l'administration au technicien mais montre ses modules", () => {
    renderWithProviders(<Sidebar />, { user: fakeUser(['TECHNICIAN'], TECHNICIAN_PERMISSIONS) })

    expect(screen.queryByText('Utilisateurs')).not.toBeInTheDocument()
    expect(screen.queryByText('Administration')).not.toBeInTheDocument()
    expect(screen.getByText('Ordres de travail')).toBeInTheDocument()
    expect(screen.getByText('Stock')).toBeInTheDocument()
  })

  it('ouvre le module Équipements à tous les rôles qui le lisent (phase 2)', () => {
    renderWithProviders(<Sidebar />, { user: fakeUser(['TECHNICIAN'], TECHNICIAN_PERMISSIONS) })

    expect(screen.getByRole('link', { name: 'Équipements' })).toHaveAttribute('href', '/equipment')
  })

  it('ouvre le préventif et les alertes (phase 4) selon la matrice des droits', () => {
    renderWithProviders(<Sidebar />, { user: fakeUser(['TECHNICIAN'], TECHNICIAN_PERMISSIONS) })

    expect(screen.getByRole('link', { name: 'Préventif' })).toHaveAttribute('href', '/preventive')
    expect(screen.getByRole('link', { name: 'Alertes' })).toHaveAttribute('href', '/alerts')
  })

  it('ouvre le module Stock (phase 5) : réceptions pour le magasinier seulement', () => {
    const { unmount } = renderWithProviders(<Sidebar />, { user: fakeUser(['STOREKEEPER'], STOREKEEPER_PERMISSIONS) })
    expect(screen.getByRole('link', { name: 'Pièces détachées' })).toHaveAttribute('href', '/stock')
    expect(screen.getByRole('link', { name: 'Réceptions' })).toHaveAttribute('href', '/stock/receipts')
    expect(screen.getByRole('link', { name: "Demandes d'achat" })).toHaveAttribute('href', '/stock/purchase-requests')
    expect(screen.getByRole('link', { name: 'Alertes de stock' })).toHaveAttribute('href', '/stock/alerts')
    unmount()

    renderWithProviders(<Sidebar />, { user: fakeUser(['TECHNICIAN'], TECHNICIAN_PERMISSIONS) })
    expect(screen.getByRole('link', { name: 'Pièces détachées' })).toBeInTheDocument()
    expect(screen.queryByRole('link', { name: 'Réceptions' })).not.toBeInTheDocument()
  })

  it("réduit le menu de l'opérateur à ses demandes d'intervention", () => {
    renderWithProviders(<Sidebar />, { user: fakeUser(['OPERATOR'], OPERATOR_PERMISSIONS) })

    expect(screen.getByText("Demandes d'intervention")).toBeInTheDocument()
    expect(screen.queryByText('Ordres de travail')).not.toBeInTheDocument()
    expect(screen.queryByText('Stock')).not.toBeInTheDocument()
    expect(screen.queryByText('Indicateurs')).not.toBeInTheDocument()
    expect(screen.queryByText('Alertes')).not.toBeInTheDocument()
  })
})
