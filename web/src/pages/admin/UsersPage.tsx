import { useState } from 'react'
import { keepPreviousData, useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { Grid3x3, KeyRound, LogOut, Pencil, Plus, Power, Trash2 } from 'lucide-react'
import { useTranslation } from 'react-i18next'
import { toast } from 'sonner'
import { ConfirmDialog } from '@/components/ConfirmDialog'
import { DataTable, type DataTableColumn } from '@/components/DataTable'
import { PageHeader } from '@/components/PageHeader'
import { Badge } from '@/components/ui/badge'
import { Button } from '@/components/ui/button'
import { Card, CardContent } from '@/components/ui/card'
import { Input } from '@/components/ui/input'
import { NativeSelect } from '@/components/ui/native-select'
import { sitesApi, toUpdatePayload, usersApi } from '@/lib/endpoints'
import { errorMessage } from '@/lib/errors'
import { formatDateTime } from '@/lib/format'
import type { RoleCode, User } from '@/lib/types'
import { useDebouncedValue } from '@/lib/useDebouncedValue'
import { PinDialog } from './PinDialog'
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
  const [pinUser, setPinUser] = useState<User | null>(null)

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

  const data = usersQuery.data

  const openForm = (user: User | null) => {
    setEditing(user)
    setFormKey((k) => k + 1)
    setFormOpen(true)
  }

  const columns: DataTableColumn<User>[] = [
    {
      id: 'name',
      header: t('users.name'),
      sortField: 'lastName',
      className: 'font-medium',
      cell: (user) => `${user.firstName} ${user.lastName}`,
    },
    {
      id: 'email',
      header: t('users.email'),
      sortField: 'email',
      cell: (user) => (
        <span dir="ltr" className="text-start">
          {user.email}
        </span>
      ),
    },
    {
      id: 'roles',
      header: t('users.roles'),
      cell: (user) => (
        <div className="flex flex-wrap gap-1">
          {user.roles.map((code) => (
            <Badge key={code} variant={code === 'ADMIN' ? 'accent' : 'default'}>
              {t(`roles.${code}`)}
            </Badge>
          ))}
        </div>
      ),
    },
    { id: 'site', header: t('users.site'), cell: (user) => user.site?.name ?? t('users.allSites') },
    {
      id: 'employeeNumber',
      header: t('users.employeeNumber'),
      cell: (user) =>
        user.employeeNumber ? (
          <span className="flex flex-col">
            <span dir="ltr">{user.employeeNumber}</span>
            {user.roles.includes('OPERATOR') && (
              <span className="text-xs text-muted-foreground">
                {user.pinLocked ? t('users.pin.locked') : user.hasPin ? t('users.pin.defined') : t('users.pin.none')}
              </span>
            )}
          </span>
        ) : (
          <span className="text-muted-foreground">—</span>
        ),
    },
    {
      id: 'status',
      header: t('users.status'),
      cell: (user) =>
        user.locked ? (
          <Badge variant="destructive">{t('users.locked')}</Badge>
        ) : user.active ? (
          <Badge variant="success">{t('users.active')}</Badge>
        ) : (
          <Badge variant="muted">{t('users.inactive')}</Badge>
        ),
    },
    {
      id: 'lastLogin',
      header: t('users.lastLogin'),
      sortField: 'lastLoginAt',
      className: 'whitespace-nowrap text-muted-foreground',
      cell: (user) => (user.lastLoginAt ? formatDateTime(user.lastLoginAt, i18n.resolvedLanguage) : t('users.never')),
    },
    {
      id: 'actions',
      header: t('common.actions'),
      headerClassName: 'text-end',
      cell: (user) => (
        <div className="flex justify-end gap-1">
          <Button
            variant="ghost"
            size="sm"
            aria-label={t('users.edit', { name: user.firstName })}
            title={t('common.edit')}
            onClick={() => openForm(user)}
          >
            <Pencil className="size-4" aria-hidden />
          </Button>
          {user.roles.includes('OPERATOR') && (
            <Button
              variant="ghost"
              size="sm"
              title={t('users.pin.action')}
              aria-label={t('users.pin.actionFor', { name: user.firstName })}
              onClick={() => setPinUser(user)}
            >
              <Grid3x3 className="size-4" aria-hidden />
            </Button>
          )}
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
      ),
    },
  ]

  return (
    <div className="flex flex-col gap-4">
      <PageHeader
        title={t('users.title')}
        description={t('users.subtitle')}
        actions={
          <Button variant="accent" onClick={() => openForm(null)}>
            <Plus className="size-4" aria-hidden />
            {t('users.create')}
          </Button>
        }
      />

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

        <DataTable
          caption={t('users.title')}
          columns={columns}
          rows={data?.content}
          getRowId={(user) => user.id}
          loading={usersQuery.isPending}
          error={usersQuery.isError ? errorMessage(usersQuery.error, t) : null}
          emptyMessage={t('users.empty')}
          sort={sort}
          onSortChange={(next) => {
            setSort({ field: next.field as SortField, dir: next.dir })
            setPage(0)
          }}
          pagination={
            data && {
              page: data.page,
              totalPages: data.totalPages,
              totalElements: data.totalElements,
              onPageChange: setPage,
            }
          }
        />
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

      <PinDialog
        key={pinUser?.id ?? 'none'}
        user={pinUser}
        onClose={() => setPinUser(null)}
        onSaved={(_, cleared) => {
          setPinUser(null)
          toast.success(cleared ? t('users.pin.cleared') : t('users.pin.saved'))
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
