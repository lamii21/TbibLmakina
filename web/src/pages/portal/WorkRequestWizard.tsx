import { useMemo, useState } from 'react'
import { useMutation } from '@tanstack/react-query'
import { Camera, CheckCircle2, ChevronLeft, ChevronRight, Loader2, OctagonX, Power, X } from 'lucide-react'
import { useTranslation } from 'react-i18next'
import { Link } from 'react-router-dom'
import { EquipmentStatusBadge } from '@/components/equipment/EquipmentStatusBadge'
import { Button } from '@/components/ui/button'
import { Card, CardContent } from '@/components/ui/card'
import { Input } from '@/components/ui/input'
import { Label } from '@/components/ui/label'
import { Textarea } from '@/components/ui/textarea'
import { workRequestsApi } from '@/lib/endpoints'
import { errorMessage } from '@/lib/errors'
import { formatDateTime, fromDateTimeLocalValue, toDateTimeLocalValue } from '@/lib/format'
import { PRIORITIES, type Equipment, type Priority, type WorkRequest } from '@/lib/types'
import { cn } from '@/lib/utils'
import { uuidV7 } from '@/lib/uuid'

/** « Depuis quand ? » : minutes avant maintenant, ou saisie libre. */
const SINCE_OPTIONS = [0, 15, 30, 60] as const
type Since = (typeof SINCE_OPTIONS)[number] | 'custom'

const QUICK_SYMPTOMS = ['noise', 'leak', 'noStart', 'overheat', 'smoke', 'quality'] as const

interface WizardProps {
  equipment: Equipment
  /** Jeton du QR scanné : la DI est créée par qrToken (source QR). */
  qrToken: string
  /** Lien vers la fiche équipement (sessions par mot de passe seulement). */
  showEquipmentLink?: boolean
}

/**
 * Signalement d'une panne en 3 écrans (EF-10) : 1. arrêt et urgence, 2. description, photo et
 * heure du constat, 3. vérification et envoi. L'équipement vient du QR scanné.
 */
export function WorkRequestWizard({ equipment, qrToken, showEquipmentLink }: WizardProps) {
  const { t, i18n } = useTranslation()
  const [step, setStep] = useState<1 | 2 | 3>(1)
  const [stopped, setStopped] = useState<boolean | null>(null)
  const [urgency, setUrgency] = useState<Priority>('MEDIUM')
  const [description, setDescription] = useState('')
  const [photo, setPhoto] = useState<File | null>(null)
  const [since, setSince] = useState<Since>(0)
  const [customSince, setCustomSince] = useState(() => toDateTimeLocalValue(new Date()))
  const [requestId, setRequestId] = useState(() => uuidV7())
  const [created, setCreated] = useState<WorkRequest | null>(null)
  const [photoFailed, setPhotoFailed] = useState(false)
  const [error, setError] = useState<string | null>(null)
  const [touched, setTouched] = useState(false)

  const photoPreview = useMemo(() => (photo ? URL.createObjectURL(photo) : null), [photo])

  // Heure du passage à l'écran de vérification : référence de « il y a N min » à l'affichage.
  const [reviewedAt, setReviewedAt] = useState(0)
  const observedAt = (now: number) =>
    since === 'custom' ? fromDateTimeLocalValue(customSince) : new Date(now - since * 60_000).toISOString()

  const submit = useMutation({
    mutationFn: async () => {
      // Même id à chaque nouvel essai : un renvoi après une coupure Wi-Fi ne crée pas de doublon.
      const request = await workRequestsApi.create({
        id: requestId,
        qrToken,
        description: description.trim(),
        urgency,
        equipmentStopped: stopped === true,
        observedAt: observedAt(Date.now()),
        source: 'QR',
      })
      let photoOk = true
      if (photo && request.photoCount === 0) {
        try {
          await workRequestsApi.addPhoto(request.id, photo)
        } catch {
          photoOk = false
        }
      }
      return { request, photoOk }
    },
    onSuccess: ({ request, photoOk }) => {
      setCreated(request)
      setPhotoFailed(!photoOk)
    },
    onError: (cause) => setError(errorMessage(cause, t)),
  })

  const reset = () => {
    setStep(1)
    setStopped(null)
    setUrgency('MEDIUM')
    setDescription('')
    setPhoto(null)
    setSince(0)
    setRequestId(uuidV7())
    setCreated(null)
    setPhotoFailed(false)
    setError(null)
    setTouched(false)
  }

  if (created) {
    return (
      <Card>
        <CardContent className="flex flex-col items-center gap-4 pt-8 text-center">
          <CheckCircle2 className="size-16 text-success" aria-hidden />
          <h1 className="text-2xl font-bold text-brand-navy" role="status">
            {t('portal.wizard.sent', { number: created.number })}
          </h1>
          <p className="text-muted-foreground">{t('portal.wizard.sentHint')}</p>
          {photoFailed && <p className="rounded-md bg-warning/10 p-3 text-sm text-warning">{t('portal.wizard.photoFailed')}</p>}
          <div className="flex w-full flex-col gap-3">
            <Button size="lg" className="h-14 text-lg" asChild>
              <Link to="/portal">{t('portal.myRequests')}</Link>
            </Button>
            <Button size="lg" variant="outline" className="h-14 text-lg" onClick={reset}>
              {t('portal.wizard.another')}
            </Button>
          </div>
        </CardContent>
      </Card>
    )
  }

  const bigChoice = (selected: boolean) =>
    cn(
      'flex min-h-16 flex-1 items-center justify-center gap-2 rounded-xl border-2 px-3 text-lg font-semibold',
      'focus-visible:outline-none focus-visible:ring-4 focus-visible:ring-ring',
      selected ? 'border-brand-navy bg-brand-navy text-white' : 'bg-card',
    )

  const descriptionMissing = description.trim().length < 3

  return (
    <div className="flex flex-col gap-4">
      <Card>
        <CardContent className="flex flex-col gap-1 pt-4">
          <p className="text-xs uppercase text-muted-foreground">{t('portal.wizard.machine')}</p>
          <div className="flex flex-wrap items-center gap-2">
            <p className="text-lg font-bold" dir="ltr">
              {equipment.code}
            </p>
            <EquipmentStatusBadge status={equipment.status} />
          </div>
          <p>{equipment.name}</p>
          <p className="text-sm text-muted-foreground">
            {equipment.site.name} · {equipment.area.name}
          </p>
          {showEquipmentLink && (
            <Link to={`/equipment/${equipment.id}`} className="text-sm underline">
              {t('portal.wizard.openEquipment')}
            </Link>
          )}
        </CardContent>
      </Card>

      <p className="text-sm font-medium text-muted-foreground" aria-live="polite">
        {t('portal.wizard.step', { step, total: 3 })}
      </p>

      {step === 1 && (
        <Card>
          <CardContent className="flex flex-col gap-5 pt-6">
            <fieldset className="flex flex-col gap-3">
              <legend className="mb-3 text-xl font-bold text-brand-navy">{t('portal.wizard.stoppedQuestion')}</legend>
              <div className="flex gap-3">
                <button
                  type="button"
                  aria-pressed={stopped === true}
                  className={cn(bigChoice(stopped === true), stopped === true && 'border-destructive bg-destructive')}
                  onClick={() => {
                    setStopped(true)
                    if (urgency === 'MEDIUM' || urgency === 'LOW') setUrgency('HIGH')
                  }}
                >
                  <OctagonX className="size-6" aria-hidden />
                  {t('portal.wizard.stoppedYes')}
                </button>
                <button
                  type="button"
                  aria-pressed={stopped === false}
                  className={bigChoice(stopped === false)}
                  onClick={() => setStopped(false)}
                >
                  <Power className="size-6" aria-hidden />
                  {t('portal.wizard.stoppedNo')}
                </button>
              </div>
              {touched && stopped === null && (
                <p className="text-sm text-destructive">{t('portal.wizard.stoppedRequired')}</p>
              )}
            </fieldset>
            <fieldset className="flex flex-col gap-3">
              <legend className="mb-3 text-lg font-semibold">{t('portal.wizard.urgency')}</legend>
              <div className="grid grid-cols-2 gap-3">
                {PRIORITIES.map((value) => (
                  <button
                    key={value}
                    type="button"
                    aria-pressed={urgency === value}
                    className={bigChoice(urgency === value)}
                    onClick={() => setUrgency(value)}
                  >
                    {t(`priority.${value}`)}
                  </button>
                ))}
              </div>
            </fieldset>
            <Button
              size="lg"
              variant="accent"
              className="h-14 text-lg"
              onClick={() => {
                setTouched(true)
                if (stopped !== null) {
                  setTouched(false)
                  setStep(2)
                }
              }}
            >
              {t('common.next')}
              <ChevronRight className="size-5 rtl:rotate-180" aria-hidden />
            </Button>
          </CardContent>
        </Card>
      )}

      {step === 2 && (
        <Card>
          <CardContent className="flex flex-col gap-5 pt-6">
            <div className="flex flex-col gap-2">
              <Label htmlFor="wrDescription" className="text-xl font-bold text-brand-navy">
                {t('portal.wizard.description')}
              </Label>
              <div className="flex flex-wrap gap-2">
                {QUICK_SYMPTOMS.map((key) => (
                  <button
                    key={key}
                    type="button"
                    className="rounded-full border-2 bg-card px-3 py-2 text-sm font-medium"
                    onClick={() => {
                      const text = t(`portal.wizard.symptoms.${key}`)
                      setDescription((value) => (value.trim() ? `${value.trim()}${t('common.listSeparator')}${text}` : text))
                    }}
                  >
                    + {t(`portal.wizard.symptoms.${key}`)}
                  </button>
                ))}
              </div>
              <Textarea
                id="wrDescription"
                rows={4}
                maxLength={2000}
                className="text-base"
                value={description}
                aria-invalid={touched && descriptionMissing}
                aria-describedby={touched && descriptionMissing ? 'wrDescriptionError' : undefined}
                onChange={(event) => setDescription(event.target.value)}
              />
              {touched && descriptionMissing && (
                <p id="wrDescriptionError" className="text-sm text-destructive">
                  {t('portal.wizard.descriptionRequired')}
                </p>
              )}
            </div>

            <div className="flex flex-col gap-2">
              <p className="text-lg font-semibold">{t('portal.wizard.photo')}</p>
              {photoPreview ? (
                <div className="relative">
                  <img src={photoPreview} alt={t('portal.wizard.photoPreview')} className="max-h-56 w-full rounded-md object-cover" />
                  <Button
                    variant="outline"
                    size="sm"
                    className="absolute end-2 top-2"
                    aria-label={t('portal.wizard.removePhoto')}
                    onClick={() => setPhoto(null)}
                  >
                    <X className="size-4" aria-hidden />
                  </Button>
                </div>
              ) : (
                <label className="flex min-h-16 cursor-pointer items-center justify-center gap-2 rounded-xl border-2 border-dashed bg-card text-lg font-medium focus-within:ring-4 focus-within:ring-ring">
                  <Camera className="size-6" aria-hidden />
                  {t('portal.wizard.takePhoto')}
                  <input
                    type="file"
                    accept="image/jpeg,image/png,image/webp"
                    capture="environment"
                    className="sr-only"
                    onChange={(event) => setPhoto(event.target.files?.[0] ?? null)}
                  />
                </label>
              )}
            </div>

            <fieldset className="flex flex-col gap-3">
              <legend className="mb-3 text-lg font-semibold">{t('portal.wizard.since')}</legend>
              <div className="grid grid-cols-2 gap-3">
                {SINCE_OPTIONS.map((minutes) => (
                  <button
                    key={minutes}
                    type="button"
                    aria-pressed={since === minutes}
                    className={bigChoice(since === minutes)}
                    onClick={() => setSince(minutes)}
                  >
                    {minutes === 0 ? t('portal.wizard.sinceNow') : t('portal.wizard.sinceMinutes', { count: minutes })}
                  </button>
                ))}
                <button
                  type="button"
                  aria-pressed={since === 'custom'}
                  className={cn(bigChoice(since === 'custom'), 'col-span-2')}
                  onClick={() => setSince('custom')}
                >
                  {t('portal.wizard.sinceCustom')}
                </button>
              </div>
              {since === 'custom' && (
                <Input
                  type="datetime-local"
                  aria-label={t('portal.wizard.sinceCustom')}
                  className="h-12 text-base"
                  value={customSince}
                  max={toDateTimeLocalValue(new Date())}
                  onChange={(event) => setCustomSince(event.target.value)}
                />
              )}
            </fieldset>

            <div className="flex gap-3">
              <Button size="lg" variant="outline" className="h-14 flex-1 text-lg" onClick={() => setStep(1)}>
                <ChevronLeft className="size-5 rtl:rotate-180" aria-hidden />
                {t('common.previous')}
              </Button>
              <Button
                size="lg"
                variant="accent"
                className="h-14 flex-1 text-lg"
                onClick={() => {
                  setTouched(true)
                  if (!descriptionMissing && (since !== 'custom' || customSince)) {
                    setTouched(false)
                    setReviewedAt(Date.now())
                    setStep(3)
                  }
                }}
              >
                {t('common.next')}
                <ChevronRight className="size-5 rtl:rotate-180" aria-hidden />
              </Button>
            </div>
          </CardContent>
        </Card>
      )}

      {step === 3 && (
        <Card>
          <CardContent className="flex flex-col gap-4 pt-6">
            <h2 className="text-xl font-bold text-brand-navy">{t('portal.wizard.review')}</h2>
            <dl className="grid grid-cols-[auto_1fr] gap-x-4 gap-y-2 text-base">
              <dt className="text-muted-foreground">{t('portal.wizard.stoppedQuestion')}</dt>
              <dd className={cn('font-semibold', stopped && 'text-destructive')}>
                {stopped ? t('portal.wizard.stoppedYes') : t('portal.wizard.stoppedNo')}
              </dd>
              <dt className="text-muted-foreground">{t('portal.wizard.urgency')}</dt>
              <dd className="font-semibold">{t(`priority.${urgency}`)}</dd>
              <dt className="text-muted-foreground">{t('portal.wizard.since')}</dt>
              <dd className="font-semibold">{formatDateTime(observedAt(reviewedAt), i18n.resolvedLanguage)}</dd>
              <dt className="text-muted-foreground">{t('portal.wizard.photo')}</dt>
              <dd className="font-semibold">{photo ? t('portal.wizard.photoYes') : t('portal.wizard.photoNo')}</dd>
            </dl>
            <p className="whitespace-pre-wrap rounded-md bg-muted p-3">{description.trim()}</p>
            {error && (
              <p role="alert" className="rounded-md bg-destructive/10 p-3 font-medium text-destructive">
                {error}
              </p>
            )}
            <div className="flex gap-3">
              <Button
                size="lg"
                variant="outline"
                className="h-14 flex-1 text-lg"
                disabled={submit.isPending}
                onClick={() => setStep(2)}
              >
                <ChevronLeft className="size-5 rtl:rotate-180" aria-hidden />
                {t('common.previous')}
              </Button>
              <Button
                size="lg"
                variant="accent"
                className="h-14 flex-1 text-lg"
                disabled={submit.isPending}
                onClick={() => {
                  setError(null)
                  submit.mutate()
                }}
              >
                {submit.isPending && <Loader2 className="size-5 animate-spin" aria-hidden />}
                {t('portal.wizard.send')}
              </Button>
            </div>
          </CardContent>
        </Card>
      )}
    </div>
  )
}
