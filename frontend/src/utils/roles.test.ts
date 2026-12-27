import { describe, expect, it } from 'vitest'
import { navigationFor } from '@/utils/roles'

describe('navigationFor', () => {
  it('restricts CUSTOMER navigation away from staff-only tools', () => {
    const paths = navigationFor('CUSTOMER').map((item) => item.to)
    expect(paths).toContain('/app/policies')
    expect(paths).toContain('/app/claims')
    expect(paths).toContain('/app/claims/new')
    expect(paths).not.toContain('/app/fraud')
    expect(paths).not.toContain('/app/audit-logs')
    expect(paths).not.toContain('/app/workload')
    expect(paths).not.toContain('/app/users')
  })

  it('gives CLAIM_OFFICER operational tools without admin Users page', () => {
    const paths = navigationFor('CLAIM_OFFICER').map((item) => item.to)
    expect(paths).toContain('/app/analytics')
    expect(paths).toContain('/app/fraud')
    expect(paths).toContain('/app/workload')
    expect(paths).toContain('/app/audit-logs')
    expect(paths).not.toContain('/app/users')
  })

  it('gives INVESTIGATOR case and risk tools without Users or Audit Logs', () => {
    const paths = navigationFor('INVESTIGATOR').map((item) => item.to)
    expect(paths).toContain('/app/claims')
    expect(paths).toContain('/app/fraud')
    expect(paths).toContain('/app/analytics')
    expect(paths).not.toContain('/app/users')
    expect(paths).not.toContain('/app/audit-logs')
  })

  it('gives ADMIN full platform navigation including Users', () => {
    const paths = navigationFor('ADMIN').map((item) => item.to)
    expect(paths).toContain('/app/users')
    expect(paths).toContain('/app/audit-logs')
    expect(paths).toContain('/app/analytics')
    expect(paths).toContain('/app/fraud')
    expect(paths).toContain('/app/workload')
  })
})
