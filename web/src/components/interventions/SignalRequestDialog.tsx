import { useState } from 'react'
import { useMutation } from '@tanstack/react-query'
import { Loader2 } from 'lucide-react'
import { useTranslation } from 'react-i18next'
import { toast } from 'sonner'
import { FormField } from '@/components/FormField'
import { Button } from '@/components/ui/button'
import {
  Dialog,
  DialogContent,
  DialogDescription,
  DialogFooter,
  DialogHeader,
  DialogTitle,
} from '@/components/ui/dialog'
import { NativeSelect } from '@/components/ui/native-select'
import { Textarea } from '@/components/ui/textarea'
import { errorMessage } from '@/lib/errors'
import { PRIORITIES, type Priority, type WorkRequest } from '@/lib/types'
import { uuidV7 } from '@/lib/uuid'

export interface SignalRequestValues {
  id: string
  description: string | null
  urgency: Priority
  equipmentStopped: boolean
}

interface SignalRequestDialogProps {
  title: string
  hint: string
  onClose: () => void
  submit: (values: SignalRequestValues) => Promise<WorkRequest>
  onCreated: (request: WorkRequest) => void
}

/**
 * DI créée depuis un signal (alerte de seuil, étape de gamme hors seuil) : la description est
 * facultative (l'API en rédige une avec la mesure et le seuil), l'urgence vaut « haute » par défaut.
 * L'id client rend un double envoi sans effet.
 */
export function SignalRequestDialog({ title, hint, onClose, submit, onCreated }: SignalRequestDialogProps) {
  const { t } = useTranslation()
  const [description, setDescription] = useState('')
  const [urgency, setUrgency] = useState<Priority>('HIGH')
  const [stopped, setStopped] = useState(false)
  const [id] = useState(() => uuidV7())
  const create = useMutation({
    mutationFn: () => submit({ id, description: description.trim() || null, urgency, equipmentStopped: stopped }),
    onSuccess: onCreated,
    onError: (error) => toast.error(errorMessage(error, t)),
  })

  return (
    <Dialog open onOpenChange={(open) => !open && onClose()}>
      <DialogContent closeLabel={t('common.close')}>
        <DialogHeader>
          <DialogTitle>{title}</DialogTitle>
          <DialogDescription>{hint}</DialogDescription>
        </DialogHeader>
        <form id="signal-request" className="flex flex-col gap-4" noValidate onSubmit={(event) => {
          event.preventDefault()
          create.mutate()
        }}>
          <FormField id="signalDescription" label={t('workRequests.fields.description')} hint={t('signalRequest.descriptionHint')}>
            <Textarea rows={3} maxLength={2000} value={description} onChange={(event) => setDescription(event.target.value)} />
          </FormField>
          <FormField id="signalUrgency" label={t('workRequests.fields.urgency')}>
            <NativeSelect value={urgency} onChange={(event) => setUrgency(event.target.value as Priority)}>
              {PRIORITIES.map((p) => <option key={p} value={p}>{t(`priority.${p}`)}</option>)}
            </NativeSelect>
          </FormField>
          <label className="flex items-center gap-2 text-sm">
            <input type="checkbox" className="size-4 accent-[var(--color-accent)]" checked={stopped}
              onChange={(event) => setStopped(event.target.checked)} />
            {t('signalRequest.machineStopped')}
          </label>
        </form>
        <DialogFooter>
          <Button variant="outline" onClick={onClose}>{t('common.cancel')}</Button>
          <Button type="submit" form="signal-request" variant="accent" disabled={create.isPending}>
            {create.isPending && <Loader2 className="size-4 animate-spin" aria-hidden />}
            {t('signalRequest.submit')}
          </Button>
        </DialogFooter>
      </DialogContent>
    </Dialog>
  )
}
