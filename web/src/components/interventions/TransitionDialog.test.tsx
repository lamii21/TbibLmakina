import { screen, waitFor } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import i18n from '@/i18n'
import { workOrder } from '@/test/fixtures'
import { jsonResponse, renderWithProviders } from '@/test/utils'
import { TransitionDialog } from './TransitionDialog'

describe('TransitionDialog', () => {
  beforeEach(async () => {
    await i18n.changeLanguage('fr')
  })
  afterEach(() => {
    vi.unstubAllGlobals()
  })

  it('rouvre un OT terminé avec commentaire obligatoire et « machine de nouveau à l’arrêt »', async () => {
    const fetchMock = vi.fn(() => Promise.resolve(jsonResponse({ summary: workOrder({ status: 'IN_PROGRESS' }) })))
    vi.stubGlobal('fetch', fetchMock)
    const onDone = vi.fn()
    const order = workOrder({ status: 'DONE', version: 7, allowedTransitions: ['CLOSED', 'IN_PROGRESS'] })
    renderWithProviders(
      <TransitionDialog pending={{ order, to: 'IN_PROGRESS' }} onClose={vi.fn()} onDone={onDone} />,
    )

    expect(screen.getByRole('heading', { name: 'Rouvrir OT-2026-000001' })).toBeInTheDocument()
    await userEvent.click(screen.getByRole('button', { name: 'Confirmer' }))
    expect(screen.getByText('Champ obligatoire')).toBeInTheDocument()
    expect(fetchMock).not.toHaveBeenCalled()

    await userEvent.type(screen.getByLabelText(/Commentaire/), 'Fuite revenue après 1 h')
    await userEvent.click(screen.getByRole('checkbox', { name: /de nouveau à l'arrêt/ }))
    await userEvent.click(screen.getByRole('button', { name: 'Confirmer' }))

    await waitFor(() => expect(onDone).toHaveBeenCalled())
    const [url, init] = fetchMock.mock.calls[0] as unknown as [string, RequestInit]
    expect(url).toBe('/api/work-orders/wo1/transitions')
    expect(JSON.parse(String(init.body))).toEqual({
      to: 'IN_PROGRESS', version: 7, comment: 'Fuite revenue après 1 h', machineStoppedAgain: true,
    })
  })

  it("demande l'heure de remise en marche quand un arrêt est ouvert", () => {
    const order = workOrder({ status: 'IN_PROGRESS', downtimeStart: '2026-12-05T08:00:00Z', allowedTransitions: ['DONE'] })
    renderWithProviders(<TransitionDialog pending={{ order, to: 'DONE' }} onClose={vi.fn()} onDone={vi.fn()} />)
    expect(screen.getByLabelText(/Heure de remise en marche/)).toBeInTheDocument()
    expect(screen.queryByLabelText(/Commentaire/)).not.toBeInTheDocument()
  })

  it('traduit le motif d’une précondition refusée par l’API', async () => {
    vi.stubGlobal('fetch', vi.fn(() => Promise.resolve(jsonResponse(
      { code: 'TRANSITION_PRECONDITION_FAILED', reason: 'REPORT_INCOMPLETE', detail: 'x' }, 422))))
    const order = workOrder({ status: 'IN_PROGRESS', allowedTransitions: ['DONE'] })
    renderWithProviders(<TransitionDialog pending={{ order, to: 'CLOSED' }} onClose={vi.fn()} onDone={vi.fn()} />)
    await userEvent.click(screen.getByRole('button', { name: 'Confirmer' }))
    expect(await screen.findByRole('alert')).toHaveTextContent('Complétez le rapport')
  })
})
