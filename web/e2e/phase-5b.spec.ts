import { mkdirSync, readFileSync, writeFileSync } from 'node:fs'
import { expect, request, test, type Browser, type Page } from '@playwright/test'

/**
 * Phase 5b : scénario du stock de bout en bout, en français et en arabe (RTL).
 * Imane (technicienne affectée) sort 2 cartouches GRS-BRO-400 sur l'OT en cours « Roulements de
 * broche tour bi-broche » (CAS-TRN-03) → le stock passe de 4 à 2, sous le seuil de 3 → le coût
 * des pièces de l'OT augmente → Nadia (magasinière) reçoit l'alerte et trouve la DA automatique.
 * Données attendues : démo fraîche (`scripts/demo-reset`), le scénario consomme le stock de la pièce.
 */

const SHOTS = '../docs/screenshots/phase-5b'
const WEBP_QUALITY = Number(process.env.E2E_WEBP_QUALITY ?? 0.9)
const LANGS = ['fr', 'ar'] as const
type Lang = (typeof LANGS)[number]
const PASSWORD = process.env.DEMO_PASSWORD ?? 'Demo@2026!'
const MANAGER = 'khadija.benjelloun@atlas-demo.test'
const TECHNICIAN = 'imane.berrada@atlas-demo.test'
const STOREKEEPER = 'nadia.fassi@atlas-demo.test'
const PART = 'GRS-BRO-400'
const ORDER_TITLE = 'Roulements de broche tour bi-broche'
const BASE_URL = process.env.E2E_BASE_URL ?? 'http://localhost:3000'
const DESKTOP = { viewport: { width: 1440, height: 900 }, deviceScaleFactor: 1 }

const locales: Record<Lang, Record<string, unknown>> = {
  fr: JSON.parse(readFileSync('src/i18n/locales/fr.json', 'utf8')),
  ar: JSON.parse(readFileSync('src/i18n/locales/ar.json', 'utf8')),
}
function tr(lang: Lang, key: string): string {
  const value = key.split('.').reduce<unknown>((node, part) => (node as Record<string, unknown>)?.[part], locales[lang])
  if (typeof value !== 'string') throw new Error(`Missing ${lang} key ${key}`)
  return value
}

/** Appels de préparation et de vérification par un contexte HTTP séparé, au nom d'un compte de démo. */
// Réponses JSON lues champ par champ : un typage complet n'apporterait rien ici.
// eslint-disable-next-line @typescript-eslint/no-explicit-any
async function withApi<T>(email: string, fn: (call: (method: string, path: string, data?: unknown) => Promise<any>) => Promise<T>) {
  const api = await request.newContext({ baseURL: BASE_URL })
  try {
    const login = await api.post('/api/auth/login', { data: { email, password: PASSWORD } })
    expect(login.ok()).toBeTruthy()
    const { accessToken } = (await login.json()) as { accessToken: string }
    const call = async (method: string, path: string, data?: unknown) => {
      const response = await api.fetch(path, { method, data, headers: { Authorization: `Bearer ${accessToken}` } })
      expect(response.ok(), `${method} ${path} ${await response.text()}`).toBeTruthy()
      return response.json()
    }
    return await fn(call)
  } finally {
    await api.dispose()
  }
}

async function loggedIn(browser: Browser, email: string, lang: Lang): Promise<Page> {
  const context = await browser.newContext({ ...DESKTOP, locale: lang === 'ar' ? 'ar-MA' : 'fr-MA', timezoneId: 'Africa/Casablanca' })
  const page = await context.newPage()
  await page.goto('/login')
  await page.locator('#email').fill(email)
  await page.locator('#password').fill(PASSWORD)
  await page.locator('button[type="submit"]').click()
  await expect(page).not.toHaveURL(/\/login/)
  if (lang === 'ar') await page.getByRole('button', { name: 'العربية', exact: true }).click()
  await expect(page.locator('html')).toHaveAttribute('dir', lang === 'ar' ? 'rtl' : 'ltr')
  return page
}

async function toWebp(page: Page, png: Buffer): Promise<Buffer> {
  const context = await page.context().browser()!.newContext()
  try {
    const encoder = await context.newPage()
    const base64 = await encoder.evaluate(
      async ({ src, quality }) => {
        const image = new Image()
        image.src = src
        await image.decode()
        const canvas = document.createElement('canvas')
        canvas.width = image.naturalWidth
        canvas.height = image.naturalHeight
        canvas.getContext('2d')!.drawImage(image, 0, 0)
        return canvas.toDataURL('image/webp', quality).split(',')[1]!
      },
      { src: `data:image/png;base64,${png.toString('base64')}`, quality: WEBP_QUALITY },
    )
    return Buffer.from(base64, 'base64')
  } finally {
    await context.close()
  }
}

async function shot(page: Page, name: string) {
  await page.evaluate(() => document.fonts.ready)
  await expect(page.locator('.animate-spin')).toHaveCount(0)
  await page.waitForTimeout(400)
  mkdirSync(SHOTS, { recursive: true })
  const png = await page.screenshot({ fullPage: true, animations: 'disabled' })
  writeFileSync(`${SHOTS}/${name}.webp`, await toWebp(page, png))
}

interface Snapshot {
  partId: string
  available: number
  minStock: number
  orderId: string
  partsCost: number
}

/** État de la pièce (magasinière) et coût des pièces de l'OT (responsable). */
async function snapshot(): Promise<Snapshot> {
  const part = await withApi(STOREKEEPER, (call) => call('GET', `/api/parts/by-reference/${PART}`))
  const order = await withApi(MANAGER, async (call) => {
    const list = await call('GET', '/api/work-orders?status=IN_PROGRESS&size=100')
    const found = list.content.find((o: { title: string }) => o.title === ORDER_TITLE)
    expect(found, ORDER_TITLE).toBeDefined()
    return call('GET', `/api/work-orders/${found.id}/parts`)
  })
  return { partId: part.id, available: part.quantityAvailable, minStock: part.minStock, orderId: order.workOrderId, partsCost: order.partsCost }
}

test('sortie de pièce (fr) : stock en baisse, coût de l’OT en hausse, alerte au magasinier', async ({ browser }) => {
  const before = await snapshot()
  expect(before.available, `${PART} doit être au-dessus de son seuil : relancer scripts/demo-reset`).toBeGreaterThan(before.minStock)
  const quantity = before.available - before.minStock + 1

  // 1. La technicienne sort la pièce depuis l'onglet Pièces de son OT (pièces compatibles proposées d'abord).
  const tech = await loggedIn(browser, TECHNICIAN, 'fr')
  await tech.goto(`/work-orders/${before.orderId}?tab=parts`)
  await expect(tech.getByRole('tab', { name: tr('fr', 'workOrders.tabs.parts') })).toHaveAttribute('aria-selected', 'true')
  await shot(tech, 'desktop-fr-01-ot-pieces-technicien')
  await tech.getByRole('button', { name: tr('fr', 'workOrders.parts.add') }).click()
  const dialog = tech.getByRole('dialog')
  await dialog.getByRole('option').filter({ hasText: PART }).getByRole('button').click()
  await dialog.getByRole('textbox', { name: /Quantité/ }).fill(String(quantity))
  await shot(tech, 'desktop-fr-02-ot-sortie')
  await dialog.getByRole('button', { name: tr('fr', 'workOrders.parts.actions.issue') }).click()
  await expect(dialog).toBeHidden()
  await expect(tech.getByRole('link', { name: PART })).toBeVisible()
  await tech.context().close()

  // 2. Le stock a baissé et le coût des pièces de l'OT a augmenté.
  const after = await snapshot()
  expect(after.available).toBe(before.available - quantity)
  expect(after.available).toBeLessThan(after.minStock)
  expect(after.partsCost).toBeGreaterThan(before.partsCost)

  const manager = await loggedIn(browser, MANAGER, 'fr')
  await manager.goto(`/work-orders/${before.orderId}?tab=parts`)
  await expect(manager.getByTestId('parts-cost')).toBeVisible()
  await shot(manager, 'desktop-fr-03-ot-cout-pieces')
  await manager.context().close()

  // 3. La magasinière est prévenue et trouve la pièce dans les alertes, avec sa DA automatique.
  const keeper = await loggedIn(browser, STOREKEEPER, 'fr')
  await keeper.getByRole('button', { name: /Notifications/ }).click()
  await expect(keeper.getByRole('region', { name: tr('fr', 'notifications.title') }).getByText(new RegExp(`${PART} sous le seuil`)).first()).toBeVisible()
  await shot(keeper, 'desktop-fr-04-notification-seuil')
  await keeper.keyboard.press('Escape')
  await keeper.getByRole('link', { name: tr('fr', 'nav.stockAlerts') }).click()
  const row = keeper.getByRole('row').filter({ hasText: PART })
  await expect(row.getByRole('link', { name: /DA-\d{4}-\d{6}/ })).toBeVisible()
  await shot(keeper, 'desktop-fr-05-alertes-stock')
  await keeper.context().close()
})

for (const lang of LANGS) {
  test(`magasin ${lang} : catalogue, fiche pièce, réception, demandes d'achat`, async ({ browser }) => {
    const page = await loggedIn(browser, STOREKEEPER, lang)
    const prefix = `desktop-${lang}`

    await page.getByRole('link', { name: tr(lang, 'nav.parts') }).click()
    await expect(page.getByRole('heading', { name: tr(lang, 'stock.parts.title'), level: 1 })).toBeVisible()
    await expect(page.getByRole('row').nth(1)).toBeVisible()
    await shot(page, `${prefix}-06-catalogue`)

    await page.getByRole('searchbox').fill(PART)
    await page.getByRole('link', { name: PART }).click()
    await expect(page.getByTestId('figure-available')).toBeVisible()
    await shot(page, `${prefix}-07-fiche-piece`)
    await page.getByRole('tab', { name: tr(lang, 'stock.tabs.reorder') }).click()
    await expect(page.getByTestId('reorder-formula')).toContainText('=')
    await shot(page, `${prefix}-08-point-de-commande`)

    await page.getByRole('button', { name: tr(lang, 'stock.inventory.action') }).click()
    await page.getByRole('dialog').getByRole('textbox').first().fill('1')
    await expect(page.getByRole('dialog').getByRole('status')).toBeVisible()
    await shot(page, `${prefix}-09-inventaire`)
    await page.keyboard.press('Escape')

    await page.goto('/stock/receipts')
    await page.getByRole('textbox', { name: tr(lang, 'stock.receipts.reference') }).fill(PART)
    await page.keyboard.press('Enter')
    await expect(page.getByRole('textbox', { name: new RegExp(tr(lang, 'stock.receipts.unitCost').replace(/[()]/g, '.')) })).toBeVisible()
    await shot(page, `${prefix}-10-reception`)

    await page.getByRole('link', { name: tr(lang, 'nav.purchaseRequests') }).click()
    await expect(page.getByRole('row').nth(1)).toBeVisible()
    await shot(page, `${prefix}-11-demandes-achat`)
    await page.context().close()
  })
}
