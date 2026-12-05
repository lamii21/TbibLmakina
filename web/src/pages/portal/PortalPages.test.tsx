import { screen, waitFor } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { Route, Routes } from 'react-router-dom'
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import i18n from '@/i18n'
import { ApiError } from '@/lib/http'
import { EQUIPMENT, workRequest } from '@/test/fixtures'
import { MANAGER_PERMISSIONS, OPERATOR_PERMISSIONS, fakeUser, jsonResponse, renderWithProviders } from '@/test/utils'
import { QrPortalPage } from './PortalPages'

function renderPortal(options: Parameters<typeof renderWithProviders>[1]) {
  return renderWithProviders(
    <Routes>
      <Route path="/q/:token" element={<QrPortalPage />} />
      <Route path="/equipment/:id" element={<p>Fiche équipement</p>} />
    </Routes>,
    { route: '/q/qr-token-123', ...options },
  )
}

const operator = () => ({ ...fakeUser(['OPERATOR'], OPERATOR_PERMISSIONS), authMethod: 'PIN' as const, employeeNumber: 'OP-0001' })

async function typePin(digits: string) {
  for (const digit of digits) {
    await userEvent.click(screen.getByRole('button', { name: digit }))
  }
}

describe('Portail opérateur /q/:token', () => {
  beforeEach(async () => {
    await i18n.changeLanguage('fr')
  })
  afterEach(() => {
    vi.unstubAllGlobals()
  })

  it('demande le matricule et le PIN, puis se connecte au 4e chiffre', async () => {
    const pinLogin = vi.fn().mockResolvedValue(undefined)
    renderPortal({ auth: { pinLogin } })

    await userEvent.type(screen.getByLabelText('Matricule'), 'op-0001')
    await typePin('4739')

    expect(pinLogin).toHaveBeenCalledWith('OP-0001', '4739')
  })

  it('affiche un message clair et traduit quand la limite par adresse IP est atteinte (429)', async () => {
    const pinLogin = vi.fn().mockRejectedValue(
      new ApiError(429, 'TOO_MANY_ATTEMPTS', 'Too many', [], { retryAfterSeconds: 240 }),
    )
    renderPortal({ auth: { pinLogin } })

    await userEvent.type(screen.getByLabelText('Matricule'), 'OP-0001')
    await typePin('1111')

    expect(await screen.findByRole('alert')).toHaveTextContent("Trop d'essais, réessayez dans 4 minutes.")
    // Le PIN est effacé pour un nouvel essai.
    expect(screen.getByRole('button', { name: 'Effacer le dernier chiffre' })).toBeDisabled()
  })

  it('crée la DI en 3 écrans à partir du QR scanné', async () => {
    const fetchMock = vi.fn((input: RequestInfo | URL, init?: RequestInit) => {
      const url = String(input)
      if (url.startsWith('/api/equipment/by-qr/')) return Promise.resolve(jsonResponse(EQUIPMENT))
      if (url === '/api/work-requests' && init?.method === 'POST') {
        return Promise.resolve(jsonResponse(workRequest({ number: 'DI-2026-000043' }), 201))
      }
      return Promise.resolve(jsonResponse({}, 404))
    })
    vi.stubGlobal('fetch', fetchMock)
    renderPortal({ user: operator() })

    expect(await screen.findByText('CAS-PRS-03')).toBeInTheDocument()
    expect(screen.getByText('Étape 1 sur 3')).toBeInTheDocument()
    await userEvent.click(screen.getByRole('button', { name: /Oui, arrêtée/ }))
    expect(screen.getByRole('button', { name: 'Haute' })).toHaveAttribute('aria-pressed', 'true')
    await userEvent.click(screen.getByRole('button', { name: /Suivant/ }))

    expect(screen.getByText('Étape 2 sur 3')).toBeInTheDocument()
    await userEvent.click(screen.getByRole('button', { name: /Suivant/ }))
    expect(screen.getByText('Décrivez le problème en quelques mots.')).toBeInTheDocument()
    await userEvent.click(screen.getByRole('button', { name: '+ Fuite' }))
    await userEvent.click(screen.getByRole('button', { name: 'Il y a 15 min' }))
    await userEvent.click(screen.getByRole('button', { name: /Suivant/ }))

    expect(screen.getByText('Étape 3 sur 3')).toBeInTheDocument()
    await userEvent.click(screen.getByRole('button', { name: 'Envoyer' }))

    expect(await screen.findByRole('status')).toHaveTextContent('Demande DI-2026-000043 envoyée')
    const post = fetchMock.mock.calls.find(([url, init]) => url === '/api/work-requests' && init?.method === 'POST')!
    const body = JSON.parse(String(post[1]?.body))
    expect(body).toMatchObject({
      qrToken: 'qr-token-123', description: 'Fuite', urgency: 'HIGH', equipmentStopped: true, source: 'QR',
    })
    expect(body.id).toMatch(/^[0-9a-f]{8}-[0-9a-f]{4}-7[0-9a-f]{3}-[89ab][0-9a-f]{3}-[0-9a-f]{12}$/)
    const minutesAgo = (Date.now() - Date.parse(body.observedAt)) / 60_000
    expect(minutesAgo).toBeGreaterThan(14)
    expect(minutesAgo).toBeLessThan(16)
  })

  it("renvoie vers la fiche de l'équipement un utilisateur qui ne crée pas de DI", async () => {
    vi.stubGlobal('fetch', vi.fn(() => Promise.resolve(jsonResponse(EQUIPMENT))))
    renderPortal({ user: fakeUser(['MAINTENANCE_MANAGER'], MANAGER_PERMISSIONS) })

    await waitFor(() => expect(screen.getByText('Fiche équipement')).toBeInTheDocument())
  })

  it('s’affiche en arabe (RTL)', async () => {
    await i18n.changeLanguage('ar')
    renderPortal({})
    expect(screen.getByLabelText('الرقم الوظيفي')).toBeInTheDocument()
    expect(document.documentElement.dir).toBe('rtl')
  })
})
