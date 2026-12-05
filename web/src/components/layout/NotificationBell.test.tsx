import { screen, waitFor } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { Route, Routes } from 'react-router-dom'
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import i18n from '@/i18n'
import { MANAGER_PERMISSIONS, fakeUser, jsonResponse, renderWithProviders } from '@/test/utils'
import { NotificationBell } from './NotificationBell'

const NOTIFICATION = {
  id: 'n1', type: 'WORK_REQUEST_CREATED', entityType: 'WorkRequest', entityId: 'wr1',
  payload: { number: 'DI-2026-000042', equipmentCode: 'CAS-PRS-03' }, createdAt: '2026-12-05T08:00:00Z', readAt: null,
}

describe('NotificationBell', () => {
  beforeEach(async () => {
    await i18n.changeLanguage('fr')
  })
  afterEach(() => {
    vi.unstubAllGlobals()
  })

  it('affiche le nombre de non lues, marque comme lue et ouvre la DI', async () => {
    const fetchMock = vi.fn((input: RequestInfo | URL) => {
      const url = String(input)
      if (url.startsWith('/api/notifications/unread-count')) return Promise.resolve(jsonResponse({ count: 1 }))
      if (url.startsWith('/api/notifications/n1/read')) return Promise.resolve(jsonResponse({ ...NOTIFICATION, readAt: 'x' }))
      if (url.startsWith('/api/notifications')) {
        return Promise.resolve(jsonResponse({ content: [NOTIFICATION], page: 0, size: 10, totalElements: 1, totalPages: 1, sort: [] }))
      }
      return Promise.resolve(jsonResponse({}, 404))
    })
    vi.stubGlobal('fetch', fetchMock)
    renderWithProviders(
      <Routes>
        <Route path="/" element={<NotificationBell />} />
        <Route path="/work-requests" element={<p>Boîte de réception</p>} />
      </Routes>,
      { user: fakeUser(['MAINTENANCE_MANAGER'], MANAGER_PERMISSIONS) },
    )

    const bell = await screen.findByRole('button', { name: 'Notifications (1 non lue)' })
    await userEvent.click(bell)
    await userEvent.click(await screen.findByRole('button', { name: /DI-2026-000042 : panne signalée sur CAS-PRS-03/ }))

    expect(await screen.findByText('Boîte de réception')).toBeInTheDocument()
    await waitFor(() =>
      expect(fetchMock.mock.calls.some(([url]) => String(url) === '/api/notifications/n1/read')).toBe(true))
  })
})
