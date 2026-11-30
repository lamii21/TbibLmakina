import { useState } from 'react'
import { zodResolver } from '@hookform/resolvers/zod'
import { Loader2, LogIn } from 'lucide-react'
import { useForm } from 'react-hook-form'
import { useTranslation } from 'react-i18next'
import { Navigate, useLocation, useNavigate } from 'react-router-dom'
import { z } from 'zod'
import { useAuth } from '@/auth/useAuth'
import { LanguageSwitcher } from '@/components/LanguageSwitcher'
import { Button } from '@/components/ui/button'
import { Card, CardContent, CardDescription, CardHeader, CardTitle } from '@/components/ui/card'
import { Input } from '@/components/ui/input'
import { Label } from '@/components/ui/label'
import { errorMessage } from '@/lib/errors'

const loginSchema = z.object({
  email: z.string().trim().min(1, 'validation.required').email('validation.email'),
  password: z.string().min(1, 'validation.required'),
})

type LoginForm = z.infer<typeof loginSchema>

export function LoginPage() {
  const { t } = useTranslation()
  const { status, login } = useAuth()
  const navigate = useNavigate()
  const location = useLocation()
  const [submitError, setSubmitError] = useState<string | null>(null)
  const {
    register,
    handleSubmit,
    formState: { errors, isSubmitting },
  } = useForm<LoginForm>({ resolver: zodResolver(loginSchema), defaultValues: { email: '', password: '' } })

  if (status === 'authenticated') {
    return <Navigate to="/" replace />
  }

  const onSubmit = async (values: LoginForm) => {
    setSubmitError(null)
    try {
      await login(values.email, values.password)
      const from = (location.state as { from?: string } | null)?.from
      navigate(from && from !== '/login' ? from : '/', { replace: true })
    } catch (error) {
      setSubmitError(errorMessage(error, t))
    }
  }

  return (
    <div className="flex min-h-screen flex-col bg-brand-navy">
      <div className="flex justify-end p-4 [&_button]:text-white">
        <LanguageSwitcher />
      </div>
      <div className="flex flex-1 items-center justify-center p-4">
        <Card className="w-full max-w-md border-t-4 border-t-brand-orange">
          <CardHeader className="items-center text-center">
            <img src="/favicon.svg" alt="" className="mb-2 size-14" />
            <CardTitle className="text-2xl">{t('app.name')}</CardTitle>
            <CardDescription>{t('auth.subtitle')}</CardDescription>
          </CardHeader>
          <CardContent>
            <form onSubmit={handleSubmit(onSubmit)} noValidate className="flex flex-col gap-4">
              <div className="flex flex-col gap-2">
                <Label htmlFor="email">{t('auth.email')}</Label>
                <Input
                  id="email"
                  type="email"
                  autoComplete="username"
                  dir="ltr"
                  aria-invalid={!!errors.email}
                  {...register('email')}
                />
                {errors.email?.message && <p className="text-sm text-destructive">{t(errors.email.message)}</p>}
              </div>
              <div className="flex flex-col gap-2">
                <Label htmlFor="password">{t('auth.password')}</Label>
                <Input
                  id="password"
                  type="password"
                  autoComplete="current-password"
                  dir="ltr"
                  aria-invalid={!!errors.password}
                  {...register('password')}
                />
                {errors.password?.message && <p className="text-sm text-destructive">{t(errors.password.message)}</p>}
              </div>
              {submitError && (
                <p role="alert" className="rounded-md bg-destructive/10 p-3 text-sm text-destructive">
                  {submitError}
                </p>
              )}
              <Button type="submit" variant="accent" size="lg" disabled={isSubmitting}>
                {isSubmitting ? <Loader2 className="size-4 animate-spin" aria-hidden /> : <LogIn className="size-4 rtl:rotate-180" aria-hidden />}
                {t('auth.login')}
              </Button>
            </form>
          </CardContent>
        </Card>
      </div>
      <p className="p-4 text-center text-sm italic text-brand-orange">« {t('app.slogan')} »</p>
    </div>
  )
}
