import { mkdirSync, readFileSync, writeFileSync } from 'node:fs'
import { expect, request, test, type Browser, type Page } from '@playwright/test'

/**
 * Phase 4b : captures et contrôles de rendu du préventif (liste, fiche, formulaire avec gamme,
 * calendrier de charge), de la courbe d'un compteur et des alertes de seuil, en français et en
 * arabe (RTL). Données attendues : seeder de démo (plan en retard sur CAS-PRS-02, seuil de
 * température à 60 °C sur CAS-PRS-01) et simulateur IoT (profil Compose « iot »).
 */

const SHOTS = '../docs/screenshots/phase-4b'
const WEBP_QUALITY = Number(process.env.E2E_WEBP_QUALITY ?? 0.9)
const LANGS = ['fr', 'ar'] as const
type Lang = (typeof LANGS)[number]
const PASSWORD = process.env.DEMO_PASSWORD ?? 'Demo@2026!'
const MANAGER = 'khadija.benjelloun@atlas-demo.test'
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

async function apiGet<T>(path: string): Promise<T> {
  const api = await request.newContext({ baseURL: BASE_URL })
  try {
    const login = await api.post('/api/auth/login', { data: { email: MANAGER, password: PASSWORD } })
    expect(login.ok()).toBeTruthy()
    const { accessToken } = (await login.json()) as { accessToken: string }
    const response = await api.get(path, { headers: { Authorization: `Bearer ${accessToken}` } })
    expect(response.ok()).toBeTruthy()
    return (await response.json()) as T
  } finally {
    await api.dispose()
  }
}

async function loggedIn(browser: Browser, lang: Lang): Promise<Page> {
  const context = await browser.newContext({ ...DESKTOP, locale: lang === 'ar' ? 'ar-MA' : 'fr-MA', timezoneId: 'Africa/Casablanca' })
  const page = await context.newPage()
  await page.goto('/login')
  await page.locator('#email').fill(MANAGER)
  await page.locator('#password').fill(PASSWORD)
  await page.locator('button[type="submit"]').click()
  await expect(page).not.toHaveURL(/\/login/)
  // Le profil de démo est en français : on rebascule comme le ferait l'utilisateur.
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

/** Appels de préparation (responsable) par un contexte HTTP séparé. */
// Réponses JSON de préparation lues champ par champ : un typage complet n'apporterait rien ici.
// eslint-disable-next-line @typescript-eslint/no-explicit-any
async function withApi<T>(fn: (call: (method: string, path: string, data?: unknown) => Promise<any>) => Promise<T>) {
  const api = await request.newContext({ baseURL: BASE_URL })
  try {
    const login = await api.post('/api/auth/login', { data: { email: MANAGER, password: PASSWORD } })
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

/**
 * OT préventif en cours sur un équipement non critique (pas de consignation) : celui qui existe
 * déjà, sinon généré depuis un plan, planifié puis démarré.
 */
async function preventiveOrderInProgress(): Promise<string> {
  return withApi(async (call) => {
    const running = await call('GET', '/api/work-orders?type=PREVENTIVE&status=IN_PROGRESS&size=20')
    if (running.content.length > 0) return running.content[0].id as string
    const plans = (await call('GET', '/api/preventive-plans?size=50')).content as {
      id: string; openWorkOrder: unknown; equipment: { id: string }
    }[]
    for (const plan of plans) {
      if (plan.openWorkOrder) continue
      if ((await call('GET', `/api/equipment/${plan.equipment.id}`)).criticality === 'A') continue
      const { workOrder } = await call('POST', `/api/preventive-plans/${plan.id}/generate`)
      let detail = await call('GET', `/api/work-orders/${workOrder.id}`)
      if (detail.summary.status === 'NEW') {
        const technicians = await call('GET', '/api/technicians')
        detail = await call('PUT', `/api/work-orders/${workOrder.id}/schedule`, {
          plannedStart: new Date(Date.now() + 3_600_000).toISOString(), technicianIds: [technicians[0].id], version: detail.summary.version,
        })
      }
      await call('POST', `/api/work-orders/${workOrder.id}/transitions`, { to: 'IN_PROGRESS', version: detail.summary.version })
      return workOrder.id as string
    }
    throw new Error('Aucun plan préventif disponible sur un équipement non critique')
  })
}

async function equipmentId(code: string) {
  const list = await apiGet<{ content: { id: string; code: string }[] }>(`/api/equipment?size=100&q=${code}`)
  const found = list.content.find((e) => e.code === code)
  expect(found, code).toBeDefined()
  return found!.id
}

for (const lang of LANGS) {
  test(`préventif ${lang} : liste, fiche, formulaire, calendrier`, async ({ browser }) => {
    const page = await loggedIn(browser, lang)
    const prefix = `desktop-${lang}`

    await page.getByRole('link', { name: tr(lang, 'nav.preventive') }).click()
    await expect(page.getByRole('heading', { name: tr(lang, 'preventive.title') })).toBeVisible()
    await expect(page.getByRole('row').nth(1)).toBeVisible()
    await shot(page, `${prefix}-01-plans`)

    // Plan en retard de la démo (CAS-PRS-02) : badge rouge et retard en jours.
    await page.getByRole('checkbox', { name: tr(lang, 'preventive.filters.overdueOnly') }).check()
    const overdueRow = page.getByRole('row').filter({ hasText: 'CAS-PRS-02' }).first()
    await expect(overdueRow.getByText(tr(lang, 'preventive.due.overdue'), { exact: true })).toBeVisible()
    await overdueRow.getByRole('link').first().click()
    await expect(page.getByRole('heading', { name: tr(lang, 'preventive.sections.routine') })).toBeVisible()
    await shot(page, `${prefix}-02-plan-fiche`)

    await page.goto('/preventive/new')
    await page.getByRole('radio', { name: new RegExp(tr(lang, 'preventive.trigger.MIXED')) }).check()
    for (const type of ['CHECK', 'MEASURE', 'PHOTO'] as const) {
      await page.getByRole('button', { name: tr(lang, `preventive.routine.add.${type}`), exact: true }).click()
    }
    const labels = page.getByRole('list', { name: tr(lang, 'preventive.sections.routine') }).locator('input[maxlength="300"]')
    await labels.nth(0).fill(lang === 'fr' ? 'Contrôler le serrage des colliers' : 'التحقق من شد المشابك')
    await labels.nth(1).fill(lang === 'fr' ? 'Température du palier' : 'حرارة المحمل')
    await labels.nth(2).fill(lang === 'fr' ? 'Photo du filtre' : 'صورة المرشح')
    // Glisser-déposer au clavier : la photo passe en tête (Espace, flèche haut ×2, Espace).
    const handle = page.locator('button[aria-roledescription]').nth(2)
    // dnd-kit mesure les étapes entre deux touches : une courte pause après chacune.
    await handle.focus()
    for (const key of ['Space', 'ArrowUp', 'ArrowUp', 'Space']) {
      await page.keyboard.press(key)
      await page.waitForTimeout(200)
    }
    await expect(labels.nth(0)).toHaveValue(lang === 'fr' ? 'Photo du filtre' : 'صورة المرشح')
    await shot(page, `${prefix}-03-plan-formulaire`)

    await page.goto('/preventive/forecast')
    await expect(page.getByRole('heading', { name: tr(lang, 'preventive.forecast.title'), level: 1 })).toBeVisible()
    await expect(page.locator('table')).toHaveCount(3)
    await shot(page, `${prefix}-04-calendrier`)
    await page.context().close()
  })

  test(`équipement ${lang} : onglet préventif, courbe et alertes`, async ({ browser }) => {
    const page = await loggedIn(browser, lang)
    const prefix = `desktop-${lang}`
    const id = await equipmentId('CAS-PRS-01')

    await page.goto(`/equipment/${id}?tab=preventive`)
    await expect(page.getByRole('tab', { name: tr(lang, 'equipment.tabs.preventive') })).toHaveAttribute('aria-selected', 'true')
    await expect(page.getByRole('row').nth(1)).toBeVisible()
    await shot(page, `${prefix}-05-equipement-preventif`)

    await page.goto(`/equipment/${id}?tab=meters`)
    // Carte du compteur relié à la mesure MQTT « temperature » (la plus petite qui la contient).
    const temperature = page.locator('[data-slot="card"], .rounded-lg').filter({ hasText: 'temperature' })
      .filter({ has: page.getByRole('button', { name: tr(lang, 'equipment.meters.chart.show') }) }).last()
    await temperature.getByRole('button', { name: tr(lang, 'equipment.meters.chart.show') }).click()
    await expect(page.locator('.recharts-surface').first()).toBeVisible()
    await expect(page.getByText(/60/).first()).toBeVisible()
    await shot(page, `${prefix}-06-compteur-courbe`)

    await page.getByRole('link', { name: tr(lang, 'nav.alerts'), exact: true }).click()
    await expect(page.getByRole('heading', { name: tr(lang, 'alerts.title') })).toBeVisible()
    await shot(page, `${prefix}-07-alertes`)
    await page.context().close()
  })
}

test('gamme sur l’OT (fr) : mesure hors seuil en rouge et DI depuis l’étape', async ({ browser }) => {
  const id = await preventiveOrderInProgress()
  const page = await loggedIn(browser, 'fr')
  await page.goto(`/work-orders/${id}?tab=routine`)
  await expect(page.getByRole('heading', { name: tr('fr', 'workOrders.routine.title') })).toBeVisible()

  // Première étape de mesure avec un maximum : on saisit une valeur au-dessus.
  const tasks = await withApi((call) => call('GET', `/api/work-orders/${id}/tasks`))
  const measure = (tasks as { type: string; label: string; maxValue: number | null; minValue: number | null }[])
    .find((t) => t.type === 'MEASURE' && (t.maxValue !== null || t.minValue !== null))
  expect(measure, 'étape de mesure avec seuil').toBeDefined()
  const value = measure!.maxValue !== null ? measure!.maxValue + 10 : measure!.minValue! - 10
  const input = page.getByRole('textbox', { name: measure!.label })
  await input.fill(String(value).replace('.', ','))
  await input.locator('xpath=ancestor::form[1]').getByRole('button', { name: tr('fr', 'common.save') }).click()
  await expect(input).toHaveAttribute('aria-invalid', 'true')
  await expect(page.getByText(tr('fr', 'workOrders.routine.outOfRange'), { exact: true })).toBeVisible()
  await shot(page, 'desktop-fr-08-ot-gamme-hors-seuil')

  // Un second passage réutilise le même OT : on compte les DI déjà reliées aux étapes.
  const requestLinks = page.getByRole('link', { name: /DI-\d{4}-\d{6}/ })
  const before = await requestLinks.count()
  await page.getByRole('button', { name: tr('fr', 'workOrders.routine.signal') }).first().click()
  await expect(page.getByRole('dialog')).toBeVisible()
  await page.getByRole('dialog').getByRole('button', { name: tr('fr', 'signalRequest.submit') }).click()
  await expect(requestLinks).toHaveCount(before + 1)
  await page.context().close()
})
