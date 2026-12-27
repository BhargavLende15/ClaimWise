import { describe, expect, it } from 'vitest'
import { loginSchema, registerSchema } from '@/features/auth/schemas'
import { workspaceHomePath } from '@/api/workspace'
import { roleLabel } from '@/utils/roles'

describe('auth schemas', () => {
  it('accepts a valid registration', () => {
    const parsed = registerSchema.parse({
      firstName: 'Ada',
      lastName: 'Lovelace',
      email: 'ada@example.com',
      password: 'ClaimWise#2026',
      confirmPassword: 'ClaimWise#2026',
    })
    expect(parsed.email).toBe('ada@example.com')
  })

  it('rejects a weak password and a mismatched confirmation', () => {
    const result = registerSchema.safeParse({
      firstName: 'Ada',
      lastName: 'Lovelace',
      email: 'ada@example.com',
      password: 'short',
      confirmPassword: 'other',
    })
    expect(result.success).toBe(false)
  })

  it('requires an email on login', () => {
    expect(loginSchema.safeParse({ email: 'not-an-email', password: 'x' }).success).toBe(false)
  })
})

describe('role navigation helpers', () => {
  it('maps each role to its own workspace endpoint', () => {
    expect(workspaceHomePath('CUSTOMER')).toBe('/api/v1/customer/home')
    expect(workspaceHomePath('CLAIM_OFFICER')).toBe('/api/v1/officer/home')
    expect(workspaceHomePath('INVESTIGATOR')).toBe('/api/v1/investigator/home')
    expect(workspaceHomePath('ADMIN')).toBe('/api/v1/admin/home')
  })

  it('formats role labels', () => {
    expect(roleLabel('CLAIM_OFFICER')).toBe('Claim officer')
  })
})
