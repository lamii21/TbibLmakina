import type { ReactNode } from 'react'
import { DirectionProvider } from '@radix-ui/react-direction'
import { useTranslation } from 'react-i18next'

/**
 * Transmet le sens d'écriture courant (RTL en arabe) aux composants Radix. Sans lui, Radix
 * pose dir="ltr" sur ses racines (onglets, cases à cocher…) et le contenu ne s'inverse pas.
 */
export function AppDirection({ children }: { children: ReactNode }) {
  const { i18n } = useTranslation()
  return <DirectionProvider dir={i18n.dir(i18n.resolvedLanguage)}>{children}</DirectionProvider>
}
