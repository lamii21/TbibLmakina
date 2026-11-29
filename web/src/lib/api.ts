/** Base de l'API : relative par défaut (proxy Vite en dev, nginx en Docker). */
const API_BASE_URL = import.meta.env.VITE_API_URL ?? ''

export interface HealthResponse {
  status: 'UP' | 'DEGRADED'
  database: 'UP' | 'DOWN'
  version: string
  timestamp: string
}

export async function fetchHealth(signal?: AbortSignal): Promise<HealthResponse> {
  const response = await fetch(`${API_BASE_URL}/api/health`, { signal })
  if (!response.ok) {
    throw new Error(`HTTP ${response.status}`)
  }
  return (await response.json()) as HealthResponse
}
