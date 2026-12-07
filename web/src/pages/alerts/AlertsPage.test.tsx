import { screen, waitFor } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import i18n from '@/i18n'
import type { Alert } from '@/lib/types'
import { MANAGER_PERMISSIONS, TECHNICIAN_PERMISSIONS, fakeUser, jsonResponse, renderWithProviders } from '@/test/utils'
import { AlertsPage } from './AlertsPage'

const alert: Alert = {
  id: 'al1', equipment: { id: 'e1', code: 'CAS-PRS-01', name: 'Presse 1', siteId: 's1' },
  meter: { id: 'm1', name: 'Température', unit: '°C' }, type: 'THRESHOLD_HIGH', status: 'NEW', threshold: 60,
  triggerValue: 61.2, peakValue: 64.8, lastValue: 63, raisedAt: '2026-12-07T08:00:00Z', lastValueAt: '2026-12-07T08:05:00Z',
  acknowledgedBy: null, acknowledgedAt: null, resolvedAt: null, workRequest: null, version: 0,
}
const page = (content: unknown[]) => ({ content, page: 0, size: 20, totalElements: content.length, totalPages: 1, sort: [] })

describe('AlertsPage (EI-15, ADR 0011)', () => {
  beforeEach(async () => {
    await i18n.changeLanguage('fr')
  })
  afterEach(() => vi.unstubAllGlobals())

  it('liste les alertes à traiter, les prend en compte et crée une DI depuis une alerte', async () => {
    const fetchMock = vi.fn((input: RequestInfo | URL, init?: RequestInit) => {
      const url = String(input)
      if (url.startsWith('/api/alerts?')) return Promise.resolve(jsonResponse(page([alert])))
      if (url === '/api/alerts/al1/acknowledge') return Promise.resolve(jsonResponse({ ...alert, status: 'ACKNOWLEDGED' }))
      if (url === '/api/alerts/al1/work-request' && init?.method === 'POST') {
        return Promise.resolve(jsonResponse({ id: 'wr9', number: 'DI-2026-000009' }, 201))
      }
      return Promise.resolve(jsonResponse({}, 404))
    })
    vi.stubGlobal('fetch', fetchMock)
    renderWithProviders(<AlertsPage />, { user: fakeUser(['MAINTENANCE_MANAGER'], MANAGER_PERMISSIONS) })

    expect(await screen.findByText('CAS-PRS-01')).toBeInTheDocument()
    const listUrl = decodeURIComponent(String(fetchMock.mock.calls[0]![0]))
    expect(new URLSearchParams(listUrl.split('?')[1]).get('status')).toBe('NEW,ACKNOWLEDGED')

    await userEvent.click(screen.getByRole('button', { name: 'Prendre en compte' }))
    await waitFor(() => expect(fetchMock.mock.calls.some(([u]) => String(u) === '/api/alerts/al1/acknowledge')).toBe(true))

    await userEvent.click(screen.getByRole('button', { name: 'Créer une DI' }))
    await userEvent.click(screen.getByRole('checkbox', { name: "La machine est à l'arrêt" }))
    await userEvent.click(screen.getByRole('button', { name: 'Créer la demande' }))
    await waitFor(() => {
      const post = fetchMock.mock.calls.find(([u]) => String(u) === '/api/alerts/al1/work-request')
      expect(post).toBeDefined()
      expect(JSON.parse(String(post![1]!.body))).toMatchObject({ urgency: 'HIGH', equipmentStopped: true, description: null })
    })
  })

  it("ne propose pas la prise en compte au technicien (droit WORK_REQUEST_VALIDATE)", async () => {
    vi.stubGlobal('fetch', vi.fn(() => Promise.resolve(jsonResponse(page([alert])))))
    renderWithProviders(<AlertsPage />, { user: fakeUser(['TECHNICIAN'], TECHNICIAN_PERMISSIONS) })

    expect(await screen.findByText('CAS-PRS-01')).toBeInTheDocument()
    expect(screen.queryByRole('button', { name: 'Prendre en compte' })).not.toBeInTheDocument()
    expect(screen.getByRole('button', { name: 'Créer une DI' })).toBeInTheDocument()
  })
})
