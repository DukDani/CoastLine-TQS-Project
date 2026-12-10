import { expect, test, type Page } from '@playwright/test'

/**
 * US1.1 through the browser: a tourist signs up, is logged in, sees the fleet, logs out and in again.
 * Every test creates its own account (unique email), so tests do not depend on each other or on earlier runs.
 */

const PASSWORD = 'correct-horse-battery'

function uniqueEmail(): string {
  return `e2e.${Date.now()}.${Math.floor(Math.random() * 1_000_000)}@example.com`
}

/** A date of birth (YYYY-MM-DD) for someone who is this many years old today. */
function bornYearsAgo(years: number): string {
  const date = new Date()
  date.setFullYear(date.getFullYear() - years)
  return date.toISOString().slice(0, 10)
}

async function signUp(page: Page, email: string, age: number) {
  await page.goto('/signup')
  await page.getByLabel('Email').fill(email)
  await page.getByLabel('Password').fill(PASSWORD)
  await page.getByLabel('Date of birth').fill(bornYearsAgo(age))
  await page.getByRole('button', { name: 'Sign up' }).click()
}

test('a new tourist signs up, is logged in and sees the fleet', async ({ page }) => {
  const email = uniqueEmail()
  const availableResponsePromise = page.waitForResponse((response) =>
    response.url().includes('/api/vehicles/available') && response.request().method() === 'GET')

  await signUp(page, email, 30)

  await expect(page).toHaveURL('/rides')
  await expect(page.getByRole('heading', { name: 'Your next ride starts here.' })).toBeVisible()
  await expect(page.getByText(email)).toBeVisible()

  const availableResponse = await availableResponsePromise
  const publicVehicles = await availableResponse.json() as Array<Record<string, unknown>>
  expect(availableResponse.status()).toBe(200)
  expect(publicVehicles.length).toBeGreaterThan(0)
  for (const vehicle of publicVehicles) {
    expect(Object.keys(vehicle).sort()).toEqual(['code', 'hubCode', 'type'])
  }
  const internalFleetResponse = await page.evaluate(async () => fetch('/api/vehicles', {
    headers: { Authorization: `Bearer ${localStorage.getItem('coastline.accessToken')}` },
  }).then((response) => response.status))
  expect(internalFleetResponse).toBe(403)
  const fleetCountsResponse = await page.evaluate(async () => fetch('/api/fleet/status', {
    headers: { Authorization: `Bearer ${localStorage.getItem('coastline.accessToken')}` },
  }).then((response) => response.status))
  expect(fleetCountsResponse).toBe(403)
})

test('a tourist can log out and log in again', async ({ page }) => {
  const email = uniqueEmail()
  await signUp(page, email, 30)
  await expect(page.getByText(email)).toBeVisible()

  await page.getByRole('button', { name: 'Log out' }).click()
  await expect(page).toHaveURL(/\/login$/)
  await expect(page.getByRole('heading', { name: 'Log in' })).toBeVisible()

  await page.goto('/login')
  await page.getByLabel('Email').fill(email)
  await page.getByLabel('Password').fill(PASSWORD)
  await page.getByRole('button', { name: 'Log in', exact: true }).click()

  await expect(page).toHaveURL('/rides')
  await expect(page.getByText(email)).toBeVisible()
})

test('a wrong password is refused', async ({ page }) => {
  await page.goto('/login')
  await page.getByLabel('Email').fill(uniqueEmail())
  await page.getByLabel('Password').fill(PASSWORD)
  await page.getByRole('button', { name: 'Log in', exact: true }).click()

  await expect(page.getByRole('alert')).toHaveText('Invalid email or password.')
  await expect(page).toHaveURL(/\/login$/)
})

test('the same email cannot sign up twice', async ({ page }) => {
  const email = uniqueEmail()
  await signUp(page, email, 30)
  await expect(page).toHaveURL('/rides')

  await signUp(page, email, 30)

  await expect(page.getByRole('alert')).toHaveText('This email is already registered.')
})

test('someone under 16 cannot sign up (BR1)', async ({ page }) => {
  await signUp(page, uniqueEmail(), 15)

  await expect(page.getByRole('alert')).toBeVisible()
  await expect(page).toHaveURL(/\/signup$/)
})

test('a guest sees only vehicles available to reserve', async ({ page }) => {
  const availableResponsePromise = page.waitForResponse((response) =>
    response.url().includes('/api/vehicles/available') && response.request().method() === 'GET')
  await page.goto('/')

  await expect(page.getByRole('heading', { name: 'Vehicles available to reserve' })).toBeVisible()
  await expect(page.getByTestId('available-vehicles').locator('> *').first()).toBeVisible()
  await expect(page.getByTestId('available-vehicles')).not.toContainText(/maintenance|fault|reserved|in use/i)
  await expect(page.getByRole('main').getByRole('link', { name: 'Log in' })).toBeVisible()

  const availableResponse = await availableResponsePromise
  const publicVehicles = await availableResponse.json() as Array<Record<string, unknown>>
  expect(availableResponse.status()).toBe(200)
  for (const vehicle of publicVehicles) {
    expect(Object.keys(vehicle).sort()).toEqual(['code', 'hubCode', 'type'])
  }
  const internalFleetResponse = await page.request.get('/api/vehicles')
  expect(internalFleetResponse.status()).toBe(401)
})

test('a guest is redirected to login before opening their rides', async ({ page }) => {
  await page.goto('/rides')

  await expect(page).toHaveURL(/\/login$/)
  await expect(page.getByRole('heading', { name: 'Log in' })).toBeVisible()
})

test('an expired token redirects the tourist to login and is removed', async ({ page }) => {
  await page.route('**/api/auth/me', (route) => route.fulfill({ status: 401, body: '{}' }))
  await page.addInitScript(() => localStorage.setItem('coastline.accessToken', 'expired-token'))
  await page.goto('/rides')

  await expect(page).toHaveURL(/\/login$/)
  await expect(page.getByRole('heading', { name: 'Log in' })).toBeVisible()
  await expect.poll(() => page.evaluate(() => localStorage.getItem('coastline.accessToken'))).toBeNull()
})
