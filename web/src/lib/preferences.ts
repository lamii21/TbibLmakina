/**
 * Préférences d'affichage mémorisées dans le navigateur. localStorage peut être indisponible
 * (navigation privée, quota, stockage bloqué) : la lecture retombe sur la valeur par défaut et
 * l'écriture échoue sans bruit, l'écran fonctionne quand même.
 */
export function readBooleanPreference(key: string, fallback: boolean): boolean {
  try {
    const value = window.localStorage.getItem(key)
    return value === null ? fallback : value === 'true'
  } catch {
    return fallback
  }
}

export function writeBooleanPreference(key: string, value: boolean): void {
  try {
    window.localStorage.setItem(key, String(value))
  } catch {
    // Préférence non mémorisée : sans conséquence.
  }
}

/** Kanban des OT : colonnes Clôturé et Annulé affichées ou non. */
export const KANBAN_SHOW_FINISHED_KEY = 'tbiblmakina.workOrders.kanban.showFinished'
