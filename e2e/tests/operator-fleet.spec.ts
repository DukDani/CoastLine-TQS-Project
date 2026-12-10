import { expect, test, type Browser, type Page } from '@playwright/test'

/**
 * US1.2 and US5.1 through the browser: the admin makes a new account an operator, who then registers a hub and a
 * vehicle and sees both in the fleet status per hub.
 *
 * Needs the stack's first admin (US1.2): E2E_ADMIN_EMAIL and E2E_ADMIN_PASSWORD, the ADMIN_EMAIL and ADMIN_PASSWORD
 * the stack was started with. The E2E workflow makes up both for each run. Locally the test is skipped without them.
 */

const PASSWORD = 'correct-horse-battery'
const adminEmail = process.env.E2E_ADMIN_EMAIL
const adminPassword = process.env.E2E_ADMIN_PASSWORD

function unique(): string {
  return `${Date.now()}${Math.floor(Math.random() * 1_000)}`
}

async function newPage(browser: Browser): Promise<Page> {
  const context = await browser.newContext()
  return context.newPage()
}

async function logIn(page: Page, email: string, password: string) {
  await page.goto('/login')
  await page.getByLabel('Email').fill(email)
  await page.getByLabel('Password').fill(password)
  await page.getByRole('button', { name: 'Log in' }).click()
  await expect(page.getByText(email)).toBeVisible()
}

// in CI a missing admin is a failure of the setup, not a reason to skip
test.skip(!process.env.CI && !(adminEmail && adminPassword),
  'Set E2E_ADMIN_EMAIL and E2E_ADMIN_PASSWORD to the admin the stack was started with')

test('an admin makes a new account an operator, who registers a hub and a vehicle and sees the fleet status', async ({ browser }) => {
  expect(adminEmail, 'E2E_ADMIN_EMAIL').toBeTruthy()
  expect(adminPassword, 'E2E_ADMIN_PASSWORD').toBeTruthy()
  const id = unique()
  const operatorEmail = `e2e.operator.${id}@example.com`
  const hubCode = `HUB-E2E-${id}`
  const vehicleCode = `E2E-${id}`

  // every account starts as a tourist (US1.1)
  const newcomer = await newPage(browser)
  const birth = new Date()
  birth.setFullYear(birth.getFullYear() - 30)
  await newcomer.goto('/signup')
  await newcomer.getByLabel('Email').fill(operatorEmail)
  await newcomer.getByLabel('Password').fill(PASSWORD)
  await newcomer.getByLabel('Date of birth').fill(birth.toISOString().slice(0, 10))
  await newcomer.getByRole('button', { name: 'Sign up' }).click()
  await expect(newcomer).toHaveURL('/rides')
  await newcomer.context().close()

  // US1.2: the admin assigns the operator role
  const admin = await newPage(browser)
  await logIn(admin, adminEmail!, adminPassword!)
  await admin.goto('/accounts')
  const row = admin.getByRole('row').filter({ hasText: operatorEmail })
  await row.getByLabel(`Role for ${operatorEmail}`).selectOption('OPERATOR')
  await row.getByRole('button', { name: 'Save' }).click()
  await expect(row.getByRole('status')).toContainText('Now operator')
  await admin.context().close()

  // US5.1: the role applies at the next login
  const operator = await newPage(browser)
  await logIn(operator, operatorEmail, PASSWORD)
  await operator.goto('/operations')
  await expect(operator.getByRole('heading', { name: 'Fleet operations' })).toBeVisible()

  await operator.getByLabel('Hub code').fill(hubCode)
  await operator.getByLabel('Name').fill(`E2E hub ${id}`)
  await operator.getByLabel('Latitude').fill('40.7012')
  await operator.getByLabel('Longitude').fill('-8.6011')
  await operator.getByLabel('Capacity').fill('5')
  await operator.getByRole('button', { name: 'Register hub' }).click()
  await expect(operator.getByRole('status')).toContainText('Hub registado')

  const hubCard = operator.getByRole('article').filter({ hasText: hubCode })
  await expect(hubCard).toContainText('0/5')

  await operator.getByLabel('Vehicle code').fill(vehicleCode)
  await operator.getByLabel('Vehicle type').selectOption('CARGO_BIKE')
  // the select's name also has its chosen option ("Hub Select a hub"); "Hub code" is a text box, not a combobox
  await operator.getByRole('combobox', { name: /^Hub/ }).selectOption(hubCode)
  await operator.getByRole('button', { name: 'Register vehicle' }).click()
  await expect(operator.getByRole('status')).toContainText('Veículo registado')

  // the fleet status per hub counts the new vehicle as available
  await expect(hubCard).toContainText('1/5')
  await expect(hubCard).toContainText(/AVAILABLE\s*1/)
  await operator.context().close()
})
