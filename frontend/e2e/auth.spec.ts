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
