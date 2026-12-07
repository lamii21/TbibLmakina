// Le nettoyage du DOM entre les tests est automatique (globals: true + Testing Library).
import '@testing-library/jest-dom/vitest'
import { configure } from '@testing-library/react'
import '@/i18n'

// findBy* attend 1 s par défaut : trop court quand tous les fichiers tournent en parallèle sur un
// poste chargé (rendu mesuré jusqu'à 2 s). 3 s gardent un échec rapide si l'élément n'arrive jamais.
configure({ asyncUtilTimeout: 3000 })

// jsdom n'implémente pas ResizeObserver (utilisé par les cases à cocher Radix).
if (!('ResizeObserver' in globalThis)) {
  globalThis.ResizeObserver = class {
    observe() {}
    unobserve() {}
    disconnect() {}
  } as unknown as typeof ResizeObserver
}
