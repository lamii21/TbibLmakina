import i18n, { type BackendModule } from 'i18next'
import LanguageDetector from 'i18next-browser-languagedetector'
import { initReactI18next } from 'react-i18next'
import fr from './locales/fr.json'

export const SUPPORTED_LANGUAGES = ['fr', 'ar'] as const
export type Language = (typeof SUPPORTED_LANGUAGES)[number]

const RTL_LANGUAGES: readonly string[] = ['ar']

/** Applique la langue et le sens d'écriture (RTL pour l'arabe) sur <html>. */
export function applyDocumentDirection(language: string) {
  const lang = language.split('-')[0] ?? 'fr'
  document.documentElement.lang = lang
  document.documentElement.dir = RTL_LANGUAGES.includes(lang) ? 'rtl' : 'ltr'
}

/**
 * Le français (langue de repli, toujours nécessaire) est dans le morceau principal ; l'arabe est
 * un morceau à part, téléchargé seulement quand il est choisi ou détecté (code splitting).
 */
const lazyLocales: BackendModule = {
  type: 'backend',
  init() {},
  read(language, _namespace, callback) {
    if (language === 'ar') {
      import('./locales/ar.json').then((module) => callback(null, module.default), (error: Error) => callback(error, false))
    } else {
      callback(null, language === 'fr' ? fr : {})
    }
  },
}

/** Résolu quand la langue détectée est chargée : main.tsx attend cette promesse avant le premier rendu. */
export const i18nReady = i18n
  .use(lazyLocales)
  .use(LanguageDetector)
  .use(initReactI18next)
  .init({
    resources: { fr: { translation: fr } },
    partialBundledLanguages: true,
    fallbackLng: 'fr',
    supportedLngs: SUPPORTED_LANGUAGES,
    nonExplicitSupportedLngs: true,
    interpolation: { escapeValue: false },
    detection: {
      order: ['localStorage', 'navigator'],
      caches: ['localStorage'],
      lookupLocalStorage: 'tbiblmakina.lang',
    },
  })

i18n.on('languageChanged', applyDocumentDirection)
applyDocumentDirection(i18n.resolvedLanguage ?? 'fr')

export default i18n
