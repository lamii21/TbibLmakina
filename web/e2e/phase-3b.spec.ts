import { readFileSync, writeFileSync } from 'node:fs'
import { expect, test, devices, request, type Browser, type Page } from '@playwright/test'

/**
 * Phase 3b : captures du portail opérateur (téléphone) et du back-office (ordinateur), en
 * français et en arabe (RTL), plus le glisser-déposer du Kanban à la souris.
 * Les captures utiles au rapport (liste REPORT_SHOTS) vont dans docs/screenshots/phase-3b/, en
 * WebP encodé par Chromium : aucune dépendance de compression en plus.
 * Les données attendues sont celles du seeder de démo (CAS-PRS-03, OP-0001, OT-2026-000006…).
 */

const SHOTS = '../docs/screenshots/phase-3b'
/** Qualité WebP (0 à 1) : le texte de l'interface reste net, les fichiers 5 à 10 fois plus légers. */
const WEBP_QUALITY = Number(process.env.E2E_WEBP_QUALITY ?? 0.9)
/**
 * Captures gardées pour le rapport. Les autres écrans sont parcourus et vérifiés sans être
 * enregistrés : l'iPhone 13 double le Pixel 7 (Android en priorité), et en arabe on garde les
 * écrans qui montrent le RTL.
 */
const REPORT_SHOTS = new Set([
  ...['fr', 'ar'].flatMap((lang) =>
    ['01-matricule', '02-pin', '03-di-ecran1', '04-di-ecran2', '05-di-ecran3', '06-di-envoyee', '07-mes-demandes'].map(
      (step) => `portal-pixel7-${lang}-${step}`,
    ),
  ),
  'portal-iphone13-fr-02-pin',
  'portal-iphone13-ar-04-di-ecran2',
  ...['01-di-boite-reception', '02-ot-liste', '03-ot-kanban', '04-planning', '05-ot-fiche', '06-ot-fiche-consignation',
    '07-ot-fiche-terminee', '08-kanban-glisser-interdit'].map((s) => `desktop-fr-${s}`),
  ...['01-di-boite-reception', '03-ot-kanban', '04-planning', '06-ot-fiche-consignation'].map((s) => `desktop-ar-${s}`),
])
const LANGS = ['fr', 'ar'] as const
type Lang = (typeof LANGS)[number]
const PASSWORD = process.env.DEMO_PASSWORD ?? 'Demo@2026!'
const PIN = process.env.DEMO_PIN ?? '4739'
const MANAGER = 'khadija.benjelloun@atlas-demo.test'

const locales: Record<Lang, Record<string, unknown>> = {
  fr: JSON.parse(readFileSync('src/i18n/locales/fr.json', 'utf8')),
  ar: JSON.parse(readFileSync('src/i18n/locales/ar.json', 'utf8')),
}
/** Traduction d'une clé simple (sans interpolation) : sélecteurs valables dans les deux langues. */
function tr(lang: Lang, key: string): string {
  const value = key.split('.').reduce<unknown>((node, part) => (node as Record<string, unknown>)?.[part], locales[lang])
  if (typeof value !== 'string') throw new Error(`Missing ${lang} key ${key}`)
  return value
}

const PHONES = { iphone13: devices['iPhone 13'], pixel7: devices['Pixel 7'] }
const DESKTOP = { viewport: { width: 1440, height: 900 }, deviceScaleFactor: 1 }

async function newPage(browser: Browser, lang: Lang, options: Parameters<Browser['newContext']>[0]) {
  // Les descripteurs d'appareils fixent le moteur (WebKit pour l'iPhone) : on garde Chromium,
  // seuls l'écran, la densité, le tactile et l'agent utilisateur sont émulés.
  const rest: Record<string, unknown> = { ...options }
  delete rest.defaultBrowserType
  const context = await browser.newContext({ ...rest, locale: lang === 'ar' ? 'ar-MA' : 'fr-MA', timezoneId: 'Africa/Casablanca' })
  await context.addInitScript((l) => window.localStorage.setItem('tbiblmakina.lang', l), lang)
  return context.newPage()
}

const BASE_URL = process.env.E2E_BASE_URL ?? 'http://localhost:3000'

/** GET authentifié par un contexte HTTP séparé : son cookie de session ne fuit pas dans la page. */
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

/**
 * À la connexion, l'app applique la langue préférée du profil (fr pour les comptes de démo) :
 * on rebascule avec le sélecteur de langue, comme le ferait l'utilisateur.
 */
async function switchLanguage(page: Page, lang: Lang) {
  await page.getByRole('button', { name: lang === 'ar' ? 'العربية' : 'Français', exact: true }).click()
  await expectDirection(page, lang)
}

async function qrTokenOf(code: string) {
  const list = await apiGet<{ content: { code: string; qrToken: string }[] }>(`/api/equipment?size=100&q=${code}`)
  const found = list.content.find((e) => e.code === code)
  if (!found) throw new Error(`${code} not found`)
  return found.qrToken
}

async function workOrderId(number: string) {
  const list = await apiGet<{ content: { id: string; number: string }[] }>('/api/work-orders?size=100')
  const found = list.content.find((o) => o.number === number)
  if (!found) throw new Error(`${number} not found`)
  return found.id
}

/** Une petite « photo » PNG générée par le navigateur (pas de fichier binaire dans le dépôt). */
async function samplePhoto(page: Page) {
  const dataUrl = await page.evaluate(() => {
    const canvas = document.createElement('canvas')
    canvas.width = 640
    canvas.height = 400
    const ctx = canvas.getContext('2d')!
    const gradient = ctx.createLinearGradient(0, 0, 640, 400)
    gradient.addColorStop(0, '#0F2A3D')
    gradient.addColorStop(1, '#5b6b78')
    ctx.fillStyle = gradient
    ctx.fillRect(0, 0, 640, 400)
    ctx.fillStyle = '#F28C28'
    ctx.beginPath()
    ctx.arc(320, 200, 90, 0, Math.PI * 2)
    ctx.fill()
    return canvas.toDataURL('image/png')
  })
  return { name: 'panne.png', mimeType: 'image/png', buffer: Buffer.from(dataUrl.split(',')[1], 'base64') }
}

async function expectDirection(page: Page, lang: Lang) {
  await expect(page.locator('html')).toHaveAttribute('dir', lang === 'ar' ? 'rtl' : 'ltr')
}

/** Réencode une capture PNG en WebP dans une page Chromium vierge (canvas.toDataURL). */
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

async function shot(page: Page, name: string, fullPage = true) {
  if (!REPORT_SHOTS.has(name)) return
  // Pas de 'networkidle' : la cloche interroge l'API toutes les 30 s.
  if (fullPage) {
    await page.evaluate(() => document.fonts.ready)
    await expect(page.locator('.animate-spin')).toHaveCount(0)
    await page.waitForTimeout(400)
  }
  const png = await page.screenshot({ fullPage, animations: 'disabled' })
  writeFileSync(`${SHOTS}/${name}.webp`, await toWebp(page, png))
}

for (const [phone, device] of Object.entries(PHONES)) {
  for (const lang of LANGS) {
    test(`portail ${phone} ${lang} : matricule, PIN, DI en 3 écrans, mes demandes`, async ({ browser }) => {
      const page = await newPage(browser, lang, device)
      const qrToken = await qrTokenOf('CAS-PRS-03')
      const prefix = `portal-${phone}-${lang}`

      await page.goto(`/q/${qrToken}`)
      await expectDirection(page, lang)
      const employeeNumber = page.locator('#employeeNumber')
      await expect(employeeNumber).toBeVisible()
      await shot(page, `${prefix}-01-matricule`)

      await employeeNumber.fill('op-0001')
      await expect(employeeNumber).toHaveValue('OP-0001')
      for (const digit of PIN.slice(0, 2)) await page.getByRole('button', { name: digit, exact: true }).click()
      await shot(page, `${prefix}-02-pin`)
      for (const digit of PIN.slice(2)) await page.getByRole('button', { name: digit, exact: true }).click()

      // Écran 1 : machine à l'arrêt ? urgence.
      await expect(page.getByRole('button', { name: tr('fr', 'portal.wizard.stoppedYes') }).or(page.getByRole('button', { name: tr('ar', 'portal.wizard.stoppedYes') }))).toBeVisible()
      await switchLanguage(page, lang)
      const stoppedYes = page.getByRole('button', { name: tr(lang, 'portal.wizard.stoppedYes') })
      await expect(stoppedYes).toBeVisible()
      await stoppedYes.click()
      await expect(stoppedYes).toHaveAttribute('aria-pressed', 'true')
      await shot(page, `${prefix}-03-di-ecran1`)
      await page.getByRole('button', { name: tr(lang, 'common.next') }).click()

      // Écran 2 : description, photo, depuis quand.
      await page.getByRole('button', { name: `+ ${tr(lang, 'portal.wizard.symptoms.noise')}` }).click()
      await page.getByRole('button', { name: `+ ${tr(lang, 'portal.wizard.symptoms.overheat')}` }).click()
      await page.locator('input[type=file]').setInputFiles(await samplePhoto(page))
      await expect(page.getByRole('img', { name: tr(lang, 'portal.wizard.photoPreview') })).toBeVisible()
      await shot(page, `${prefix}-04-di-ecran2`)
      await page.getByRole('button', { name: tr(lang, 'common.next') }).click()

      // Écran 3 : vérification et envoi.
      await expect(page.getByRole('heading', { name: tr(lang, 'portal.wizard.review') })).toBeVisible()
      await shot(page, `${prefix}-05-di-ecran3`)
      await page.getByRole('button', { name: tr(lang, 'portal.wizard.send') }).click()
      await expect(page.getByRole('status').filter({ hasText: /DI-\d{4}-\d{6}/ })).toBeVisible()
      await shot(page, `${prefix}-06-di-envoyee`)

      await page.getByRole('link', { name: tr(lang, 'portal.myRequests') }).click()
      await expect(page).toHaveURL(/\/portal$/)
      await expect(page.getByText(/DI-\d{4}-\d{6}/).first()).toBeVisible()
      await shot(page, `${prefix}-07-mes-demandes`)
      await page.context().close()
    })
  }
}

async function loginManager(browser: Browser, lang: Lang) {
  const page = await newPage(browser, lang, DESKTOP)
  await page.goto('/login')
  await page.locator('#email').fill(MANAGER)
  await page.locator('#password').fill(PASSWORD)
  await page.getByRole('button', { name: tr(lang, 'auth.login') }).click()
  await expect(page).not.toHaveURL(/\/login/)
  await switchLanguage(page, lang)
  return page
}

for (const lang of LANGS) {
  test(`back-office ${lang} : DI, OT, Kanban, planning, fiche OT`, async ({ browser }) => {
    const page = await loginManager(browser, lang)
    const prefix = `desktop-${lang}`

    await page.goto('/work-requests')
    await expect(page.getByText(/DI-\d{4}-\d{6}/).first()).toBeVisible()
    await shot(page, `${prefix}-01-di-boite-reception`)

    await page.goto('/work-orders?view=list')
    await expect(page.getByRole('table')).toBeVisible()
    await expect(page.getByText('OT-2026-000001').first()).toBeVisible()
    await shot(page, `${prefix}-02-ot-liste`)

    await page.goto('/work-orders?view=kanban')
    const board = page.getByRole('list', { name: tr(lang, 'workOrders.kanban.label') })
    await expect(board).toBeVisible()
    // Clôturé et Annulé masqués par défaut : les 5 colonnes actives tiennent sans défilement.
    await expect(board.locator('section')).toHaveCount(5)
    const fits = () => board.evaluate((el) => el.scrollWidth <= el.clientWidth)
    expect(await fits()).toBe(true)
    await shot(page, `${prefix}-03-ot-kanban`)
    const showFinished = page.getByRole('button', { name: tr(lang, 'workOrders.filters.showFinished') })
    await showFinished.click()
    await expect(board.locator('section')).toHaveCount(7)
    await page.reload()
    await expect(board.locator('section')).toHaveCount(7) // préférence relue depuis localStorage
    await showFinished.click()
    await expect(board.locator('section')).toHaveCount(5)
    expect(await fits()).toBe(true)

    await page.goto('/planning')
    await expect(page.getByText('OT-2026-000001').first()).toBeVisible()
    // Aucune carte (ni son badge) ne déborde de sa cellule jour × technicien.
    const overflowing = await page.locator('td li').evaluateAll((cards) =>
      cards.flatMap((card) => {
        const cell = card.closest('td')!.getBoundingClientRect()
        return [card, ...card.querySelectorAll('*')]
          .filter((el) => {
            const r = el.getBoundingClientRect()
            return r.width > 0 && (r.left < cell.left - 1 || r.right > cell.right + 1)
          })
          .map((el) => `${card.getAttribute('aria-label')}: ${el.textContent?.trim()}`)
      }),
    )
    expect(overflowing).toEqual([])
    await shot(page, `${prefix}-04-planning`)

    const id = await workOrderId('OT-2026-000001')
    await page.goto(`/work-orders/${id}`)
    await expect(page.getByText('OT-2026-000001').first()).toBeVisible()
    // Les onglets Radix suivent le sens de la page (DirectionProvider).
    await expect
      .poll(() => page.getByRole('tablist').evaluate((el) => getComputedStyle(el).direction))
      .toBe(lang === 'ar' ? 'rtl' : 'ltr')
    await shot(page, `${prefix}-05-ot-fiche`)
    await page.goto(`/work-orders/${id}?tab=lockout`)
    await expect(page.getByRole('tabpanel')).toBeVisible()
    await shot(page, `${prefix}-06-ot-fiche-consignation`)

    // Une fiche terminée : rapport et bouton de réouverture.
    const done = await workOrderId('OT-2026-000004')
    await page.goto(`/work-orders/${done}?tab=report`)
    await expect(page.getByRole('tabpanel')).toBeVisible()
    await shot(page, `${prefix}-07-ot-fiche-terminee`)
    await page.context().close()
  })
}

test('Kanban à la souris : une colonne interdite refuse la carte', async ({ browser }) => {
  const page = await loginManager(browser, 'fr')
  await page.goto('/work-orders?view=kanban')
  const column = (status: string) =>
    page.locator('section[role=listitem]').filter({ has: page.getByRole('heading', { name: new RegExp(`^${tr('fr', `workOrders.status.${status}`)}`) }) })
  const cardIn = (status: string, number: string) => column(status).locator('li').filter({ hasText: number })

  async function dragTo(number: string, from: string, to: string) {
    const start = (await cardIn(from, number).boundingBox())!
    const target = (await column(to).boundingBox())!
    await page.mouse.move(start.x + start.width / 2, start.y + start.height / 2)
    await page.mouse.down()
    await page.mouse.move(start.x + start.width / 2 + 20, start.y + start.height / 2, { steps: 4 })
    await page.mouse.move(target.x + Math.min(target.width / 2, 100), target.y + 120, { steps: 15 })
  }

  // OT en cours : seules « En attente de pièce » et « Terminé » sont autorisées (allowedTransitions).
  await expect(cardIn('IN_PROGRESS', 'OT-2026-000002')).toBeVisible()
  await dragTo('OT-2026-000002', 'IN_PROGRESS', 'NEW')
  await expect(column('NEW')).toHaveAttribute('data-state', 'forbidden')
  await expect(column('NEW')).toHaveAttribute('aria-disabled', 'true')
  await expect(column('PLANNED')).toHaveAttribute('data-state', 'forbidden')
  await expect(column('IN_PROGRESS')).toHaveAttribute('data-state', 'current')
  await expect(column('WAITING_PARTS')).toHaveAttribute('data-state', 'allowed')
  await expect(column('DONE')).toHaveAttribute('data-state', 'allowed')
  await shot(page, 'desktop-fr-08-kanban-glisser-interdit', false)
  await page.mouse.up()
  await expect(cardIn('IN_PROGRESS', 'OT-2026-000002')).toBeVisible()
  await expect(column('NEW').getByText('OT-2026-000002')).toHaveCount(0)
  await expect(page.getByRole('dialog')).toHaveCount(0)

  // Nouveau → Terminé : refusé aussi (allowedTransitions = Planifié, Annulé).
  await dragTo('OT-2026-000006', 'NEW', 'DONE')
  await expect(column('DONE')).toHaveAttribute('data-state', 'forbidden')
  await page.mouse.up()
  await expect(cardIn('NEW', 'OT-2026-000006')).toHaveCount(1)
  await expect(page.getByRole('dialog')).toHaveCount(0)

  // Rien n'a été envoyé à l'API : les statuts n'ont pas changé.
  const list = await apiGet<{ content: { number: string; status: string }[] }>('/api/work-orders?size=100')
  const status = (n: string) => list.content.find((o) => o.number === n)?.status
  expect(status('OT-2026-000002')).toBe('IN_PROGRESS')
  expect(status('OT-2026-000006')).toBe('NEW')
  await page.context().close()
})
