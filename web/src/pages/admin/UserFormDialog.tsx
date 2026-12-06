import { useState } from 'react'
import { zodResolver } from '@hookform/resolvers/zod'
import { useMutation } from '@tanstack/react-query'
import { Loader2 } from 'lucide-react'
import { Controller, useForm } from 'react-hook-form'
import { useTranslation } from 'react-i18next'
import { z } from 'zod'
import { Button } from '@/components/ui/button'
import { Checkbox } from '@/components/ui/checkbox'
import {
  Dialog,
  DialogContent,
  DialogDescription,
  DialogFooter,
  DialogHeader,
  DialogTitle,
} from '@/components/ui/dialog'
import { Input } from '@/components/ui/input'
import { Label } from '@/components/ui/label'
import { NativeSelect } from '@/components/ui/native-select'
import { usersApi, type UserPayload } from '@/lib/endpoints'
import { errorMessage } from '@/lib/errors'
import { ApiError } from '@/lib/http'
import type { Role, RoleCode, Site, User } from '@/lib/types'

const PASSWORD_RULE = /^(?=.*[A-Za-z])(?=.*\d).+$/
const isStrongPassword = (value: string) => value.length >= 10 && value.length <= 128 && PASSWORD_RULE.test(value)

function buildSchema(isEdit: boolean) {
  return z.object({
    firstName: z.string().trim().min(1, 'validation.required').max(100, 'validation.tooLong'),
    lastName: z.string().trim().min(1, 'validation.required').max(100, 'validation.tooLong'),
    email: z.string().trim().min(1, 'validation.required').email('validation.email').max(254, 'validation.tooLong'),
    phone: z.string().trim().max(30, 'validation.tooLong').regex(/^[+0-9 ().-]*$/, 'validation.phone'),
    preferredLanguage: z.enum(['fr', 'ar', 'en']),
    siteId: z.string(),
    roles: z.array(z.string()).min(1, 'validation.roles'),
    active: z.boolean(),
    employeeNumber: z.string().trim().max(32, 'validation.tooLong').regex(/^[A-Za-z0-9._-]*$/, 'validation.code'),
    // Création : obligatoire. Modification : vide = inchangé.
    password: z
      .string()
      .refine((value) => (isEdit && value === '') || isStrongPassword(value), 'validation.password'),
  })
}

type FormValues = z.infer<ReturnType<typeof buildSchema>>

interface UserFormDialogProps {
  open: boolean
  user: User | null
  roles: Role[]
  sites: Site[]
  onOpenChange: (open: boolean) => void
  onSaved: (user: User, created: boolean) => void
}

function defaults(user: User | null): FormValues {
  return {
    firstName: user?.firstName ?? '',
    lastName: user?.lastName ?? '',
    email: user?.email ?? '',
    phone: user?.phone ?? '',
    preferredLanguage: user?.preferredLanguage ?? 'fr',
    siteId: user?.site?.id ?? '',
    roles: user?.roles ?? [],
    active: user?.active ?? true,
    employeeNumber: user?.employeeNumber ?? '',
    password: '',
  }
}

export function UserFormDialog({ open, user, roles, sites, onOpenChange, onSaved }: UserFormDialogProps) {
  const { t } = useTranslation()
  const isEdit = user !== null
  const [formError, setFormError] = useState<string | null>(null)
  // Le parent remonte ce composant (prop key) à chaque ouverture : valeurs initiales toujours fraîches.
  const {
    register,
    control,
    handleSubmit,
    setError,
    formState: { errors },
  } = useForm<FormValues>({ resolver: zodResolver(buildSchema(isEdit)), defaultValues: defaults(user) })

  const mutation = useMutation({
    mutationFn: (values: FormValues) => {
      const payload: UserPayload = {
        email: values.email,
        firstName: values.firstName,
        lastName: values.lastName,
        phone: values.phone || null,
        preferredLanguage: values.preferredLanguage,
        siteId: values.siteId || null,
        roles: values.roles as RoleCode[],
        active: values.active,
      }
      // Création : vide = pas de matricule. Modification : vide = matricule retiré (et PIN supprimé).
      const employeeNumber = values.employeeNumber.toUpperCase()
      return isEdit
        ? usersApi.update(user.id, { ...payload, employeeNumber, newPassword: values.password || undefined, version: user.version })
        : usersApi.create({ ...payload, employeeNumber: employeeNumber || null, password: values.password })
    },
    onSuccess: (saved) => onSaved(saved, !isEdit),
    onError: (error) => {
      if (error instanceof ApiError && error.code === 'EMAIL_ALREADY_USED') {
        setError('email', { message: 'errors.EMAIL_ALREADY_USED' })
        return
      }
      if (error instanceof ApiError && error.code === 'EMPLOYEE_NUMBER_ALREADY_USED') {
        setError('employeeNumber', { message: 'errors.EMPLOYEE_NUMBER_ALREADY_USED' })
        return
      }
      if (error instanceof ApiError && error.code === 'VALIDATION_FAILED' && error.errors.length > 0) {
        for (const fieldError of error.errors) {
          const field = (fieldError.field === 'newPassword' ? 'password' : fieldError.field) as keyof FormValues
          setError(field, { message: 'validation.invalid' })
        }
        return
      }
      setFormError(errorMessage(error, t))
    },
  })

  const fieldError = (name: keyof FormValues) => {
    const message = errors[name]?.message
    return message ? <p className="text-sm text-destructive">{t(message)}</p> : null
  }

  return (
    <Dialog open={open} onOpenChange={onOpenChange}>
      <DialogContent className="max-w-2xl" closeLabel={t('common.close')}>
        <DialogHeader>
          <DialogTitle>{isEdit ? t('users.editTitle') : t('users.createTitle')}</DialogTitle>
          <DialogDescription>{t('users.formHint')}</DialogDescription>
        </DialogHeader>

        <form
          id="user-form"
          noValidate
          onSubmit={handleSubmit((values) => mutation.mutate(values))}
          className="grid gap-4 sm:grid-cols-2"
        >
          <div className="flex flex-col gap-2">
            <Label htmlFor="firstName">{t('users.firstName')}</Label>
            <Input id="firstName" aria-invalid={!!errors.firstName} {...register('firstName')} />
            {fieldError('firstName')}
          </div>
          <div className="flex flex-col gap-2">
            <Label htmlFor="lastName">{t('users.lastName')}</Label>
            <Input id="lastName" aria-invalid={!!errors.lastName} {...register('lastName')} />
            {fieldError('lastName')}
          </div>
          <div className="flex flex-col gap-2">
            <Label htmlFor="userEmail">{t('users.email')}</Label>
            <Input id="userEmail" type="email" dir="ltr" aria-invalid={!!errors.email} {...register('email')} />
            {fieldError('email')}
          </div>
          <div className="flex flex-col gap-2">
            <Label htmlFor="phone">{t('users.phone')}</Label>
            <Input id="phone" type="tel" dir="ltr" aria-invalid={!!errors.phone} {...register('phone')} />
            {fieldError('phone')}
          </div>
          <div className="flex flex-col gap-2">
            <Label htmlFor="siteId">{t('users.site')}</Label>
            <NativeSelect id="siteId" {...register('siteId')}>
              <option value="">{t('users.allSites')}</option>
              {sites.map((site) => (
                <option key={site.id} value={site.id}>
                  {site.name}
                </option>
              ))}
            </NativeSelect>
          </div>
          <div className="flex flex-col gap-2">
            <Label htmlFor="employeeNumber">{t('users.employeeNumber')}</Label>
            <Input id="employeeNumber" dir="ltr" className="uppercase" aria-invalid={!!errors.employeeNumber} {...register('employeeNumber')} />
            <p className="text-xs text-muted-foreground">{t('users.employeeNumberHint')}</p>
            {fieldError('employeeNumber')}
          </div>
          <div className="flex flex-col gap-2">
            <Label htmlFor="preferredLanguage">{t('users.language')}</Label>
            <NativeSelect id="preferredLanguage" {...register('preferredLanguage')}>
              <option value="fr">{t('language.fr')}</option>
              <option value="ar">{t('language.ar')}</option>
              <option value="en">English</option>
            </NativeSelect>
          </div>

          <fieldset className="flex flex-col gap-2 sm:col-span-2">
            <legend className="mb-2 text-sm font-medium">{t('users.roles')}</legend>
            <Controller
              control={control}
              name="roles"
              render={({ field }) => (
                <div className="grid gap-2 sm:grid-cols-2">
                  {roles.map((role) => {
                    const checked = field.value.includes(role.code)
                    return (
                      <label key={role.code} className="flex items-center gap-2 text-sm">
                        <Checkbox
                          checked={checked}
                          onCheckedChange={(value) =>
                            field.onChange(
                              value === true ? [...field.value, role.code] : field.value.filter((c) => c !== role.code),
                            )
                          }
                        />
                        {t(`roles.${role.code}`)}
                      </label>
                    )
                  })}
                </div>
              )}
            />
            {fieldError('roles')}
          </fieldset>

          <div className="flex flex-col gap-2">
            <Label htmlFor="password">{isEdit ? t('users.newPassword') : t('users.password')}</Label>
            <Input
              id="password"
              type="password"
              dir="ltr"
              autoComplete="new-password"
              aria-invalid={!!errors.password}
              {...register('password')}
            />
            <p className="text-xs text-muted-foreground">{t('users.passwordRule')}</p>
            {fieldError('password')}
          </div>

          {isEdit && (
            <Controller
              control={control}
              name="active"
              render={({ field }) => (
                <label className="flex items-center gap-2 self-center text-sm">
                  <Checkbox checked={field.value} onCheckedChange={(value) => field.onChange(value === true)} />
                  {t('users.activeAccount')}
                </label>
              )}
            />
          )}

          {formError && (
            <p role="alert" className="rounded-md bg-destructive/10 p-3 text-sm text-destructive sm:col-span-2">
              {formError}
            </p>
          )}
        </form>

        <DialogFooter>
          <Button variant="outline" onClick={() => onOpenChange(false)}>
            {t('common.cancel')}
          </Button>
          <Button type="submit" form="user-form" disabled={mutation.isPending}>
            {mutation.isPending && <Loader2 className="size-4 animate-spin" aria-hidden />}
            {t('common.save')}
          </Button>
        </DialogFooter>
      </DialogContent>
    </Dialog>
  )
}
