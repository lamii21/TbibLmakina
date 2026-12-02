import type { ReactNode } from 'react'
import { useQuery } from '@tanstack/react-query'
import { useTranslation } from 'react-i18next'
import { Link } from 'react-router-dom'
import { CriticalityBadge, EquipmentStatusBadge } from '@/components/equipment/EquipmentStatusBadge'
import { Card, CardContent, CardHeader, CardTitle } from '@/components/ui/card'
import { equipmentApi } from '@/lib/endpoints'
import { formatDate, formatMoney, toDateTimeLocalValue } from '@/lib/format'
import type { Equipment } from '@/lib/types'

function Item({ label, children }: { label: ReactNode; children: ReactNode }) {
  return (
    <div className="flex flex-col gap-0.5">
      <dt className="text-xs font-medium uppercase text-muted-foreground">{label}</dt>
      <dd className="text-sm">{children}</dd>
    </div>
  )
}

/** Onglet Informations (EF-02) : identification, emplacement, données techniques, sous-ensembles. */
export function InfoTab({ equipment }: { equipment: Equipment }) {
  const { t, i18n } = useTranslation()
  const lang = i18n.resolvedLanguage
  const none = <span className="text-muted-foreground">—</span>
  const childrenQuery = useQuery({
    queryKey: ['equipment', 'children', equipment.id],
    queryFn: () => equipmentApi.search({ parentId: equipment.id, page: 0, size: 100, sort: 'code,asc' }),
  })
  // Comparaison de dates calendaires dans le fuseau de l'usine (pas celui du poste).
  const warrantyActive = equipment.warrantyEndDate !== null
    && equipment.warrantyEndDate >= toDateTimeLocalValue(new Date()).slice(0, 10)

  return (
    <div className="grid gap-4 lg:grid-cols-2">
      <Card>
        <CardHeader>
          <CardTitle className="text-base">{t('equipment.form.identification')}</CardTitle>
        </CardHeader>
        <CardContent>
          <dl className="grid gap-4 sm:grid-cols-2">
            <Item label={t('equipment.fields.code')}>
              <span className="font-mono">{equipment.code}</span>
            </Item>
            <Item label={t('equipment.fields.family')}>{t(`equipment.family.${equipment.family}`)}</Item>
            <Item label={t('equipment.fields.status')}>
              <EquipmentStatusBadge status={equipment.status} />
            </Item>
            <Item label={t('equipment.fields.criticality')}>
              <span className="inline-flex items-center gap-2">
                <CriticalityBadge criticality={equipment.criticality} />
                {t(`equipment.criticality.${equipment.criticality}`)}
              </span>
            </Item>
          </dl>
        </CardContent>
      </Card>

      <Card>
        <CardHeader>
          <CardTitle className="text-base">{t('equipment.form.location')}</CardTitle>
        </CardHeader>
        <CardContent>
          <dl className="grid gap-4 sm:grid-cols-2">
            <Item label={t('equipment.fields.site')}>{equipment.site.name}</Item>
            <Item label={t('equipment.fields.workshop')}>{equipment.workshop.name}</Item>
            <Item label={t('equipment.fields.area')}>{equipment.area.name}</Item>
            <Item label={t('equipment.fields.parent')}>
              {equipment.parent ? (
                <Link className="text-brand-navy underline" to={`/equipment/${equipment.parent.id}`}>
                  {equipment.parent.code} — {equipment.parent.name}
                </Link>
              ) : (
                none
              )}
            </Item>
          </dl>
        </CardContent>
      </Card>

      <Card>
        <CardHeader>
          <CardTitle className="text-base">{t('equipment.form.technical')}</CardTitle>
        </CardHeader>
        <CardContent>
          <dl className="grid gap-4 sm:grid-cols-2">
            <Item label={t('equipment.fields.brand')}>{equipment.brand ?? none}</Item>
            <Item label={t('equipment.fields.model')}>{equipment.model ?? none}</Item>
            <Item label={t('equipment.fields.serialNumber')}>
              {equipment.serialNumber ? <span dir="ltr">{equipment.serialNumber}</span> : none}
            </Item>
            <Item label={t('equipment.fields.commissioningDate')}>
              {formatDate(equipment.commissioningDate, lang) || none}
            </Item>
            <Item label={t('equipment.fields.supplier')}>{equipment.supplier?.name ?? none}</Item>
            <Item label={t('equipment.fields.warrantyEndDate')}>
              {equipment.warrantyEndDate ? (
                <span>
                  {formatDate(equipment.warrantyEndDate, lang)}{' '}
                  <span className={warrantyActive ? 'text-success' : 'text-muted-foreground'}>
                    ({warrantyActive ? t('equipment.warrantyActive') : t('equipment.warrantyExpired')})
                  </span>
                </span>
              ) : (
                none
              )}
            </Item>
            <Item label={t('equipment.fields.productionValuePerHour')}>
              {equipment.productionValuePerHour !== null
                ? `${formatMoney(equipment.productionValuePerHour, lang)} / h`
                : none}
            </Item>
          </dl>
        </CardContent>
      </Card>

      <Card>
        <CardHeader>
          <CardTitle className="text-base">{t('equipment.subAssemblies')}</CardTitle>
        </CardHeader>
        <CardContent>
          {childrenQuery.data?.content.length === 0 && (
            <p className="text-sm text-muted-foreground">{t('equipment.noSubAssemblies')}</p>
          )}
          <ul className="flex flex-col gap-2">
            {childrenQuery.data?.content.map((child) => (
              <li key={child.id} className="flex items-center justify-between gap-2">
                <Link className="text-sm text-brand-navy hover:underline" to={`/equipment/${child.id}`}>
                  <span className="font-mono text-xs">{child.code}</span> — {child.name}
                </Link>
                <EquipmentStatusBadge status={child.status} />
              </li>
            ))}
          </ul>
        </CardContent>
      </Card>
    </div>
  )
}
