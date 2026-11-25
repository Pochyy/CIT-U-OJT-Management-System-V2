import { describe, expect, it } from 'vitest'

import { loginSchema } from '@/features/auth/schemas'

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
