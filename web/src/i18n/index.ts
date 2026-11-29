import i18n from 'i18next'
import LanguageDetector from 'i18next-browser-languagedetector'
import { initReactI18next } from 'react-i18next'
import ar from './locales/ar.json'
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

void i18n
  .use(LanguageDetector)
  .use(initReactI18next)
  .init({
    resources: { fr: { translation: fr }, ar: { translation: ar } },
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
