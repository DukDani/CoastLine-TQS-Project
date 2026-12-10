# End-to-end tests (Playwright)

A real browser (Chromium) drives the web UI of the running stack. Tool chosen in CL-72: Playwright, because the
tests are TypeScript like the frontend, it installs its own browser (no driver to match), and its waits and
traces make browser tests less flaky than Selenium. Unit, integration and Cucumber tests stay the base of the
pyramid; these tests cover only the few journeys that need the whole stack.

## Run locally

```bash
docker compose up --build          # in the repo root: web UI on http://localhost:5173
cd e2e
npm install
npx playwright install chromium    # once
npm test                           # E2E_BASE_URL=... to point at another URL
npm run report                     # open the last HTML report
```

## In CI

`.github/workflows/e2e.yml` is separate from the main build (it is slow). It runs on demand (Actions, "Run
workflow"), every night, and on pull requests that change `e2e/` or the workflow. It starts the stack with the
production override, runs the tests against it and uploads the HTML report (and the stack logs on failure).

## Writing tests

- One file per journey in `tests/*.spec.ts`, named after the story (US1.1 and so on).
- Create your own data (unique email, new vehicle) so a test does not depend on another or on a previous run.
- Prefer roles and labels (`getByRole`, `getByLabel`); use `data-testid` only where there is nothing better.
- `accessibility.spec.ts` (T8, CL-24) runs axe on the guest and tourist pages against WCAG 2.1 A and AA; any
  violation fails, with the rule and elements in the message. Add a page there when you add one to the UI.
