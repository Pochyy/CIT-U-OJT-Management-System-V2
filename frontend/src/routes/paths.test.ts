import { describe, expect, it } from 'vitest'

import { homeForRole } from '@/routes/paths'

describe('homeForRole', () => {
  it('maps each role to its portal', () => {
    expect(homeForRole('STUDENT')).toBe('/student')
    expect(homeForRole('COMPANY')).toBe('/company')
    expect(homeForRole('COORDINATOR')).toBe('/coordinator')
  })
})
