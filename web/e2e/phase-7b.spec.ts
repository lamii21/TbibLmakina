import { randomUUID } from 'node:crypto'
import { mkdirSync, readFileSync, writeFileSync } from 'node:fs'
import { expect, request, test, type Browser, type Page } from '@playwright/test'

/**
 * Phase 7b-2 : page des conflits de synchronisation (ADR 0015), en français et en arabe (RTL).
 * Les conflits sont créés par l'API comme le téléphone d'Imane les envoie (version et valeurs de base
 * lues avant la saisie hors ligne) : un champ du rapport modifié des deux côtés, puis un OT annulé au
 * bureau pendant qu'Imane le démarrait et y saisissait un temps. Khadija (responsable) tranche depuis
 * la page. Chaque exécution crée ses propres OT : une démo fraîche n'est pas indispensable.
 */

const SHOTS = '../docs/screenshots/phase-7b'
const WEBP_QUALITY = Number(process.env.E2E_WEBP_QUALITY ?? 0.9)
type Lang = 'fr' | 'ar'
const PASSWORD = process.env.DEMO_PASSWORD ?? 'Demo@2026!'
const MANAGER = 'khadija.benjelloun@atlas-demo.test'
const TECHNICIAN = 'imane.berrada@atlas-demo.test'
const BASE_URL = process.env.E2E_BASE_URL ?? 'http://localhost:3000'
const DESKTOP = { viewport: { width: 1440, height: 900 }, deviceScaleFactor: 1 }

// Réponses JSON lues champ par champ : un typage complet n'apporterait rien ici.
// eslint-disable-next-line @typescript-eslint/no-explicit-any
type Call = (method: string, path: string, data?: unknown) => Promise<any>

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
async function withApi<T>(
  email: string,
  fn: (call: Call) => Promise<T>,
  extraHeaders: Record<string, string> = {},
) {
  const api = await request.newContext({ baseURL: BASE_URL })
  try {
    const login = await api.post('/api/auth/login', { data: { email, password: PASSWORD } })
    expect(login.ok()).toBeTruthy()
    const { accessToken } = (await login.json()) as { accessToken: string }
    const call = async (method: string, path: string, data?: unknown) => {
      const response = await api.fetch(path, { method, data, headers: { Authorization: `Bearer ${accessToken}`, ...extraHeaders } })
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

interface Setup {
  fieldOrder: string
  fieldConflict: string
  cancelledOrder: string
  cancelledConflict: string
  lateConflict: string
}

const mobile = { 'X-Client': 'mobile' }

async function createOrder(office: Call, equipmentId: string, technicianId: string, title: string): Promise<string> {
  const created = await office('POST', '/api/work-orders', {
    equipmentId,
    type: 'CORRECTIVE',
    title: `${title} ${new Date().toISOString()}`,
    plannedStart: new Date(Date.now() + 2 * 3600_000).toISOString(),
    estimatedMinutes: 30,
    technicianIds: [technicianId],
  })
  return created.summary.id
}
const versionOf = async (office: Call, id: string): Promise<number> => (await office('GET', `/api/work-orders/${id}`)).summary.version

/** Les deux situations, telles que le téléphone d'Imane les rejoue au retour du réseau. */
async function setup(): Promise<Setup> {
  const imane = await withApi(TECHNICIAN, (call) => call('GET', '/api/auth/me'))
  return withApi(MANAGER, async (office) => {
    const machines = await office('GET', `/api/equipment?siteId=${imane.site.id}&size=100`)
    const machine = machines.content.find((e: { criticality: string }) => e.criticality !== 'A')
    expect(machine, 'équipement sans consignation').toBeDefined()

    // 1. Compte rendu écrit au bureau pendant qu'Imane écrivait le sien hors ligne.
    const fieldOrder = await createOrder(office, machine.id, imane.id, 'Fuite vérin (conflit de rapport)')
    await withApi(TECHNICIAN, async (tech) => {
      await tech('POST', `/api/work-orders/${fieldOrder}/transitions`, { to: 'IN_PROGRESS', version: await versionOf(office, fieldOrder) })
    })
    await office('PUT', `/api/work-orders/${fieldOrder}/report`, {
      actionReport: 'Vérin remplacé par le bureau', version: await versionOf(office, fieldOrder),
    })
    await withApi(TECHNICIAN, (tech) => tech('PUT', `/api/work-orders/${fieldOrder}/report`, {
      actionReport: 'Joint du vérin changé, fuite résolue', version: 0, base: {}, operationId: randomUUID(),
    }), mobile)

    // 2. OT annulé au bureau pendant qu'Imane le démarrait et y passait 20 min.
    const cancelledOrder = await createOrder(office, machine.id, imane.id, 'Courroie convoyeur (annulé au bureau)')
    const base = await versionOf(office, cancelledOrder)
    await office('POST', `/api/work-orders/${cancelledOrder}/transitions`, { to: 'CANCELLED', comment: 'Doublon supposé', version: base })
    await withApi(TECHNICIAN, async (tech) => {
      await tech('POST', `/api/work-orders/${cancelledOrder}/transitions`, {
        to: 'IN_PROGRESS', version: base, baseVersion: base, operationId: randomUUID(),
        occurredAt: new Date(Date.now() - 30 * 60_000).toISOString(),
      })
      await tech('POST', `/api/work-orders/${cancelledOrder}/labor`, {
        id: randomUUID(),
        startedAt: new Date(Date.now() - 30 * 60_000).toISOString(),
        finishedAt: new Date(Date.now() - 10 * 60_000).toISOString(),
      })
    }, mobile)

    const conflicts = async (wo: string) => (await office('GET', `/api/sync-conflicts?workOrderId=${wo}`)).content
    const [field] = await conflicts(fieldOrder)
    const both = await conflicts(cancelledOrder)
    const cancelled = both.find((c: { kind: string }) => c.kind === 'CANCELLED_WORK')
    const late = both.find((c: { kind: string }) => c.kind === 'LATE_ADDITION')
    expect(field?.kind).toBe('FIELD')
    expect(cancelled?.linkedAdditions).toBe(1)
    return { fieldOrder, fieldConflict: field.id, cancelledOrder, cancelledConflict: cancelled.id, lateConflict: late.id }
  })
}

test('conflits (fr) : champ gardé au bureau, OT annulé réactivé avec son ajout lié', async ({ browser }) => {
  const s = await setup()
  const page = await loggedIn(browser, MANAGER, 'fr')

  // Pastille et page des conflits ouverts.
  await expect(page.getByRole('link', { name: /Conflits de synchronisation \(\d+ ouverts?\)/ })).toBeVisible()
  await page.goto(`/work-orders/${s.cancelledOrder}`)
  await expect(page.getByText(/conflits de synchronisation ouverts sur cet OT/)).toBeVisible()
  await shot(page, 'desktop-fr-01-bandeau-ot')
  await page.getByRole('link', { name: tr('fr', 'syncConflicts.bannerLink') }).click()
  await expect(page.getByRole('heading', { name: tr('fr', 'syncConflicts.title'), level: 1 })).toBeVisible()
  await expect(page.getByRole('row')).toHaveCount(3)
  await shot(page, 'desktop-fr-02-liste-ot')

  // Champ du rapport : valeurs lue, saisie et bureau ; on garde le bureau.
  await page.goto(`/sync-conflicts?open=${s.fieldConflict}`)
  await expect(page.getByText('Joint du vérin changé, fuite résolue')).toBeVisible()
  await shot(page, 'desktop-fr-03-champ')
  await page.getByRole('button', { name: tr('fr', 'syncConflicts.resolutions.KEEP_SERVER') }).click()
  await expect(page.getByText(/Garder la version du bureau — /)).toBeVisible()

  // OT annulé : commentaire exigé, l'ajout lié est annoncé puis tranché avec l'annulation.
  await page.goto(`/sync-conflicts?open=${s.cancelledConflict}`)
  await expect(page.getByText(/Conserve aussi 1 ajout lié/)).toBeVisible()
  await page.getByRole('button', { name: tr('fr', 'syncConflicts.resolutions.TAKE_MOBILE') }).click()
  await expect(page.getByText(tr('fr', 'errors.reasons.COMMENT_REQUIRED'))).toBeVisible()
  await expect(page.getByLabel(tr('fr', 'syncConflicts.comment'))).toHaveAttribute('aria-invalid', 'true')
  await shot(page, 'desktop-fr-04-annulation-commentaire')
  await page.getByLabel(tr('fr', 'syncConflicts.comment')).fill('Intervention réelle, le doublon était une erreur')
  await page.getByRole('button', { name: tr('fr', 'syncConflicts.resolutions.TAKE_MOBILE') }).click()
  await expect(page.getByText(/Appliquer la saisie du technicien — /)).toBeVisible()

  const after = await withApi(MANAGER, async (office) => ({
    order: await office('GET', `/api/work-orders/${s.cancelledOrder}`),
    late: await office('GET', `/api/sync-conflicts/${s.lateConflict}`),
  }))
  expect(after.order.summary.status).toBe('IN_PROGRESS')
  expect(after.late.status).toBe('RESOLVED')
  expect(after.late.resolution).toBe('TAKE_MOBILE')
  expect(after.late.resolutionComment).toBe("Suite à la réactivation de l'OT")

  await page.goto(`/sync-conflicts?open=${s.lateConflict}`)
  await expect(page.getByText(/Suite à la réactivation de l'OT/)).toBeVisible()
  await shot(page, 'desktop-fr-05-ajout-lie-tranche')
  await page.context().close()
})

test('conflits (ar) : page en RTL, codes isolés en LTR', async ({ browser }) => {
  const s = await setup()
  const page = await loggedIn(browser, MANAGER, 'ar')
  await page.goto('/sync-conflicts')
  await expect(page.getByRole('heading', { name: tr('ar', 'syncConflicts.title'), level: 1 })).toBeVisible()
  await expect(page.locator('bdi[dir="ltr"]').first()).toBeVisible()
  await shot(page, 'desktop-ar-01-liste')
  await page.goto(`/sync-conflicts?open=${s.cancelledConflict}`)
  await expect(page.getByRole('button', { name: tr('ar', 'syncConflicts.resolutions.TAKE_MOBILE') })).toBeVisible()
  await shot(page, 'desktop-ar-02-annulation')
  await page.goto(`/sync-conflicts?open=${s.lateConflict}`)
  await expect(page.getByText(tr('ar', 'syncConflicts.causes.CANCELLED'))).toBeVisible()
  await shot(page, 'desktop-ar-03-ajout-tardif')
  await page.context().close()
})
