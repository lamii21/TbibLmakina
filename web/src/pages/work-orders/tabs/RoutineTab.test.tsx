import { screen, waitFor } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import i18n from '@/i18n'
import type { WorkOrderDetail, WorkOrderTask } from '@/lib/types'
import { workOrder } from '@/test/fixtures'
import { TECHNICIAN_PERMISSIONS, fakeUser, jsonResponse, renderWithProviders } from '@/test/utils'
import { RoutineTab } from './RoutineTab'

const task = (overrides: Partial<WorkOrderTask>): WorkOrderTask => ({
  id: 't1', position: 1, type: 'CHECK', label: 'Vérifier les fuites', unit: null, minValue: null, maxValue: null,
  measuredValue: null, outOfRange: false, done: false, doneBy: null, doneAt: null, comment: null, photo: null,
  workRequest: null, version: 0, ...overrides,
})

const detail = (status: WorkOrderDetail['summary']['status']) =>
  ({ summary: workOrder({ type: 'PREVENTIVE', status }), tasks: { total: 2, done: 0, outOfRange: 0 } }) as WorkOrderDetail

describe('RoutineTab (EF-23)', () => {
  beforeEach(async () => {
    await i18n.changeLanguage('fr')
  })
  afterEach(() => vi.unstubAllGlobals())

  it('enregistre une mesure, la signale en rouge hors seuil et propose une DI', async () => {
    const measure = task({ id: 't2', position: 2, type: 'MEASURE', label: 'Pression', unit: 'bar', minValue: 6, maxValue: 8 })
    const fetchMock = vi.fn((input: RequestInfo | URL, init?: RequestInit) => {
      const url = String(input)
      if (url === '/api/work-orders/wo1/tasks') return Promise.resolve(jsonResponse([task({}), measure]))
      if (url === '/api/work-orders/wo1/tasks/t2' && init?.method === 'PUT') {
        return Promise.resolve(jsonResponse({ ...measure, measuredValue: 9.5, outOfRange: true, done: true, version: 1 }))
      }
      return Promise.resolve(jsonResponse({}, 404))
    })
    vi.stubGlobal('fetch', fetchMock)
    renderWithProviders(<RoutineTab detail={detail('IN_PROGRESS')} rights={{ manage: false, execute: true }} />, {
      user: fakeUser(['TECHNICIAN'], TECHNICIAN_PERMISSIONS),
    })

    const input = await screen.findByRole('textbox', { name: 'Pression' })
    await userEvent.type(input, '9,5')
    await userEvent.click(screen.getByRole('button', { name: 'Enregistrer' }))

    expect(await screen.findByRole('status')).toHaveTextContent('Hors seuil')
    const put = fetchMock.mock.calls.find(([, init]) => init?.method === 'PUT')!
    expect(JSON.parse(String(put[1]!.body))).toEqual({ comment: null, measuredValue: 9.5, version: 0 })
    expect(screen.getByRole('textbox', { name: 'Pression' })).toHaveAttribute('aria-invalid', 'true')
    expect(screen.getAllByRole('button', { name: 'Créer une DI' }).length).toBeGreaterThan(0)
  })

  it("reste en lecture seule tant que l'OT n'est pas en cours", async () => {
    vi.stubGlobal('fetch', vi.fn(() => Promise.resolve(jsonResponse([task({})]))))
    renderWithProviders(<RoutineTab detail={detail('PLANNED')} rights={{ manage: false, execute: true }} />, {
      user: fakeUser(['TECHNICIAN'], TECHNICIAN_PERMISSIONS),
    })

    await waitFor(() => expect(screen.getByRole('checkbox', { name: 'Vérifier les fuites' })).toBeDisabled())
    expect(screen.getByText(/La gamme se remplit quand l'OT est en cours/)).toBeInTheDocument()
  })
})
