import { screen, waitFor, within } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import i18n from '@/i18n'
import type { SyncConflict } from '@/lib/types'
import { MANAGER_PERMISSIONS, fakeUser, jsonResponse, renderWithProviders } from '@/test/utils'
import { SyncConflictsPage } from './SyncConflictsPage'

const conflict = (overrides: Partial<SyncConflict>): SyncConflict => ({
  id: 'sc1', workOrderId: 'wo1', workOrderNumber: 'OT-2026-000042', equipmentCode: 'CAS-PRS-01', taskId: null,
  technician: { id: 't1', name: 'Imane Tazi' }, kind: 'FIELD', field: 'actionReport', baseValue: null,
  mobileValue: 'Joint changé, fuite résolue', serverValue: 'Vérin remplacé', payload: {}, status: 'OPEN',
  resolution: null, resolvedBy: null, resolvedAt: null, resolutionComment: null, createdAt: '2026-12-12T08:00:00Z',
  version: 3, workOrderStatus: 'IN_PROGRESS', currentValue: 'Vérin remplacé', task: null, subject: null,
  linkedAdditions: 0, ...overrides,
})
const page = (content: unknown[]) => ({ content, page: 0, size: 20, totalElements: content.length, totalPages: 1, sort: [] })
const problem = (status: number, code: string, extra: Record<string, unknown> = {}) =>
  new Response(JSON.stringify({ status, code, title: code, ...extra }), {
    status,
    headers: { 'Content-Type': 'application/problem+json' },
  })

function stub(list: SyncConflict[], resolve: (body: Record<string, unknown>) => Response) {
  const fetchMock = vi.fn((input: RequestInfo | URL, init?: RequestInit) => {
    const url = String(input)
    if (url.startsWith('/api/sync-conflicts?')) return Promise.resolve(jsonResponse(page(list)))
    if (url.startsWith('/api/failure-codes')) {
      return Promise.resolve(jsonResponse([{ id: 'fc1', type: 'CAUSE', code: 'C-USURE', labelFr: 'Usure', labelAr: 'تآكل' }]))
    }
    if (url.endsWith('/resolve') && init?.method === 'POST') {
      return Promise.resolve(resolve(JSON.parse(String(init.body))))
    }
    return Promise.resolve(jsonResponse({}, 404))
  })
  vi.stubGlobal('fetch', fetchMock)
  return fetchMock
}
const manager = () => fakeUser(['MAINTENANCE_MANAGER'], MANAGER_PERMISSIONS)
const resolveCalls = (fetchMock: ReturnType<typeof stub>) =>
  fetchMock.mock.calls.filter(([u]) => String(u).endsWith('/resolve')).map(([u, init]) => ({
    url: String(u),
    body: JSON.parse(String(init!.body)),
  }))

describe('SyncConflictsPage (ADR 0015)', () => {
  beforeEach(async () => {
    await i18n.changeLanguage('fr')
  })
  afterEach(() => vi.unstubAllGlobals())

  it('liste les conflits ouverts et tranche un champ en gardant la version du bureau', async () => {
    const fetchMock = stub([conflict({})], () => jsonResponse(conflict({ status: 'RESOLVED', resolution: 'KEEP_SERVER' })))
    renderWithProviders(<SyncConflictsPage />, { user: manager() })

    expect(await screen.findByText('OT-2026-000042')).toBeInTheDocument()
    const listUrl = String(fetchMock.mock.calls[0]![0])
    expect(new URLSearchParams(listUrl.split('?')[1]).get('status')).toBe('OPEN')

    await userEvent.click(screen.getByRole('button', { name: 'Trancher' }))
    expect(screen.getByText('Joint changé, fuite résolue')).toBeInTheDocument()
    expect(screen.getByText('(vide)')).toBeInTheDocument()
    expect(screen.getByText('Aucune donnée ne change : la valeur actuelle reste en place.')).toBeInTheDocument()
    await userEvent.click(screen.getByRole('button', { name: 'Garder la version du bureau' }))
    await waitFor(() => expect(resolveCalls(fetchMock)).toHaveLength(1))
    expect(resolveCalls(fetchMock)[0]).toEqual({
      url: '/api/sync-conflicts/sc1/resolve',
      body: { resolution: 'KEEP_SERVER', comment: null, version: 3 },
    })
  })

  it('affiche un code de panne avec son libellé et prévient si la valeur a changé depuis', async () => {
    stub([conflict({ field: 'causeCodeId', mobileValue: 'fc1', serverValue: null, currentValue: 'fc1' })], () => jsonResponse({}))
    renderWithProviders(<SyncConflictsPage />, { user: manager(), route: '/sync-conflicts?open=sc1' })

    expect(await screen.findAllByText('C-USURE')).not.toHaveLength(0)
    expect(screen.getAllByText(/Usure/).length).toBeGreaterThan(0)
    expect(screen.getByText(/La valeur a encore changé depuis le conflit/)).toBeInTheDocument()
  })

  it("exige un commentaire pour appliquer la transition du technicien et annonce les ajouts liés", async () => {
    const cancelled = conflict({
      kind: 'CANCELLED_WORK', field: null, mobileValue: 'IN_PROGRESS', serverValue: 'CANCELLED',
      workOrderStatus: 'CANCELLED', currentValue: null, linkedAdditions: 2,
      payload: { to: 'IN_PROGRESS', occurredAt: '2026-12-12T07:30:00Z' },
    })
    const fetchMock = stub([cancelled], () => jsonResponse({ ...cancelled, status: 'RESOLVED', resolution: 'TAKE_MOBILE' }))
    renderWithProviders(<SyncConflictsPage />, { user: manager(), route: '/sync-conflicts?open=sc1' })

    expect(await screen.findByText('Conserve aussi les 2 ajouts liés.', { exact: false })).toBeInTheDocument()
    await userEvent.click(screen.getByRole('button', { name: 'Appliquer la saisie du technicien' }))
    expect(screen.getByText('Un commentaire est obligatoire.')).toBeInTheDocument()
    expect(screen.getByLabelText('Commentaire')).toHaveAttribute('aria-invalid', 'true')
    expect(resolveCalls(fetchMock)).toHaveLength(0)

    await userEvent.type(screen.getByLabelText('Commentaire'), 'Intervention bien faite')
    await userEvent.click(screen.getByRole('button', { name: 'Appliquer la saisie du technicien' }))
    await waitFor(() => expect(resolveCalls(fetchMock)).toHaveLength(1))
    expect(resolveCalls(fetchMock)[0]!.body).toEqual({ resolution: 'TAKE_MOBILE', comment: 'Intervention bien faite', version: 3 })
  })

  it('affiche le motif traduit quand une règle métier refuse la décision, et le conflit reste ouvert', async () => {
    const rollback = conflict({
      kind: 'STATUS_ROLLBACK', field: null, mobileValue: 'DONE', serverValue: 'IN_PROGRESS', currentValue: null,
      payload: { to: 'DONE' },
    })
    stub([rollback], () => problem(422, 'TRANSITION_PRECONDITION_FAILED', { reason: 'REPORT_INCOMPLETE' }))
    renderWithProviders(<SyncConflictsPage />, { user: manager(), route: '/sync-conflicts?open=sc1' })

    await userEvent.type(await screen.findByLabelText('Commentaire'), 'Vu avec Imane')
    await userEvent.click(screen.getByRole('button', { name: 'Appliquer la saisie du technicien' }))
    expect(await screen.findByText(/Complétez le rapport/)).toBeInTheDocument()
    expect(screen.getByRole('button', { name: 'Garder la version du bureau' })).toBeEnabled()
  })

  it('signale un conflit déjà tranché ailleurs', async () => {
    stub([conflict({})], () => problem(409, 'CONFLICT_ALREADY_RESOLVED'))
    renderWithProviders(<SyncConflictsPage />, { user: manager(), route: '/sync-conflicts?open=sc1' })

    await userEvent.click(await screen.findByRole('button', { name: 'Appliquer la saisie du technicien' }))
    expect(await screen.findByText(/Ce conflit a déjà été tranché/)).toBeInTheDocument()
  })

  it("explique qu'une sortie de pièce gardée se corrige par un retour en magasin", async () => {
    stub([conflict({
      kind: 'LATE_ADDITION', field: null, mobileValue: null, serverValue: 'REMOVED_FROM_WORK_ORDER', currentValue: null,
      subject: {
        entity: 'STOCK_MOVEMENT', id: 'm1', startedAt: null, finishedAt: null, minutes: null, attachmentKind: null,
        fileName: null, movementType: 'ISSUE', quantity: 2, partReference: 'GRS-BRO-400', partName: 'Graisse',
        unit: 'kg', removedAt: '2026-12-12T07:00:00Z', discarded: false,
      },
    })], () => jsonResponse({}))
    renderWithProviders(<SyncConflictsPage />, { user: manager(), route: '/sync-conflicts?open=sc1' })

    expect(await screen.findByText(/faites un retour en magasin/)).toBeInTheDocument()
    expect(screen.getByText(/avant son retrait de l'OT/)).toBeInTheDocument()
    expect(screen.getByRole('link', { name: "Ouvrir l'onglet Pièces de l'OT" })).toHaveAttribute('href', '/work-orders/wo1?tab=parts')
  })

  it('passe en arabe (RTL) en gardant les codes en LTR', async () => {
    await i18n.changeLanguage('ar')
    stub([conflict({})], () => jsonResponse({}))
    renderWithProviders(<SyncConflictsPage />, { user: manager() })

    const number = await screen.findByText('OT-2026-000042')
    expect(number.closest('bdi')).toHaveAttribute('dir', 'ltr')
    const table = screen.getByRole('table')
    expect(within(table).getByText('حقل عُدّل من الجهتين')).toBeInTheDocument()
    expect(screen.getByRole('button', { name: 'حسم' })).toBeInTheDocument()
  })
})
