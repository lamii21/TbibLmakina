import { StrictMode } from 'react'
import { createRoot } from 'react-dom/client'
import { QueryClient, QueryClientProvider } from '@tanstack/react-query'
import { BrowserRouter } from 'react-router-dom'
import { Toaster } from 'sonner'
import { App } from './App'
import { AuthProvider } from './auth/AuthProvider'
import { AppDirection } from './components/AppDirection'
import { ApiError } from './lib/http'
import { i18nReady } from './i18n'
// Polices auto-hébergées (aucun appel à un CDN : fonctionne sur un réseau d'usine fermé).
import '@fontsource-variable/inter'
import '@fontsource/noto-sans-arabic/400.css'
import '@fontsource/noto-sans-arabic/600.css'
import '@fontsource/noto-sans-arabic/700.css'
import './index.css'

const queryClient = new QueryClient({
  defaultOptions: {
    queries: {
      refetchOnWindowFocus: false,
      // Pas de nouvel essai sur les erreurs 4xx (droits, validation, introuvable).
      retry: (failureCount, error) => !(error instanceof ApiError && error.status < 500) && failureCount < 1,
    },
  },
})

// Premier rendu une fois la langue détectée chargée (l'arabe est un morceau à part) : pas de
// clés brutes ni de texte français affiché un instant à un utilisateur arabophone.
void i18nReady.then(() =>
  createRoot(document.getElementById('root')!).render(
    <StrictMode>
      <QueryClientProvider client={queryClient}>
        <BrowserRouter>
          <AppDirection>
            <AuthProvider>
              <App />
              <Toaster richColors position="top-center" />
            </AuthProvider>
          </AppDirection>
        </BrowserRouter>
      </QueryClientProvider>
    </StrictMode>,
  ),
)
