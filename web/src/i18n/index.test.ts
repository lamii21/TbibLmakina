import { afterEach, describe, expect, it } from 'vitest'
import i18n from '@/i18n'

describe('i18n : arabe chargé à la demande', () => {
  afterEach(async () => {
    await i18n.changeLanguage('fr')
  })

  it("charge l'arabe au premier changement de langue et passe la page en RTL", async () => {
    await i18n.changeLanguage('ar')
    expect(i18n.hasResourceBundle('ar', 'translation')).toBe(true)
    expect(i18n.t('nav.stock')).toBe('المخزون')
    expect(document.documentElement.dir).toBe('rtl')
  })

  it('garde le français embarqué comme langue de repli', async () => {
    await i18n.changeLanguage('fr')
    expect(i18n.t('nav.stock')).toBe('Stock')
    expect(document.documentElement.dir).toBe('ltr')
  })
})
