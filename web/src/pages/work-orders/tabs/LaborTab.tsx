import { useState } from 'react'
import { Play, Plus, Square } from 'lucide-react'
import { useTranslation } from 'react-i18next'
import { useAuth } from '@/auth/useAuth'
import { Button } from '@/components/ui/button'
import { Card, CardContent } from '@/components/ui/card'
import { Input } from '@/components/ui/input'
import { Table, TableBody, TableCell, TableHead, TableHeader, TableRow } from '@/components/ui/table'
import { workOrdersApi } from '@/lib/endpoints'
import { formatDateTime, fromDateTimeLocalValue, toDateTimeLocalValue } from '@/lib/format'
import { formatMinutes } from '@/lib/interventions'
import type { WorkOrderDetail } from '@/lib/types'
import type { WorkOrderRights } from '../WorkOrderDetailPage'
import { useWorkOrderMutation } from '../useWorkOrderMutation'

const REPORTABLE = ['IN_PROGRESS', 'WAITING_PARTS', 'DONE']

/** Temps passés (EF-15, MTTR) : chronomètre du technicien et saisie a posteriori, en ajout seul. */
export function LaborTab({ detail, rights }: { detail: WorkOrderDetail; rights: WorkOrderRights }) {
  const { t, i18n } = useTranslation()
  const { user } = useAuth()
  const order = detail.summary
  const running = detail.labor.find((l) => l.finishedAt === null && l.technician.id === user?.id)
  const [adding, setAdding] = useState(false)
  const [start, setStart] = useState(() => toDateTimeLocalValue(new Date(Date.now() - 60 * 60_000)))
  const [end, setEnd] = useState(() => toDateTimeLocalValue(new Date()))
  const [notes, setNotes] = useState('')

  const startLabor = useWorkOrderMutation(order.id, () => workOrdersApi.startLabor(order.id), 'workOrders.labor.started')
  const stopLabor = useWorkOrderMutation(order.id, () => workOrdersApi.stopLabor(order.id), 'workOrders.labor.stopped')
  const addLabor = useWorkOrderMutation(order.id,
    () => workOrdersApi.addLabor(order.id, fromDateTimeLocalValue(start), fromDateTimeLocalValue(end), notes.trim()),
    'workOrders.labor.added')

  const canRecord = rights.execute && REPORTABLE.includes(order.status)
  const rangeInvalid = !start || !end || start >= end

  return (
    <Card>
      <CardContent className="flex flex-col gap-4 pt-6">
        <div className="flex flex-wrap items-center gap-2">
          <p className="me-auto font-semibold">
            {t('workOrders.labor.total', { duration: formatMinutes(detail.totalLaborMinutes, t) })}
          </p>
          {rights.execute && order.status === 'IN_PROGRESS' && (running ? (
            <Button variant="outline" disabled={stopLabor.isPending} onClick={() => stopLabor.mutate(undefined)}>
              <Square className="size-4 text-destructive" aria-hidden />
              {t('workOrders.labor.stop')}
            </Button>
          ) : (
            <Button variant="accent" disabled={startLabor.isPending} onClick={() => startLabor.mutate(undefined)}>
              <Play className="size-4" aria-hidden />
              {t('workOrders.labor.start')}
            </Button>
          ))}
          {canRecord && !adding && (
            <Button variant="outline" onClick={() => setAdding(true)}>
              <Plus className="size-4" aria-hidden />
              {t('workOrders.labor.add')}
            </Button>
          )}
        </div>
        {running && (
          <p role="status" className="rounded-md bg-accent/10 p-2 text-sm">
            {t('workOrders.labor.runningSince', { time: formatDateTime(running.startedAt, i18n.resolvedLanguage) })}
          </p>
        )}
        {adding && (
          <form
            noValidate
            className="grid gap-3 rounded-md border p-3 sm:grid-cols-3"
            onSubmit={(event) => {
              event.preventDefault()
              if (!rangeInvalid) addLabor.mutate(undefined, { onSuccess: () => { setAdding(false); setNotes('') } })
            }}
          >
            <label className="flex flex-col gap-1 text-sm">
              {t('workOrders.labor.startedAt')}
              <Input type="datetime-local" value={start} onChange={(e) => setStart(e.target.value)} />
            </label>
            <label className="flex flex-col gap-1 text-sm">
              {t('workOrders.labor.finishedAt')}
              <Input type="datetime-local" value={end} aria-invalid={rangeInvalid} onChange={(e) => setEnd(e.target.value)} />
            </label>
            <label className="flex flex-col gap-1 text-sm">
              {t('workOrders.labor.notes')}
              <Input value={notes} maxLength={1000} onChange={(e) => setNotes(e.target.value)} />
            </label>
            {rangeInvalid && <p className="text-sm text-destructive sm:col-span-3">{t('errors.INVALID_TIME_RANGE')}</p>}
            <div className="flex gap-2 sm:col-span-3">
              <Button type="button" variant="outline" size="sm" onClick={() => setAdding(false)}>{t('common.cancel')}</Button>
              <Button type="submit" size="sm" disabled={addLabor.isPending || rangeInvalid}>{t('common.save')}</Button>
            </div>
          </form>
        )}
        {detail.labor.length === 0 ? (
          <p className="text-sm text-muted-foreground">{t('workOrders.labor.empty')}</p>
        ) : (
          <Table>
            <TableHeader>
              <TableRow>
                <TableHead>{t('workOrders.labor.technician')}</TableHead>
                <TableHead>{t('workOrders.labor.startedAt')}</TableHead>
                <TableHead>{t('workOrders.labor.finishedAt')}</TableHead>
                <TableHead>{t('workOrders.labor.duration')}</TableHead>
                <TableHead>{t('workOrders.labor.notes')}</TableHead>
              </TableRow>
            </TableHeader>
            <TableBody>
              {detail.labor.map((labor) => (
                <TableRow key={labor.id}>
                  <TableCell>{labor.technician.name}</TableCell>
                  <TableCell className="whitespace-nowrap">{formatDateTime(labor.startedAt, i18n.resolvedLanguage)}</TableCell>
                  <TableCell className="whitespace-nowrap">
                    {labor.finishedAt ? formatDateTime(labor.finishedAt, i18n.resolvedLanguage) : t('workOrders.labor.running')}
                  </TableCell>
                  <TableCell>{formatMinutes(labor.minutes, t)}</TableCell>
                  <TableCell className="text-muted-foreground">{labor.notes}</TableCell>
                </TableRow>
              ))}
            </TableBody>
          </Table>
        )}
      </CardContent>
    </Card>
  )
}
