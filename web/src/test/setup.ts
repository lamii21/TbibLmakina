// Le nettoyage du DOM entre les tests est automatique (globals: true + Testing Library).
import '@testing-library/jest-dom/vitest'
import '@/i18n'

// jsdom n'implémente pas ResizeObserver (utilisé par les cases à cocher Radix).
if (!('ResizeObserver' in globalThis)) {
  globalThis.ResizeObserver = class {
    observe() {}
    unobserve() {}
    disconnect() {}
  } as unknown as typeof ResizeObserver
}
