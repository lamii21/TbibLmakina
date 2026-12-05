import { useState } from 'react'
import { useQuery } from '@tanstack/react-query'
import { useTranslation } from 'react-i18next'
import { FormField } from '@/components/FormField'
import { Button } from '@/components/ui/button'
import { Card, CardContent } from '@/components/ui/card'
import { NativeSelect } from '@/components/ui/native-select'
import { Textarea } from '@/components/ui/textarea'
import { failureCodesApi, workOrdersApi } from '@/lib/endpoints'
import { failureCodeLabel } from '@/lib/interventions'
import { FAILURE_CODE_TYPES, type FailureCodeType, type WorkOrderDetail } from '@/lib/types'
import type { WorkOrderRights } from '../WorkOrderDetailPage'
import { useWorkOrderMutation } from '../useWorkOrderMutation'

const REPORTABLE = ['IN_PROGRESS', 'WAITING_PARTS', 'DONE']
const FIELD: Record<FailureCodeType, 'symptomCode' | 'causeCode' | 'remedyCode'> = {
  SYMPTOM: 'symptomCode',
  CAUSE: 'causeCode',
  REMEDY: 'remedyCode',
}

/** Rapport d'intervention (EF-15, EF-18) : codes symptôme / cause / remède et action réalisée. */
export function ReportTab({ detail, rights }: { detail: WorkOrderDetail; rights: WorkOrderRights }) {
  const { t, i18n } = useTranslation()
  const order = detail.summary
  const editable = rights.execute && REPORTABLE.includes(order.status)
  const [codes, setCodes] = useState<Record<FailureCodeType, string>>({
    SYMPTOM: detail.symptomCode?.id ?? '',
    CAUSE: detail.causeCode?.id ?? '',
    REMEDY: detail.remedyCode?.id ?? '',
  })
  const [action, setAction] = useState(detail.actionReport ?? '')
  const failureCodes = useQuery({ queryKey: ['failure-codes'], queryFn: () => failureCodesApi.list(), staleTime: 5 * 60_000 })

  const save = useWorkOrderMutation(order.id, () =>
    workOrdersApi.report(order.id, {
      symptomCodeId: codes.SYMPTOM || null,
      causeCodeId: codes.CAUSE || null,
      remedyCodeId: codes.REMEDY || null,
      actionReport: action.trim() || null,
      version: order.version,
    }), 'workOrders.report.saved')

  if (!editable) {
    return (
      <Card>
        <CardContent className="flex flex-col gap-3 pt-6 text-sm">
          {!REPORTABLE.includes(order.status) && !detail.actionReport && (
            <p className="text-muted-foreground">{t('workOrders.report.notStarted')}</p>
          )}
          <dl className="grid grid-cols-[auto_1fr] gap-x-4 gap-y-2">
            {FAILURE_CODE_TYPES.map((type) => (
              <div key={type} className="contents">
                <dt className="text-muted-foreground">{t(`failureCodes.types.${type}`)}</dt>
                <dd>{failureCodeLabel(detail[FIELD[type]], i18n.resolvedLanguage) || '—'}</dd>
              </div>
            ))}
          </dl>
          {detail.actionReport && <p className="whitespace-pre-wrap rounded-md bg-muted p-3">{detail.actionReport}</p>}
        </CardContent>
      </Card>
    )
  }

  return (
    <Card>
      <CardContent className="pt-6">
        <form
          noValidate
          className="grid gap-4 sm:grid-cols-3"
          onSubmit={(event) => {
            event.preventDefault()
            save.mutate(undefined)
          }}
        >
          {FAILURE_CODE_TYPES.map((type) => (
            <FormField key={type} id={`code-${type}`} label={t(`failureCodes.types.${type}`)}
              required={order.type === 'CORRECTIVE' && type !== 'SYMPTOM'}>
              <NativeSelect value={codes[type]} onChange={(e) => setCodes({ ...codes, [type]: e.target.value })}>
                <option value="">{t('workOrders.report.noCode')}</option>
                {(failureCodes.data ?? []).filter((c) => c.type === type).map((code) => (
                  <option key={code.id} value={code.id}>{failureCodeLabel(code, i18n.resolvedLanguage)}</option>
                ))}
              </NativeSelect>
            </FormField>
          ))}
          <FormField id="actionReport" label={t('workOrders.report.action')} className="sm:col-span-3"
            hint={t('workOrders.report.actionHint')} required>
            <Textarea rows={6} maxLength={10000} value={action} onChange={(e) => setAction(e.target.value)} />
          </FormField>
          <div className="sm:col-span-3">
            <Button type="submit" disabled={save.isPending}>{t('common.save')}</Button>
          </div>
        </form>
      </CardContent>
    </Card>
  )
}
