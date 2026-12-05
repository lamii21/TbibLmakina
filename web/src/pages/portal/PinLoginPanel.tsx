import { useState } from 'react'
import { Loader2 } from 'lucide-react'
import { useTranslation } from 'react-i18next'
import { Link } from 'react-router-dom'
import { useAuth } from '@/auth/useAuth'
import { PinPad } from '@/components/PinPad'
import { Button } from '@/components/ui/button'
import { Card, CardContent } from '@/components/ui/card'
import { Input } from '@/components/ui/input'
import { Label } from '@/components/ui/label'
import { pinLoginError } from '@/lib/errors'

const PIN_LENGTH = 4

/** Connexion de l'opérateur : matricule puis PIN à 4 chiffres sur un pavé à gros boutons. */
export function PinLoginPanel({ from }: { from: string }) {
  const { t } = useTranslation()
  const { pinLogin } = useAuth()
  const [employeeNumber, setEmployeeNumber] = useState('')
  const [pin, setPin] = useState('')
  const [pending, setPending] = useState(false)
  const [error, setError] = useState<string | null>(null)

  const submit = async (code: string) => {
    if (!employeeNumber.trim() || code.length !== PIN_LENGTH) return
    setPending(true)
    setError(null)
    try {
      await pinLogin(employeeNumber.trim(), code)
    } catch (cause) {
      setError(pinLoginError(cause, t))
      setPin('')
    } finally {
      setPending(false)
    }
  }

  const onPinChange = (value: string) => {
    setPin(value)
    setError(null)
    // Envoi automatique au 4e chiffre : un geste de moins avec des gants.
    if (value.length === PIN_LENGTH && employeeNumber.trim()) void submit(value)
  }

  return (
    <Card>
      <CardContent className="flex flex-col gap-5 pt-6">
        <div>
          <h1 className="text-xl font-bold text-brand-navy">{t('portal.loginTitle')}</h1>
          <p className="text-sm text-muted-foreground">{t('portal.loginHint')}</p>
        </div>
        <form
          noValidate
          className="flex flex-col gap-5"
          onSubmit={(event) => {
            event.preventDefault()
            void submit(pin)
          }}
        >
          <div className="flex flex-col gap-2">
            <Label htmlFor="employeeNumber" className="text-base">
              {t('portal.employeeNumber')}
            </Label>
            <Input
              id="employeeNumber"
              dir="ltr"
              autoComplete="username"
              autoCapitalize="characters"
              className="h-14 text-center text-2xl uppercase tracking-widest"
              value={employeeNumber}
              maxLength={32}
              onChange={(event) => {
                setEmployeeNumber(event.target.value.toUpperCase())
                setError(null)
              }}
            />
          </div>
          <div className="flex flex-col gap-2">
            <p id="pinLabel" className="text-center text-base font-medium">
              {t('portal.pin')}
            </p>
            <PinPad value={pin} onChange={onPinChange} length={PIN_LENGTH} disabled={pending} />
          </div>
          {error && (
            <p role="alert" className="rounded-md bg-destructive/10 p-3 text-center font-medium text-destructive">
              {error}
            </p>
          )}
          <Button
            type="submit"
            size="lg"
            variant="accent"
            className="h-14 text-lg"
            disabled={pending || !employeeNumber.trim() || pin.length !== PIN_LENGTH}
          >
            {pending && <Loader2 className="size-5 animate-spin" aria-hidden />}
            {t('auth.login')}
          </Button>
        </form>
        <Link to="/login" state={{ from }} className="text-center text-sm text-muted-foreground underline">
          {t('portal.emailLogin')}
        </Link>
      </CardContent>
    </Card>
  )
}
