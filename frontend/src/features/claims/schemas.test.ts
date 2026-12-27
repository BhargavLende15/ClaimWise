import { describe, expect, it } from 'vitest'
import { claimFormSchema, policyFormSchema } from '@/features/claims/schemas'

describe('claimFormSchema', () => {
  it('accepts valid claim details', () => {
    const result = claimFormSchema.safeParse({
      policyId: '11111111-1111-4111-8111-111111111111',
      title: 'Rear bumper damage',
      description: 'Vehicle was rear-ended at a traffic signal causing bumper damage.',
      incidentDate: '2026-12-01',
      incidentLocation: 'Main St & 4th Ave',
      claimedAmount: 1850,
    })
    expect(result.success).toBe(true)
  })

  it('rejects non-positive amount and short description', () => {
    const result = claimFormSchema.safeParse({
      policyId: '',
      title: 'Hi',
      description: 'Short',
      incidentDate: '2026-12-01',
      incidentLocation: '',
      claimedAmount: 0,
    })
    expect(result.success).toBe(false)
  })

  it('rejects future incident date', () => {
    const result = claimFormSchema.safeParse({
      policyId: '11111111-1111-4111-8111-111111111111',
      title: 'Future incident',
      description: 'This incident date is intentionally set in the future.',
      incidentDate: '2099-01-01',
      incidentLocation: 'Test location',
      claimedAmount: 100,
    })
    expect(result.success).toBe(false)
  })
})

describe('policyFormSchema', () => {
  it('rejects max claim limit exceeding coverage amount', () => {
    const result = policyFormSchema.safeParse({
      customerId: '11111111-1111-4111-8111-111111111111',
      policyType: 'AUTO',
      planName: 'Auto Plan',
      description: 'Standard vehicle protection plan.',
      coverageAmount: 10000,
      deductible: 500,
      maxClaimLimit: 15000,
      effectiveFrom: '2026-01-01',
      effectiveUntil: '2026-12-31',
      coveragesText: 'Collision',
      exclusionsText: '',
    })
    expect(result.success).toBe(false)
  })
})
