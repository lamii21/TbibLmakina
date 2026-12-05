import { useEffect, useRef, useState } from 'react'
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { Bell, CheckCheck } from 'lucide-react'
import { useTranslation } from 'react-i18next'
import { useNavigate } from 'react-router-dom'
import { Button } from '@/components/ui/button'
import { notificationsApi } from '@/lib/endpoints'
import { formatDateTime } from '@/lib/format'
import { NOTIFICATION_POLL_MS, notificationTarget } from '@/lib/interventions'
import type { AppNotification } from '@/lib/types'
import { cn } from '@/lib/utils'

export function NotificationBell({ operatorPortal = false }: { operatorPortal?: boolean }) {
  const { t, i18n } = useTranslation()
  const navigate = useNavigate()
  const queryClient = useQueryClient()
  const [open, setOpen] = useState(false)
  const containerRef = useRef<HTMLDivElement>(null)

  const countQuery = useQuery({
    queryKey: ['notifications', 'count'],
    queryFn: notificationsApi.unreadCount,
    refetchInterval: NOTIFICATION_POLL_MS,
  })
  const listQuery = useQuery({
    queryKey: ['notifications', 'list'],
    queryFn: () => notificationsApi.list(false, 10),
    enabled: open,
  })
  const refresh = () => queryClient.invalidateQueries({ queryKey: ['notifications'] })
  const markRead = useMutation({ mutationFn: notificationsApi.markRead, onSettled: refresh })
  const markAll = useMutation({ mutationFn: notificationsApi.markAllRead, onSettled: refresh })

  // Fermeture au clic extérieur et à la touche Échap.
  useEffect(() => {
    if (!open) return
    const onClick = (event: MouseEvent) => {
      if (!containerRef.current?.contains(event.target as Node)) setOpen(false)
    }
    const onKey = (event: KeyboardEvent) => event.key === 'Escape' && setOpen(false)
    document.addEventListener('mousedown', onClick)
    document.addEventListener('keydown', onKey)
    return () => {
      document.removeEventListener('mousedown', onClick)
      document.removeEventListener('keydown', onKey)
    }
  }, [open])

  const count = countQuery.data?.count ?? 0

  const openNotification = (notification: AppNotification) => {
    if (!notification.readAt) markRead.mutate(notification.id)
    setOpen(false)
    navigate(notificationTarget(notification, operatorPortal))
  }

  return (
    <div ref={containerRef} className="relative">
      <Button
        variant="ghost"
        size="sm"
        aria-label={t('notifications.bell', { count })}
        aria-expanded={open}
        aria-haspopup="true"
        onClick={() => setOpen((value) => !value)}
        className="relative"
      >
        <Bell className="size-5" aria-hidden />
        {count > 0 && (
          <span
            aria-hidden
            className="absolute -top-0.5 end-0.5 min-w-5 rounded-full bg-brand-orange px-1 text-center text-xs font-bold leading-5 text-white"
          >
            {count > 99 ? '99+' : count}
          </span>
        )}
      </Button>
      {open && (
        <div
          role="region"
          aria-label={t('notifications.title')}
          className="absolute end-0 z-50 mt-2 w-80 max-w-[calc(100vw-2rem)] rounded-lg border bg-card shadow-lg"
        >
          <div className="flex items-center justify-between border-b px-3 py-2">
            <p className="font-semibold">{t('notifications.title')}</p>
            <Button variant="ghost" size="sm" disabled={count === 0} onClick={() => markAll.mutate()}>
              <CheckCheck className="size-4" aria-hidden />
              {t('notifications.markAllRead')}
            </Button>
          </div>
          <ul className="max-h-96 overflow-y-auto">
            {listQuery.isPending && <li className="p-3 text-sm text-muted-foreground">{t('common.loading')}</li>}
            {listQuery.data?.content.length === 0 && (
              <li className="p-3 text-sm text-muted-foreground">{t('notifications.empty')}</li>
            )}
            {listQuery.data?.content.map((notification) => (
              <li key={notification.id}>
                <button
                  type="button"
                  onClick={() => openNotification(notification)}
                  className={cn(
                    'flex w-full flex-col gap-0.5 border-b px-3 py-2 text-start text-sm hover:bg-muted',
                    !notification.readAt && 'bg-accent/5',
                  )}
                >
                  <span className={cn(!notification.readAt && 'font-semibold')}>
                    {!notification.readAt && <span className="sr-only">{t('notifications.unread')} : </span>}
                    {t(`notifications.types.${notification.type}`, notification.payload)}
                  </span>
                  {typeof notification.payload.reason === 'string' && (
                    <span className="text-muted-foreground">« {notification.payload.reason} »</span>
                  )}
                  <span className="text-xs text-muted-foreground">
                    {formatDateTime(notification.createdAt, i18n.resolvedLanguage)}
                  </span>
                </button>
              </li>
            ))}
          </ul>
        </div>
      )}
    </div>
  )
}
