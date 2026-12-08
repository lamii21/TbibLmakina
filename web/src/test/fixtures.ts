import type { Equipment, Part, WorkOrderSummary, WorkRequest } from '@/lib/types'

export const EQUIPMENT: Equipment = {
  id: 'e1', code: 'CAS-PRS-03', name: 'Presse Schuler 250 t', family: 'PRESS', brand: null, model: null,
  serialNumber: null, commissioningDate: null, criticality: 'A', status: 'RUNNING', productionValuePerHour: null,
  warrantyEndDate: null, site: { id: 's1', code: 'CAS', name: 'Usine de Casablanca' },
  workshop: { id: 'w1', code: 'EMB', name: 'Emboutissage' }, area: { id: 'l1', code: 'L1', name: 'Ligne presses 1' },
  parent: null, supplier: null, qrToken: 'qr-token-123', qrUrl: 'http://192.168.1.25:3000/q/qr-token-123',
  createdAt: '2026-11-30T10:00:00Z', updatedAt: '2026-11-30T10:00:00Z', version: 0,
}

export function workOrder(overrides: Partial<WorkOrderSummary> = {}): WorkOrderSummary {
  return {
    id: 'wo1', number: 'OT-2026-000001', title: 'Fuite huile vérin', type: 'CORRECTIVE', priority: 'HIGH',
    status: 'PLANNED',
    equipment: { id: 'e1', code: 'CAS-PRS-03', name: 'Presse Schuler 250 t', criticality: 'B', status: 'DOWN', areaName: 'Ligne presses 1' },
    plannedStart: '2026-12-07T08:00:00Z', dueAt: null, estimatedMinutes: 60,
    assignees: [{ id: 't1', name: 'Hamza Ouazzani', lead: true }], lotoRequired: false, lotoCompleted: false,
    workRequestId: null, downtimeStart: null, downtimeEnd: null, createdAt: '2026-12-05T08:00:00Z',
    updatedAt: '2026-12-05T08:00:00Z', version: 3, allowedTransitions: ['IN_PROGRESS', 'CANCELLED'],
    ...overrides,
  }
}

export function workRequest(overrides: Partial<WorkRequest> = {}): WorkRequest {
  return {
    id: 'wr1', number: 'DI-2026-000042', description: "Fuite d'huile sous le vérin",
    equipment: { id: 'e1', code: 'CAS-PRS-03', name: 'Presse Schuler 250 t', criticality: 'A', status: 'DOWN', areaName: 'Ligne presses 1' },
    requestedBy: { id: 'op1', name: 'Omar Bennani' }, urgency: 'HIGH', equipmentStopped: true,
    observedAt: '2026-12-05T07:30:00Z', source: 'QR', status: 'NEW', symptomCode: null, reviewedBy: null,
    reviewedAt: null, rejectionReason: null, workOrder: null, photoCount: 0, createdAt: '2026-12-05T07:35:00Z',
    updatedAt: '2026-12-05T07:35:00Z', version: 0,
    ...overrides,
  }
}

export function part(overrides: Partial<Part> = {}): Part {
  return {
    id: 'p1', reference: 'GRS-BRO-400', name: 'Graisse broche 400 g', description: null, category: 'LUBRICANT', unit: 'u',
    warehouse: 'MAG-CAS', aisle: 'B', bin: '07', averageUnitCost: 85.5, minStock: 3, safetyStock: 1, reorderQuantity: null,
    quantityOnHand: 4, quantityReserved: 0, quantityAvailable: 4, belowMinimum: false, stockValue: 342, abcClass: 'B',
    criticality: 'B', preferredSupplier: { id: 's1', name: 'Lubrifiants du Maroc' }, hasPhoto: false, openPurchaseRequest: null,
    createdAt: '2026-01-10T10:00:00Z', updatedAt: '2026-11-30T10:00:00Z', version: 2,
    ...overrides,
  }
}
