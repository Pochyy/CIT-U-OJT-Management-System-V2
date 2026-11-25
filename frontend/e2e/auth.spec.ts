import { expect, test } from '@playwright/test'

async function signIn(page: import('@playwright/test').Page, login: string, password: string) {
  await page.goto('/login')
  await page.getByLabel('Student number or email').fill(login)
  await page.getByLabel('Password').fill(password)
  await page.getByRole('button', { name: 'Sign in' }).click()
}

test('coordinator signs in, opens the verification queue, and signs out', async ({ page }) => {
  await signIn(page, 'coordinator@citu.edu', 'ChangeMe123!')

  await expect(page).toHaveURL(/\/coordinator$/)
  await expect(page.getByRole('heading', { name: 'Coordinator dashboard' })).toBeVisible()

  await page.getByRole('link', { name: 'Verification queue' }).click()
  await expect(page.getByRole('heading', { name: 'Verification queue' })).toBeVisible()
  await expect(page.getByText('Review uploaded student and company documents.')).toBeVisible()

  await page.getByRole('button', { name: 'Sign out' }).first().click()
  await expect(page).toHaveURL(/\/login$/)
})

test('student cannot open the coordinator portal', async ({ page }) => {
  await signIn(page, '2026-0001', 'ChangeMe123!')

  await expect(page).toHaveURL(/\/student$/)
  await page.goto('/coordinator')
  await expect(page).toHaveURL(/\/student$/)
  await expect(page.getByRole('heading', { name: 'Student dashboard' })).toBeVisible()
})

test('student updates their profile and can sign out all sessions', async ({ page }) => {
  await signIn(page, '2026-0001', 'ChangeMe123!')
  await expect(page).toHaveURL(/\/student$/)

  await page.getByRole('link', { name: 'Profile' }).click()
  await expect(page.getByRole('heading', { name: 'Profile' })).toBeVisible()

  await page.getByLabel('Phone').fill('+63 917 123 4567')
  await page.getByRole('button', { name: 'Save profile' }).click()
  await expect(page.getByText('Your profile has been updated.')).toBeVisible()

  await page.getByRole('link', { name: 'Security' }).click()
  await expect(page.getByRole('heading', { name: 'Security' })).toBeVisible()
  await expect(page.getByRole('heading', { name: 'Active sessions' })).toBeVisible()
  await expect(page.getByText('This device')).toBeVisible()

  await page.getByRole('button', { name: 'Sign out all devices' }).click()
  await expect(page).toHaveURL(/\/login$/)
})

test('forgot password shows a generic confirmation', async ({ page }) => {
  await page.goto('/forgot-password')
  await page.getByLabel('Account email').fill('student2026@citu.edu')
  await page.getByRole('button', { name: 'Send reset link' }).click()
  await expect(page.getByText('Check your inbox')).toBeVisible()
})

test('company profile renders the company fields', async ({ page }) => {
  await signIn(page, 'company@example.com', 'ChangeMe123!')
  await expect(page).toHaveURL(/\/company$/)

  await page.getByRole('link', { name: 'Company profile' }).click()
  await expect(page.getByRole('heading', { name: 'Profile' })).toBeVisible()
  await expect(page.getByLabel('Company name')).toHaveValue('Demo Partner Company')
  await expect(page.getByLabel('Website')).toHaveValue('https://example.com')
})

test('coordinator profile renders the coordinator fields', async ({ page }) => {
  await signIn(page, 'coordinator@citu.edu', 'ChangeMe123!')
  await expect(page).toHaveURL(/\/coordinator$/)

  await page.getByRole('link', { name: 'Profile' }).click()
  await expect(page.getByRole('heading', { name: 'Profile' })).toBeVisible()
  await expect(page.getByLabel('Employee number')).toHaveValue('COORD-0001')
  await expect(page.getByLabel('Campus')).toHaveValue('CIT-U Main Campus')
})

test('coordinator opens a student record from the directory', async ({ page }) => {
  await signIn(page, 'coordinator@citu.edu', 'ChangeMe123!')
  await expect(page).toHaveURL(/\/coordinator$/)

  await page
    .getByRole('navigation', { name: 'Portal navigation' })
    .getByRole('link', { name: 'Students', exact: true })
    .click()
  await expect(page.getByRole('heading', { name: 'Students' })).toBeVisible()

  await page.getByLabel('Search').fill('2026-0001')
  await page.getByRole('button', { name: 'Search' }).click()
  await page.getByRole('link', { name: 'View' }).first().click()

  await expect(page.getByRole('heading', { name: 'Student record' })).toBeVisible()
  await expect(page.getByRole('heading', { name: 'Placement progress' })).toBeVisible()
  await expect(page.getByText('Documents').first()).toBeVisible()
})

test('coordinator opens a company record from the directory', async ({ page }) => {
  await signIn(page, 'coordinator@citu.edu', 'ChangeMe123!')
  await expect(page).toHaveURL(/\/coordinator$/)

  await page
    .getByRole('navigation', { name: 'Portal navigation' })
    .getByRole('link', { name: 'Companies', exact: true })
    .click()
  await expect(page.getByRole('heading', { name: 'Companies' })).toBeVisible()
  await page.getByRole('link', { name: 'View' }).first().click()

  await expect(page.getByRole('heading', { name: 'Company record' })).toBeVisible()
  await expect(page.getByText('Demo Partner Company').first()).toBeVisible()
  await expect(page.getByRole('heading', { name: 'Postings' })).toBeVisible()
})

test('coordinator opens the audit log', async ({ page }) => {
  await signIn(page, 'coordinator@citu.edu', 'ChangeMe123!')
  await expect(page).toHaveURL(/\/coordinator$/)

  await page
    .getByRole('navigation', { name: 'Portal navigation' })
    .getByRole('link', { name: 'Audit log', exact: true })
    .click()
  await expect(page.getByRole('heading', { name: 'Audit log' })).toBeVisible()
  await expect(page.getByRole('button', { name: 'Filter' })).toBeVisible()
})

test('public certificate verification rejects an unknown code', async ({ page }) => {
  await page.goto('/verify-certificate?code=UNKNOWN-CODE')
  await expect(page.getByRole('heading', { name: 'Verify a certificate' })).toBeVisible()
  await expect(page.getByText('Not verified')).toBeVisible()
})

test('coordinator opens academic terms', async ({ page }) => {
  await signIn(page, 'coordinator@citu.edu', 'ChangeMe123!')
  await expect(page).toHaveURL(/\/coordinator$/)

  await page
    .getByRole('navigation', { name: 'Portal navigation' })
    .getByRole('link', { name: 'Academic terms', exact: true })
    .click()
  await expect(page.getByRole('heading', { name: 'Academic terms' })).toBeVisible()
  await expect(page.getByText('OJT 2026-2027').first()).toBeVisible()
  await expect(page.getByRole('button', { name: 'Create academic term' })).toBeVisible()
  await expect(page.getByText('Term holidays')).toBeVisible()
})

test('student attendance exposes leave, timesheets, journals, and DTR', async ({ page }) => {
  await signIn(page, '2026-0001', 'ChangeMe123!')
  await expect(page).toHaveURL(/\/student$/)

  await page
    .getByRole('navigation', { name: 'Portal navigation' })
    .getByRole('link', { name: 'Attendance', exact: true })
    .click()
  await expect(page.getByRole('heading', { name: 'Attendance', exact: true })).toBeVisible()
  const noPlacement = page.getByText('No active internship')
  const leaveHeading = page.getByRole('heading', { name: 'Leave requests' })
  await expect(noPlacement.or(leaveHeading).first()).toBeVisible({ timeout: 15_000 })
  if (await noPlacement.isVisible().catch(() => false)) {
    await expect(noPlacement).toBeVisible()
  } else {
    await expect(leaveHeading).toBeVisible()
    await expect(page.getByRole('heading', { name: 'Weekly timesheets' })).toBeVisible()
    await expect(page.getByRole('heading', { name: 'Weekly journals' })).toBeVisible()
    await expect(page.getByRole('button', { name: 'Download DTR' })).toBeVisible()
  }
})

test('company opens leave, timesheet, and journal review pages', async ({ page }) => {
  await signIn(page, 'company@example.com', 'ChangeMe123!')
  await expect(page).toHaveURL(/\/company$/)

  const navigation = page.getByRole('navigation', { name: 'Portal navigation' })
  await navigation.getByRole('link', { name: 'Leave requests', exact: true }).click()
  await expect(page.getByRole('heading', { name: 'Leave requests', exact: true })).toBeVisible()

  await navigation.getByRole('link', { name: 'Timesheets', exact: true }).click()
  await expect(page.getByRole('heading', { name: 'Timesheets', exact: true })).toBeVisible()

  await navigation.getByRole('link', { name: 'Journals', exact: true }).click()
  await expect(page.getByRole('heading', { name: 'Weekly journals', exact: true })).toBeVisible()
})

test('company opens supervisors and OJT placements', async ({ page }) => {
  await signIn(page, 'company@example.com', 'ChangeMe123!')
  await expect(page).toHaveURL(/\/company$/)

  const navigation = page.getByRole('navigation', { name: 'Portal navigation' })
  await navigation.getByRole('link', { name: 'Supervisors', exact: true }).click()
  await expect(page.getByRole('heading', { name: 'Company supervisors' })).toBeVisible()
  await expect(page.getByRole('button', { name: 'Add supervisor' })).toBeVisible()

  await navigation.getByRole('link', { name: 'OJT placements', exact: true }).click()
  await expect(page.getByRole('heading', { name: 'OJT placements' })).toBeVisible()
  await expect(page.getByText(/No placements yet|Demo Student/).first()).toBeVisible()
})

test('student dashboard shows the active term and placement', async ({ page }) => {
  await signIn(page, '2026-0001', 'ChangeMe123!')
  await expect(page).toHaveURL(/\/student$/)

  await expect(page.getByRole('heading', { name: 'Term & placement' })).toBeVisible()
  await expect(page.getByText('OJT 2026-2027').first()).toBeVisible()
})

test('coordinator creates an evaluation template and opens the certificate registry', async ({
  page,
}) => {
  await signIn(page, 'coordinator@citu.edu', 'ChangeMe123!')
  await expect(page).toHaveURL(/\/coordinator$/)

  const navigation = page.getByRole('navigation', { name: 'Portal navigation' })
  await navigation.getByRole('link', { name: 'Evaluation templates', exact: true }).click()
  await expect(page.getByRole('heading', { name: 'Evaluation templates' })).toBeVisible()

  const templateName = `E2E rubric ${Date.now()}`
  await page.getByLabel('Template name').fill(templateName)
  await page.getByLabel('Label', { exact: true }).first().fill('Professionalism')
  await page.getByRole('button', { name: 'Create template' }).click()
  await expect(page.getByText('Evaluation template created.')).toBeVisible()
  await expect(page.getByText(templateName).first()).toBeVisible()

  await navigation.getByRole('link', { name: 'Certificate registry', exact: true }).click()
  await expect(page.getByRole('heading', { name: 'Certificate registry' })).toBeVisible()
  await expect(page.getByRole('button', { name: 'Bulk issue all eligible' })).toBeVisible()
  await expect(page.getByText('Issued certificates')).toBeVisible()
})

test('company evaluation page loads for the supervisor portal', async ({ page }) => {
  await signIn(page, 'company@example.com', 'ChangeMe123!')
  await expect(page).toHaveURL(/\/company$/)

  await page
    .getByRole('navigation', { name: 'Portal navigation' })
    .getByRole('link', { name: 'Evaluations', exact: true })
    .click()
  await expect(page.getByRole('heading', { name: 'Evaluations' })).toBeVisible()
  const noInterns = page.getByText('No accepted interns')
  const placementSelect = page.getByLabel('Accepted placement')
  await expect(noInterns.or(placementSelect).first()).toBeVisible({ timeout: 15_000 })
})
