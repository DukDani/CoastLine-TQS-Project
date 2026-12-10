import { expect, test, type Locator, type Page } from '@playwright/test'

/**
 * US3.1–US3.3 through the browser: a tourist finds an available vehicle and either rides it now and ends the trip
 * at its hub, or books it for later. Ending a trip needs the vehicle's position within 30 m of a hub (BR4), which
 * only the simulator's ten vehicles report; it keeps each one within about 25 m of its hub. The two tests take
 * vehicles from different hubs, so they never pick the same one when they run in parallel.
 */

const PASSWORD = 'correct-horse-battery'
/** Simulated vehicles at Estacao and Porto, for the trip. */
const RIDE_CANDIDATES = ['ES-001', 'ES-002', 'CB-001', 'CB-002']
/** Simulated vehicles at Centro, for the booking. */
const BOOK_CANDIDATES = ['EB-001', 'EB-002', 'ES-003', 'AB-001']

function uniqueEmail(): string {
  return `e2e.ride.${Date.now()}.${Math.floor(Math.random() * 1_000_000)}@example.com`
}

async function signUpAsTourist(page: Page) {
  const birth = new Date()
  birth.setFullYear(birth.getFullYear() - 30)
  await page.goto('/signup')
  await page.getByLabel('Email').fill(uniqueEmail())
  await page.getByLabel('Password').fill(PASSWORD)
  await page.getByLabel('Date of birth').fill(birth.toISOString().slice(0, 10))
  await page.getByRole('button', { name: 'Sign up' }).click()
  await expect(page).toHaveURL('/rides')
}

/** A trip needs a valid pass (BR6); a day pass bought with the sandbox's test card. */
async function buyDayPass(page: Page) {
  await page.goto('/passes')
  await page.getByRole('button', { name: 'Buy day pass' }).click()
  await expect(page.getByRole('status')).toContainText('Day pass bought')
}

function vehicleCard(page: Page, code: string): Locator {
  return page.getByRole('article').filter({ has: page.getByRole('heading', { name: code, exact: true }) })
}

/** US3.1: the first of these vehicles on the list of vehicles available now. */
async function firstAvailable(page: Page, codes: string[]): Promise<{ code: string, card: Locator }> {
  const anyCandidate = codes.map((code) => vehicleCard(page, code)).reduce((one, other) => one.or(other))
  await expect(anyCandidate.first()).toBeVisible()
  for (const code of codes) {
    const card = vehicleCard(page, code)
    if (await card.count() > 0) return { code, card }
  }
  throw new Error(`None of ${codes.join(', ')} is available`)
}

/** The value of a datetime-local input this many minutes from now, in the browser's time zone. */
function localDateTimeIn(minutes: number): string {
  const date = new Date(Date.now() + minutes * 60_000)
  date.setSeconds(0, 0)
  return new Date(date.getTime() - date.getTimezoneOffset() * 60_000).toISOString().slice(0, 16)
}

test('a tourist rides an available vehicle now and ends the trip at its hub', async ({ page }) => {
  await signUpAsTourist(page)
  await buyDayPass(page)
  await page.goto('/rides')

  const { code, card } = await firstAvailable(page, RIDE_CANDIDATES)
  await card.getByRole('button', { name: 'Ride now' }).click()

  const tripInProgress = page.getByText(`Trip in progress · ${code}`)
  await expect(tripInProgress).toBeVisible()
  await expect(card).toHaveCount(0)

  // US3.3: the vehicle is at its hub (BR4), which has space (BR3)
  await page.getByRole('button', { name: 'End trip and lock vehicle' }).click()

  await expect(page.getByRole('status')).toContainText(`Viagem com ${code} terminada`)
  await expect(tripInProgress).toHaveCount(0)
  await expect(page.getByRole('article').filter({ hasText: code }).filter({ hasText: 'Completed' })).toBeVisible()
})

test('a tourist books an available vehicle for later and it is held for them', async ({ page }) => {
  await signUpAsTourist(page)

  const { code, card } = await firstAvailable(page, BOOK_CANDIDATES)
  await card.getByRole('button', { name: 'Book later' }).click()

  // US3.2: a reservation for half an hour from now, which unlocks only from its start time
  await expect(page.getByRole('heading', { name: `Reserve ${code}` })).toBeVisible()
  await page.getByLabel('Starts at').fill(localDateTimeIn(30))
  await page.getByLabel('Ends at').fill(localDateTimeIn(90))
  await page.getByRole('button', { name: 'Confirm booking' }).click()

  await expect(page.getByRole('status')).toContainText(`criada para ${code}`)
  const reservation = page.getByRole('article').filter({ hasText: code }).filter({ hasText: 'BOOKED' })
  await expect(reservation.getByRole('button', { name: 'Available at start time' })).toBeDisabled()
  await expect(card).toHaveCount(0)
})
