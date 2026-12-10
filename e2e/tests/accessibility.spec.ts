import AxeBuilder from '@axe-core/playwright'
import { expect, test, type Page } from '@playwright/test'

/**
 * T8 (CL-24): axe checks the pages a guest and a tourist use against WCAG 2.1 levels A and AA, once each page has
 * loaded its data. Any violation fails the test, and its message names the rule and the elements.
 */

const WCAG_21_AA = ['wcag2a', 'wcag2aa', 'wcag21a', 'wcag21aa']
const PASSWORD = 'correct-horse-battery'

async function expectNoViolations(page: Page) {
  const results = await new AxeBuilder({ page }).withTags(WCAG_21_AA).analyze()
  const summary = results.violations.map((violation) =>
    `${violation.id} (${violation.impact}): ${violation.help}\n  ${violation.nodes.map((node) => node.target.join(' ')).join('\n  ')}`)
  expect(summary, summary.join('\n')).toEqual([])
}

async function signUpAsTourist(page: Page) {
  const birth = new Date()
  birth.setFullYear(birth.getFullYear() - 30)
  await page.goto('/signup')
  await page.getByLabel('Email').fill(`e2e.a11y.${Date.now()}.${Math.floor(Math.random() * 1_000_000)}@example.com`)
  await page.getByLabel('Password').fill(PASSWORD)
  await page.getByLabel('Date of birth').fill(birth.toISOString().slice(0, 10))
  await page.getByRole('button', { name: 'Sign up' }).click()
  await expect(page).toHaveURL('/rides')
}

const guestPages: Array<{ path: string, heading: string }> = [
  { path: '/', heading: 'Vehicles available to reserve' },
  { path: '/login', heading: 'Log in' },
  { path: '/signup', heading: 'Create your account' },
  { path: '/passes', heading: 'Passes and prices' },
]

for (const { path, heading } of guestPages) {
  test(`the guest page ${path} has no WCAG 2.1 AA violations`, async ({ page }) => {
    await page.goto(path)
    await expect(page.getByRole('heading', { name: heading })).toBeVisible()
    await expectNoViolations(page)
  })
}

test('the tourist\'s rides, passes and dashboard pages have no WCAG 2.1 AA violations', async ({ page }) => {
  await signUpAsTourist(page)
  await expect(page.getByRole('heading', { name: 'Available now' })).toBeVisible()
  await expectNoViolations(page)

  await page.goto('/passes')
  await expect(page.getByRole('region', { name: 'Your passes' })).toBeVisible()
  await expectNoViolations(page)

  await page.goto('/dashboard')
  await expect(page.getByRole('heading', { name: 'My dashboard' })).toBeVisible()
  await expectNoViolations(page)
})
