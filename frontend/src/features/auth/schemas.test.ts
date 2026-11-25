import { describe, expect, it } from 'vitest'

import {
  loginSchema,
  registerCompanySchema,
  registerCoordinatorSchema,
  registerStudentSchema,
} from '@/features/auth/schemas'

describe('loginSchema', () => {
  it('rejects an empty identifier', () => {
    const result = loginSchema.safeParse({ login: '   ', password: 'password123' })
    expect(result.success).toBe(false)
    if (!result.success) {
      expect(result.error.issues[0]?.message).toMatch(/student number or email/i)
    }
  })

  it('rejects a short password', () => {
    const result = loginSchema.safeParse({ login: '2026-0001', password: 'short' })
    expect(result.success).toBe(false)
  })

  it('accepts valid credentials', () => {
    const result = loginSchema.safeParse({ login: '2026-0001', password: 'password123' })
    expect(result.success).toBe(true)
    if (result.success) {
      expect(result.data.login).toBe('2026-0001')
    }
  })
})

describe('registration schemas', () => {
  it('accepts a valid student registration', () => {
    const result = registerStudentSchema.safeParse({
      studentNumber: '2026-9999',
      firstName: 'Demo',
      lastName: 'Student',
      studentPassword: 'password123',
      confirmPassword: 'password123',
    })
    expect(result.success).toBe(true)
  })

  it('rejects mismatched student passwords', () => {
    const result = registerStudentSchema.safeParse({
      studentNumber: '2026-9999',
      firstName: 'Demo',
      lastName: 'Student',
      studentPassword: 'password123',
      confirmPassword: 'different123',
    })
    expect(result.success).toBe(false)
  })

  it('requires a valid company email', () => {
    const result = registerCompanySchema.safeParse({
      companyName: 'Acme',
      email: 'not-an-email',
      firstName: 'Ana',
      lastName: 'Cruz',
      companyPassword: 'password123',
      confirmPassword: 'password123',
    })
    expect(result.success).toBe(false)
  })

  it('requires a coordinator invite token', () => {
    const result = registerCoordinatorSchema.safeParse({
      inviteToken: '',
      firstName: 'New',
      lastName: 'Coordinator',
      coordinatorPassword: 'password123',
      confirmPassword: 'password123',
    })
    expect(result.success).toBe(false)
  })
})
