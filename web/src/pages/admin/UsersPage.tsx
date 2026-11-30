import { useState } from 'react'
import { keepPreviousData, useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { ArrowDown, ArrowUp, ArrowUpDown, KeyRound, LogOut, Pencil, Plus, Power, Trash2 } from 'lucide-react'
import { useTranslation } from 'react-i18next'
import { toast } from 'sonner'
import { ConfirmDialog } from '@/components/ConfirmDialog'
import { Badge } from '@/components/ui/badge'
import { Button } from '@/components/ui/button'
import { Card, CardContent } from '@/components/ui/card'
import { Input } from '@/components/ui/input'
import { NativeSelect } from '@/components/ui/native-select'
import { Table, TableBody, TableCell, TableHead, TableHeader, TableRow } from '@/components/ui/table'
import { sitesApi, toUpdatePayload, usersApi } from '@/lib/endpoints'
import { errorMessage } from '@/lib/errors'
import type { RoleCode, User } from '@/lib/types'
import { useDebouncedValue } from '@/lib/useDebouncedValue'
import { UserFormDialog } from './UserFormDialog'

type SortField = 'lastName' | 'email' | 'lastLoginAt'
const PAGE_SIZE = 20

export function UsersPage() {
  const { t, i18n } = useTranslation()
  const queryClient = useQueryClient()

  const [search, setSearch] = useState('')
  const q = useDebouncedValue(search.trim(), 300)
  const [role, setRole] = useState<RoleCode | ''>('')
  const [status, setStatus] = useState<'all' | 'active' | 'inactive'>('all')
  const [page, setPage] = useState(0)
  const [sort, setSort] = useState<{ field: SortField; dir: 'asc' | 'desc' }>({ field: 'lastName', dir: 'asc' })
  const [editing, setEditing] = useState<User | null>(null)
  const [formOpen, setFormOpen] = useState(false)
  const [formKey, setFormKey] = useState(0)
  const [toDelete, setToDelete] = useState<User | null>(null)

  const usersQuery = useQuery({
    queryKey: ['admin-users', { q, role, status, page, sort }],
    queryFn: () =>
      usersApi.search({
        q,
        role,
        active: status === 'all' ? null : status === 'active',
        page,
        size: PAGE_SIZE,
        sort: `${sort.field},${sort.dir}`,
      }),
    placeholderData: keepPreviousData,
  })
  const rolesQuery = useQuery({ queryKey: ['admin-roles'], queryFn: usersApi.roles, staleTime: Infinity })
  const sitesQuery = useQuery({ queryKey: ['sites', 'all'], queryFn: sitesApi.list, staleTime: 60_000 })

  const refresh = () => queryClient.invalidateQueries({ queryKey: ['admin-users'] })
  const onError = (error: unknown) => toast.error(errorMessage(error, t))

  const toggleActive = useMutation({
    mutationFn: (user: User) => usersApi.update(user.id, toUpdatePayload(user, { active: !user.active })),
    onSuccess: (user) => {
      toast.success(user.active ? t('users.activated') : t('users.deactivated'))
      void refresh()
    },
    onError,
  })
  const revokeSessions = useMutation({
    mutationFn: (user: User) => usersApi.revokeSessions(user.id),
    onSuccess: (result) => toast.success(t('users.sessionsRevoked', { count: result.revoked })),
    onError,
  })
  const unlock = useMutation({
    mutationFn: (user: User) => usersApi.unlock(user.id),
    onSuccess: () => {
      toast.success(t('users.unlocked'))
      void refresh()
    },
    onError,
  })
  const remove = useMutation({
    mutationFn: (user: User) => usersApi.remove(user.id),
    onSuccess: () => {
      toast.success(t('users.deleted'))
      setToDelete(null)
      void refresh()
    },
    onError,
  })

  const changeSort = (field: SortField) => {
    setSort((current) => ({ field, dir: current.field === field && current.dir === 'asc' ? 'desc' : 'asc' }))
    setPage(0)
  }

  const dateFormat = new Intl.DateTimeFormat(i18n.resolvedLanguage === 'ar' ? 'ar-MA' : 'fr-MA', {
    dateStyle: 'short',
    timeStyle: 'short',
  })
  const data = usersQuery.data

  const sortHeader = (field: SortField, label: string) => {
    const Icon = sort.field !== field ? ArrowUpDown : sort.dir === 'asc' ? ArrowUp : ArrowDown
    return (
      <TableHead aria-sort={sort.field === field ? (sort.dir === 'asc' ? 'ascending' : 'descending') : 'none'}>
        <button type="button" className="inline-flex items-center gap-1 uppercase" onClick={() => changeSort(field)}>
          {label}
          <Icon className="size-3.5" aria-hidden />
        </button>
      </TableHead>
    )
  }

  return (
    <div className="flex flex-col gap-4">
      <div className="flex flex-wrap items-center justify-between gap-3">
        <div>
          <h1 className="text-2xl font-bold text-brand-navy">{t('users.title')}</h1>
          <p className="text-sm text-muted-foreground">{t('users.subtitle')}</p>
        </div>
        <Button
          variant="accent"
          onClick={() => {
            setEditing(null)
            setFormKey((k) => k + 1)
            setFormOpen(true)
          }}
        >
          <Plus className="size-4" aria-hidden />
          {t('users.create')}
        </Button>
      </div>

      <Card>
        <CardContent className="flex flex-wrap gap-3 pt-6">
          <Input
            className="max-w-xs"
            type="search"
            placeholder={t('users.searchPlaceholder')}
            aria-label={t('users.searchPlaceholder')}
            value={search}
            onChange={(event) => {
              setSearch(event.target.value)
              setPage(0)
            }}
          />
          <NativeSelect
            className="max-w-[14rem]"
            aria-label={t('users.filterRole')}
            value={role}
            onChange={(event) => {
              setRole(event.target.value as RoleCode | '')
              setPage(0)
            }}
          >
            <option value="">{t('users.allRoles')}</option>
            {(rolesQuery.data ?? []).map((r) => (
              <option key={r.code} value={r.code}>
                {t(`roles.${r.code}`)}
              </option>
            ))}
          </NativeSelect>
          <NativeSelect
            className="max-w-[12rem]"
            aria-label={t('users.filterStatus')}
            value={status}
            onChange={(event) => {
              setStatus(event.target.value as typeof status)
              setPage(0)
            }}
          >
            <option value="all">{t('users.allStatuses')}</option>
            <option value="active">{t('users.active')}</option>
            <option value="inactive">{t('users.inactive')}</option>
          </NativeSelect>
        </CardContent>

        <Table>
          <TableHeader>
            <TableRow>
              {sortHeader('lastName', t('users.name'))}
              {sortHeader('email', t('users.email'))}
              <TableHead>{t('users.roles')}</TableHead>
              <TableHead>{t('users.site')}</TableHead>
              <TableHead>{t('users.status')}</TableHead>
              {sortHeader('lastLoginAt', t('users.lastLogin'))}
              <TableHead className="text-end">{t('common.actions')}</TableHead>
            </TableRow>
          </TableHeader>
          <TableBody>
            {usersQuery.isPending && (
              <TableRow>
                <TableCell colSpan={7} className="text-center text-muted-foreground">
                  {t('common.loading')}
                </TableCell>
              </TableRow>
            )}
            {usersQuery.isError && (
              <TableRow>
                <TableCell colSpan={7} className="text-center text-destructive" role="alert">
                  {errorMessage(usersQuery.error, t)}
                </TableCell>
              </TableRow>
            )}
            {data?.content.length === 0 && (
              <TableRow>
                <TableCell colSpan={7} className="text-center text-muted-foreground">
                  {t('users.empty')}
                </TableCell>
              </TableRow>
            )}
            {data?.content.map((user) => (
              <TableRow key={user.id}>
                <TableCell className="font-medium">
                  {user.firstName} {user.lastName}
                </TableCell>
                <TableCell dir="ltr" className="text-start">
                  {user.email}
                </TableCell>
                <TableCell>
                  <div className="flex flex-wrap gap-1">
                    {user.roles.map((code) => (
                      <Badge key={code} variant={code === 'ADMIN' ? 'accent' : 'default'}>
                        {t(`roles.${code}`)}
                      </Badge>
                    ))}
                  </div>
                </TableCell>
                <TableCell>{user.site?.name ?? t('users.allSites')}</TableCell>
                <TableCell>
                  {user.locked ? (
                    <Badge variant="destructive">{t('users.locked')}</Badge>
                  ) : user.active ? (
                    <Badge variant="success">{t('users.active')}</Badge>
                  ) : (
                    <Badge variant="muted">{t('users.inactive')}</Badge>
                  )}
                </TableCell>
                <TableCell className="whitespace-nowrap text-muted-foreground">
                  {user.lastLoginAt ? dateFormat.format(new Date(user.lastLoginAt)) : t('users.never')}
                </TableCell>
                <TableCell>
                  <div className="flex justify-end gap-1">
                    <Button
                      variant="ghost"
                      size="sm"
                      aria-label={t('users.edit', { name: user.firstName })}
                      title={t('common.edit')}
                      onClick={() => {
                        setEditing(user)
                        setFormKey((k) => k + 1)
                        setFormOpen(true)
                      }}
                    >
                      <Pencil className="size-4" aria-hidden />
                    </Button>
                    <Button
                      variant="ghost"
                      size="sm"
                      title={user.active ? t('users.deactivate') : t('users.activate')}
                      aria-label={user.active ? t('users.deactivate') : t('users.activate')}
                      onClick={() => toggleActive.mutate(user)}
                    >
                      <Power className="size-4" aria-hidden />
                    </Button>
                    {user.locked && (
                      <Button
                        variant="ghost"
                        size="sm"
                        title={t('users.unlock')}
                        aria-label={t('users.unlock')}
                        onClick={() => unlock.mutate(user)}
                      >
                        <KeyRound className="size-4" aria-hidden />
                      </Button>
                    )}
                    <Button
                      variant="ghost"
                      size="sm"
                      title={t('users.revokeSessions')}
                      aria-label={t('users.revokeSessions')}
                      onClick={() => revokeSessions.mutate(user)}
                    >
                      <LogOut className="size-4 rtl:rotate-180" aria-hidden />
                    </Button>
                    <Button
                      variant="ghost"
                      size="sm"
                      className="text-destructive"
                      title={t('common.delete')}
                      aria-label={t('common.delete')}
                      onClick={() => setToDelete(user)}
                    >
                      <Trash2 className="size-4" aria-hidden />
                    </Button>
                  </div>
                </TableCell>
              </TableRow>
            ))}
          </TableBody>
        </Table>

        {data && data.totalPages > 1 && (
          <div className="flex items-center justify-between gap-3 border-t p-3 text-sm">
            <span className="text-muted-foreground">
              {t('common.pageOf', { page: data.page + 1, total: data.totalPages, count: data.totalElements })}
            </span>
            <div className="flex gap-2">
              <Button variant="outline" size="sm" disabled={page === 0} onClick={() => setPage((p) => p - 1)}>
                {t('common.previous')}
              </Button>
              <Button
                variant="outline"
                size="sm"
                disabled={page + 1 >= data.totalPages}
                onClick={() => setPage((p) => p + 1)}
              >
                {t('common.next')}
              </Button>
            </div>
          </div>
        )}
      </Card>

      <UserFormDialog
        key={formKey}
        open={formOpen}
        user={editing}
        roles={rolesQuery.data ?? []}
        sites={sitesQuery.data?.content ?? []}
        onOpenChange={setFormOpen}
        onSaved={(saved, created) => {
          setFormOpen(false)
          toast.success(created ? t('users.created', { name: saved.firstName }) : t('users.saved'))
          void refresh()
        }}
      />

      <ConfirmDialog
        open={toDelete !== null}
        title={t('users.deleteTitle')}
        description={t('users.deleteConfirm', { name: toDelete ? `${toDelete.firstName} ${toDelete.lastName}` : '' })}
        confirmLabel={t('common.delete')}
        pending={remove.isPending}
        onOpenChange={(open) => !open && setToDelete(null)}
        onConfirm={() => toDelete && remove.mutate(toDelete)}
      />
    </div>
  )
}
