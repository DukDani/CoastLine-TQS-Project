import { defineConfig, devices } from '@playwright/test'

/**
 * End-to-end tests run against a stack that is already up (docker compose), they do not start it.
 * E2E_BASE_URL is the web UI: http://localhost:5173 for `docker compose up`, the workflow uses the production
 * override (port 8081). The UI proxies /api to the backend, so one URL is enough.
 */
export default defineConfig({
  testDir: './tests',
  fullyParallel: true,
  forbidOnly: !!process.env.CI,
  retries: process.env.CI ? 1 : 0,
  reporter: process.env.CI ? [['list'], ['html', { open: 'never' }]] : 'list',
  use: {
    baseURL: process.env.E2E_BASE_URL ?? 'http://localhost:5173',
    trace: 'on-first-retry',
    screenshot: 'only-on-failure',
  },
  projects: [{ name: 'chromium', use: { ...devices['Desktop Chrome'] } }],
})
