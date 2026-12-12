import type { ReactNode } from 'react'

/** Code, numéro ou quantité isolé en LTR dans un texte arabe. */
export function Ltr({ children, className }: { children: ReactNode; className?: string }) {
  return (
    <bdi dir="ltr" className={className}>
      {children}
    </bdi>
  )
}
