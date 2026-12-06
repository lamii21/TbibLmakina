import { useState } from 'react'
import { useMutation } from '@tanstack/react-query'
import { Loader2 } from 'lucide-react'
import { useTranslation } from 'react-i18next'
import { FormField } from '@/components/FormField'
import { Button } from '@/components/ui/button'
import { Dialog, DialogContent, DialogDescription, DialogFooter, DialogHeader, DialogTitle } from '@/components/ui/dialog'
import { Input } from '@/components/ui/input'
import { usersApi } from '@/lib/endpoints'
import { errorMessage } from '@/lib/errors'
import type { User } from '@/lib/types'

interface PinDialogProps {
  user: User | null
  onClose: () => void
  onSaved: (user: User, cleared: boolean) => void
}

/**
 * PIN du portail opérateur (ADR 0008) : défini ou réinitialisé par l'administrateur, jamais
 * affiché. La politique (PIN triviaux refusés) est appliquée par l'API.
 */
export function PinDialog({ user, onClose, onSaved }: PinDialogProps) {
  const { t } = useTranslation()
  const [pin, setPin] = useState('')
  const [confirm, setConfirm] = useState('')
  const [submitted, setSubmitted] = useState(false)
  const [formError, setFormError] = useState<string | null>(null)

  const save = useMutation({
    mutationFn: () => usersApi.setPin(user!.id, pin),
    onSuccess: (saved) => onSaved(saved, false),
    onError: (error) => setFormError(errorMessage(error, t)),
  })
  const clear = useMutation({
    mutationFn: () => usersApi.clearPin(user!.id),
    onSuccess: (saved) => onSaved(saved, true),
    onError: (error) => setFormError(errorMessage(error, t)),
  })

  const formatError = !/^\d{4}$/.test(pin)
  const mismatch = pin !== confirm
  const missingNumber = user !== null && !user.employeeNumber
  const notOperator = user !== null && !user.roles.includes('OPERATOR')

  return (
    <Dialog open={user !== null} onOpenChange={(open) => !open && onClose()}>
      <DialogContent closeLabel={t('common.close')}>
        <DialogHeader>
          <DialogTitle>{t('users.pin.title', { name: user ? `${user.firstName} ${user.lastName}` : '' })}</DialogTitle>
          <DialogDescription>{t('users.pin.hint')}</DialogDescription>
        </DialogHeader>
        {notOperator || missingNumber ? (
          <p role="alert" className="rounded-md bg-muted p-3 text-sm">
            {notOperator ? t('errors.PIN_REQUIRES_OPERATOR') : t('errors.PIN_REQUIRES_EMPLOYEE_NUMBER')}
          </p>
        ) : (
          <form
            id="pin-form"
            noValidate
            className="grid gap-4 sm:grid-cols-2"
            onSubmit={(event) => {
              event.preventDefault()
              setSubmitted(true)
              if (!formatError && !mismatch) {
                setFormError(null)
                save.mutate()
              }
            }}
          >
            <FormField id="newPin" label={t('users.pin.new')} error={submitted && formatError ? 'users.pin.format' : undefined} required>
              <Input type="password" inputMode="numeric" autoComplete="off" maxLength={4} dir="ltr" value={pin}
                onChange={(e) => setPin(e.target.value.replace(/\D/g, ''))} />
            </FormField>
            <FormField id="confirmPin" label={t('users.pin.confirm')} error={submitted && !formatError && mismatch ? 'users.pin.mismatch' : undefined} required>
              <Input type="password" inputMode="numeric" autoComplete="off" maxLength={4} dir="ltr" value={confirm}
                onChange={(e) => setConfirm(e.target.value.replace(/\D/g, ''))} />
            </FormField>
            <p className="text-xs text-muted-foreground sm:col-span-2">{t('users.pin.policy')}</p>
          </form>
        )}
        {formError && <p role="alert" className="rounded-md bg-destructive/10 p-3 text-sm text-destructive">{formError}</p>}
        <DialogFooter className="flex-wrap gap-2">
          <Button variant="outline" onClick={onClose}>{t('common.cancel')}</Button>
          {user?.hasPin && (
            <Button variant="outline" className="text-destructive" disabled={clear.isPending} onClick={() => clear.mutate()}>
              {t('users.pin.clear')}
            </Button>
          )}
          {!notOperator && !missingNumber && (
            <Button type="submit" form="pin-form" disabled={save.isPending}>
              {save.isPending && <Loader2 className="size-4 animate-spin" aria-hidden />}
              {user?.hasPin ? t('users.pin.reset') : t('users.pin.set')}
            </Button>
          )}
        </DialogFooter>
      </DialogContent>
    </Dialog>
  )
}
