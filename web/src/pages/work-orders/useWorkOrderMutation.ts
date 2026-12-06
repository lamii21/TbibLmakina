import { useMutation, useQueryClient } from '@tanstack/react-query'
import { useTranslation } from 'react-i18next'
import { toast } from 'sonner'
import { errorMessage } from '@/lib/errors'
import type { WorkOrderDetail } from '@/lib/types'

export const workOrderKey = (id: string) => ['work-orders', 'detail', id] as const

/**
 * Mutation qui renvoie la fiche OT à jour : remplace la fiche en cache (version incluse, pour le
 * verrouillage optimiste) et rafraîchit les listes.
 */
export function useWorkOrderMutation<V>(id: string, fn: (variables: V) => Promise<WorkOrderDetail>, successKey?: string) {
  const { t } = useTranslation()
  const queryClient = useQueryClient()
  return useMutation({
    mutationFn: fn,
    onSuccess: (detail) => {
      queryClient.setQueryData(workOrderKey(id), detail)
      void queryClient.invalidateQueries({ queryKey: ['work-orders'], predicate: (q) => q.queryKey[1] !== 'detail' })
      if (successKey) toast.success(t(successKey))
    },
    onError: (error) => {
      toast.error(errorMessage(error, t))
      void queryClient.invalidateQueries({ queryKey: workOrderKey(id) })
    },
  })
}
