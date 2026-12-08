import { expect, test, type Page } from '@playwright/test'

/**
 * US2.1 through the browser: compare today's prices, buy a pass with a test card, and see a declined card refused.
 * Payments go to the sandbox gateway (the default PAYMENT_PROVIDER), which answers like Stripe's test cards.
 */

const PASSWORD = 'correct-horse-battery'

function uniqueEmail(): string {
  return `e2e.pass.${Date.now()}.${Math.floor(Math.random() * 1_000_000)}@example.com`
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

test('a guest compares today\'s prices without logging in', async ({ page }) => {
  await page.goto('/passes')

  await expect(page.getByRole('heading', { name: 'Passes and prices' })).toBeVisible()
  for (const product of ['SINGLE_TRIP', 'DAY', 'THREE_DAY', 'SEVEN_DAY']) {
    await expect(page.getByTestId(`offer-${product}`)).toContainText('€')
  }
  await expect(page.getByRole('button', { name: /^Buy / })).toHaveCount(0)
})

test('a tourist buys a day pass with the test card', async ({ page }) => {
  await signUpAsTourist(page)
  await page.goto('/passes')

  await page.getByRole('button', { name: 'Buy day pass' }).click()

  await expect(page.getByRole('status')).toContainText('Day pass bought')
  // the purchase notice repeats the validity text, so look inside the list of passes
  const myPasses = page.getByRole('region', { name: 'Your passes' })
  await expect(myPasses.getByText('Its validity starts at your first unlock.')).toBeVisible()
  await expect(myPasses.getByText('Not started', { exact: true })).toBeVisible()
})

test('a declined card buys nothing', async ({ page }) => {
  await signUpAsTourist(page)
  await page.goto('/passes')

  await page.getByLabel('Pay with').selectOption('pm_card_chargeDeclined')
  await page.getByRole('button', { name: 'Buy single trip' }).click()

  await expect(page.getByRole('alert')).toContainText('The payment was declined')
  await expect(page.getByRole('region', { name: 'Your passes' }).getByText('You have no passes yet.')).toBeVisible()
})
