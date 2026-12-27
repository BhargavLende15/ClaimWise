import { describe, expect, it } from 'vitest'
import { claimStatusLabel, formatCurrency, policyStatusLabel, policyTypeLabel } from '@/utils/format'

describe('format utilities', () => {
  it('formats USD currency consistently', () => {
    expect(formatCurrency(1250)).toBe('$1,250.00')
    expect(formatCurrency(0)).toBe('$0.00')
  })

  it('maps claim and policy enums to readable labels', () => {
    expect(claimStatusLabel('ADDITIONAL_INFORMATION_REQUIRED')).toBe('Info required')
    expect(claimStatusLabel('UNDER_REVIEW')).toBe('Under review')
    expect(policyStatusLabel('ACTIVE')).toBe('Active')
    expect(policyTypeLabel('AUTO')).toBe('Auto')
  })
})
