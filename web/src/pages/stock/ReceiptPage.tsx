import { useEffect, useRef, useState } from 'react'
import { useMutation, useQueryClient } from '@tanstack/react-query'
import { Loader2, ScanLine } from 'lucide-react'
import { useTranslation } from 'react-i18next'
import { Link, useSearchParams } from 'react-router-dom'
import { toast } from 'sonner'
import { useAuth } from '@/auth/useAuth'
import { FormField } from '@/components/FormField'
import { PageHeader } from '@/components/PageHeader'
import { StockLevelBadge } from '@/components/stock/StockBadges'
import { Button } from '@/components/ui/button'
import { Card, CardContent, CardHeader, CardTitle } from '@/components/ui/card'
import { Input } from '@/components/ui/input'
import { partsApi, stockApi } from '@/lib/endpoints'
import { errorMessage } from '@/lib/errors'
import { ApiError } from '@/lib/http'
import { formatMoney } from '@/lib/format'
import { canSeeCosts, formatQuantity, parseDecimal, partLocation } from '@/lib/stock'
import type { Part, StockMovement } from '@/lib/types'
import { uuidV7 } from '@/lib/uuid'

interface SessionReceipt {
  movement: StockMovement
  unit: string
}

/**
 * Saisie rapide d'une réception (EF-31, magasinier) : la référence se tape ou se scanne (une
 * douchette se comporte comme un clavier et termine par Entrée), puis quantité et prix unitaire.
 * L'id client (UUID v7) rend la saisie idempotente : un double envoi ne crée qu'un mouvement.
 */
export function ReceiptPage() {
  const { t, i18n } = useTranslation()
  const lang = i18n.resolvedLanguage
  const { hasPermission } = useAuth()
  const costs = canSeeCosts(hasPermission)
  const queryClient = useQueryClient()
  const [params] = useSearchParams()
  const referenceRef = useRef<HTMLInputElement>(null)
  const quantityRef = useRef<HTMLInputElement>(null)
  const [reference, setReference] = useState(params.get('reference') ?? '')
  const [part, setPart] = useState<Part | null>(null)
  const [candidates, setCandidates] = useState<Part[]>([])
  const [lookupError, setLookupError] = useState<string | null>(null)
  const [quantity, setQuantity] = useState('')
  const [unitCost, setUnitCost] = useState('')
  const [reason, setReason] = useState('')
  const [submitted, setSubmitted] = useState(false)
  const [movementId, setMovementId] = useState(() => uuidV7())
  const [session, setSession] = useState<SessionReceipt[]>([])

  const choose = (found: Part) => {
    setPart(found)
    setCandidates([])
    setLookupError(null)
    setReference(found.reference)
    setQuantity('')
    setUnitCost(found.averageUnitCost > 0 ? String(found.averageUnitCost) : '')
    setSubmitted(false)
    setMovementId(uuidV7())
    requestAnimationFrame(() => quantityRef.current?.focus())
  }

  const lookup = useMutation({
    mutationFn: async (value: string) => {
      try {
        return { exact: await partsApi.byReference(value), candidates: [] as Part[] }
      } catch (error) {
        if (!(error instanceof ApiError) || error.status !== 404) throw error
        const page = await partsApi.search({ q: value, page: 0, size: 5, sort: 'reference,asc' })
        return { exact: null, candidates: page.content }
      }
    },
    onSuccess: ({ exact, candidates: found }) => {
      if (exact) return choose(exact)
      setPart(null)
      if (found.length === 1) return choose(found[0]!)
      setCandidates(found)
      setLookupError(found.length === 0 ? t('stock.receipts.notFound', { reference: reference.trim() }) : null)
    },
    onError: (error) => setLookupError(errorMessage(error, t)),
  })

  // Lien « Réception » depuis la fiche pièce : la référence arrive dans l'URL.
  const initialReference = params.get('reference')
  useEffect(() => {
    if (initialReference) lookup.mutate(initialReference)
    // eslint-disable-next-line react-hooks/exhaustive-deps -- une seule recherche à l'ouverture
  }, [])

  const parsedQuantity = parseDecimal(quantity)
  const parsedCost = parseDecimal(unitCost)
  const quantityError = parsedQuantity === null || parsedQuantity <= 0 ? 'stock.form.positive' : undefined
  const costError = parsedCost === null || parsedCost < 0 ? 'stock.form.positiveOrZero' : undefined

  const save = useMutation({
    mutationFn: () =>
      stockApi.receipt({ id: movementId, partId: part!.id, quantity: parsedQuantity!, unitCost: parsedCost!, reason: reason.trim() || null }),
    onSuccess: (result) => {
      void queryClient.invalidateQueries({ queryKey: ['parts'] })
      void queryClient.invalidateQueries({ queryKey: ['stock'] })
      if (result.movement && !result.replayed) {
        setSession((current) => [{ movement: result.movement!, unit: result.part.unit }, ...current])
      }
      toast.success(t('stock.receipts.saved', {
        reference: result.part.reference,
        quantity: formatQuantity(result.part.quantityOnHand, result.part.unit, lang),
      }))
      setPart(null)
      setReference('')
      setQuantity('')
      setUnitCost('')
      setReason('')
      setSubmitted(false)
      setMovementId(uuidV7())
      requestAnimationFrame(() => referenceRef.current?.focus())
    },
    onError: (error) => toast.error(errorMessage(error, t)),
  })

  return (
    <div className="flex flex-col gap-4">
      <PageHeader
        title={t('stock.receipts.title')}
        description={t('stock.receipts.subtitle')}
        breadcrumbs={[{ label: t('stock.parts.title'), to: '/stock' }, { label: t('stock.receipts.title') }]}
      />
      <div className="grid gap-4 lg:grid-cols-[minmax(0,1fr)_minmax(0,24rem)]">
        <Card>
          <CardContent className="flex flex-col gap-4 pt-6">
            <form
              className="flex items-end gap-2"
              onSubmit={(event) => {
                event.preventDefault()
                if (reference.trim()) lookup.mutate(reference.trim())
              }}
            >
              <FormField id="receipt-reference" label={t('stock.receipts.reference')} hint={t('stock.receipts.referenceHint')} className="flex-1">
                <Input
                  ref={referenceRef}
                  dir="ltr"
                  autoFocus
                  autoComplete="off"
                  value={reference}
                  onChange={(e) => setReference(e.target.value)}
                />
              </FormField>
              <Button type="submit" variant="outline" disabled={lookup.isPending} className="mb-6">
                {lookup.isPending ? <Loader2 className="size-4 animate-spin" aria-hidden /> : <ScanLine className="size-4" aria-hidden />}
                {t('stock.receipts.find')}
              </Button>
            </form>
            {lookupError && <p role="alert" className="text-sm text-destructive">{lookupError}</p>}
            {candidates.length > 0 && (
              <div className="flex flex-col gap-1">
                <p className="text-sm text-muted-foreground">{t('stock.receipts.candidates')}</p>
                <ul className="flex flex-col divide-y rounded-md border">
                  {candidates.map((c) => (
                    <li key={c.id}>
                      <button type="button" className="flex w-full items-center justify-between gap-2 p-2 text-start hover:bg-muted"
                        onClick={() => choose(c)}>
                        <span><bdi dir="ltr" className="font-mono">{c.reference}</bdi> — {c.name}</span>
                        <span className="text-xs text-muted-foreground">{formatQuantity(c.quantityOnHand, c.unit, lang)}</span>
                      </button>
                    </li>
                  ))}
                </ul>
              </div>
            )}

            {part && (
              <form
                noValidate
                className="grid gap-3 rounded-md border p-4 sm:grid-cols-2"
                aria-label={t('stock.receipts.formLabel', { reference: part.reference })}
                onSubmit={(event) => {
                  event.preventDefault()
                  setSubmitted(true)
                  if (!quantityError && !costError) save.mutate()
                }}
              >
                <div className="flex flex-col gap-1 sm:col-span-2">
                  <p className="flex flex-wrap items-center gap-2 font-medium">
                    <bdi dir="ltr" className="font-mono">{part.reference}</bdi> — {part.name}
                    <StockLevelBadge part={part} />
                  </p>
                  <p className="text-sm text-muted-foreground">
                    <bdi dir="ltr">{partLocation(part)}</bdi> ·{' '}
                    {t('stock.receipts.currentStock', { quantity: formatQuantity(part.quantityOnHand, part.unit, lang) })}
                    {costs && <> · {t('stock.receipts.currentPmp', { pmp: formatMoney(part.averageUnitCost, lang) })}</>}
                  </p>
                </div>
                <FormField id="receipt-quantity" label={t('stock.receipts.quantity', { unit: part.unit })}
                  error={submitted ? quantityError : undefined} required>
                  <Input ref={quantityRef} inputMode="decimal" dir="ltr" value={quantity} onChange={(e) => setQuantity(e.target.value)} />
                </FormField>
                <FormField id="receipt-cost" label={t('stock.receipts.unitCost')} error={submitted ? costError : undefined}
                  hint={t('stock.receipts.unitCostHint')} required>
                  <Input inputMode="decimal" dir="ltr" value={unitCost} onChange={(e) => setUnitCost(e.target.value)} />
                </FormField>
                <FormField id="receipt-reason" label={t('stock.receipts.note')} className="sm:col-span-2">
                  <Input value={reason} onChange={(e) => setReason(e.target.value)} maxLength={1000} />
                </FormField>
                <div className="flex justify-end gap-2 sm:col-span-2">
                  <Button type="button" variant="outline" onClick={() => setPart(null)}>{t('common.cancel')}</Button>
                  <Button type="submit" variant="accent" disabled={save.isPending}>
                    {save.isPending && <Loader2 className="size-4 animate-spin" aria-hidden />}
                    {t('stock.receipts.submit')}
                  </Button>
                </div>
              </form>
            )}
          </CardContent>
        </Card>

        <Card>
          <CardHeader>
            <CardTitle className="text-base">{t('stock.receipts.session')}</CardTitle>
          </CardHeader>
          <CardContent>
            {session.length === 0 ? (
              <p className="text-sm text-muted-foreground">{t('stock.receipts.sessionEmpty')}</p>
            ) : (
              <ul className="flex flex-col divide-y text-sm" aria-label={t('stock.receipts.session')}>
                {session.map(({ movement, unit }) => (
                  <li key={movement.id} className="flex items-center justify-between gap-2 py-2">
                    <Link to={`/stock/parts/${movement.partId}`} className="underline">
                      <bdi dir="ltr" className="font-mono">{movement.partReference}</bdi>
                    </Link>
                    <span>
                      <bdi dir="ltr">+{formatQuantity(movement.quantity, unit, lang)}</bdi>
                      {costs && <span className="text-muted-foreground"> · {formatMoney(movement.value, lang)}</span>}
                    </span>
                  </li>
                ))}
              </ul>
            )}
          </CardContent>
        </Card>
      </div>
    </div>
  )
}
