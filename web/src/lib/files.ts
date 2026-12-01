import { useEffect, useMemo } from 'react'

/**
 * Ouvre un fichier (PDF d'étiquettes, document signé) dans un nouvel onglet. L'onglet est
 * ouvert immédiatement, pendant le clic, sinon le bloqueur de fenêtres surgissantes du
 * navigateur refuserait une ouverture faite après la réponse de l'API.
 */
export async function openInNewTab(load: () => Promise<string>, fallbackFileName = 'document'): Promise<void> {
  const tab = window.open('', '_blank')
  if (tab) {
    tab.opener = null
  }
  try {
    const url = await load()
    if (tab) {
      tab.location.href = url
    } else {
      const link = document.createElement('a')
      link.href = url
      link.download = fallbackFileName
      link.rel = 'noopener'
      link.click()
    }
  } catch (error) {
    tab?.close()
    throw error
  }
}

/** URL locale d'un Blob, libérée après une minute (le temps que l'onglet charge le fichier). */
export function blobUrl(blob: Blob): string {
  const url = URL.createObjectURL(blob)
  setTimeout(() => URL.revokeObjectURL(url), 60_000)
  return url
}

/** URL locale d'un Blob affiché dans la page (image), libérée au démontage. */
export function useObjectUrl(blob: Blob | undefined): string | undefined {
  const url = useMemo(() => (blob ? URL.createObjectURL(blob) : undefined), [blob])
  useEffect(
    () => () => {
      if (url) URL.revokeObjectURL(url)
    },
    [url],
  )
  return url
}
