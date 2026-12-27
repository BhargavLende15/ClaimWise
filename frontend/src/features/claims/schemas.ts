import { z } from 'zod'

export const claimFormSchema = z.object({
  policyId: z.string().min(1, 'Select a policy.'),
  title: z.string().trim().min(3, 'Enter a short claim title (at least 3 characters).').max(160, 'Title must be at most 160 characters.'),
  description: z.string().trim().min(10, 'Describe what happened (at least 10 characters).').max(2000, 'Description must be at most 2000 characters.'),
  incidentDate: z
    .string()
    .min(1, 'Incident date is required.')
    .refine((value) => {
      const today = new Date()
      const isoToday = `${today.getFullYear()}-${String(today.getMonth() + 1).padStart(2, '0')}-${String(today.getDate()).padStart(2, '0')}`
      return value <= isoToday
    }, 'Incident date cannot be in the future.'),
  incidentLocation: z.string().trim().min(2, 'Incident location is required.').max(200, 'Location must be at most 200 characters.'),
  claimedAmount: z
    .number({ message: 'Enter a valid amount.' })
    .positive('Claimed amount must be greater than zero.')
    .max(10_000_000, 'Amount exceeds the maximum allowed input.'),
})

export type ClaimFormValues = z.infer<typeof claimFormSchema>

export const policyFormSchema = z
  .object({
    customerId: z.string().min(1, 'Select a customer.'),
    policyType: z.enum(['AUTO', 'HEALTH', 'HOME', 'TRAVEL', 'LIFE']),
    planName: z.string().trim().min(3, 'Plan name is required.').max(120),
    description: z.string().trim().min(10, 'Description is required.').max(2000),
    coverageAmount: z.number({ message: 'Enter a valid number.' }).positive('Must be greater than zero.'),
    deductible: z.number({ message: 'Enter a valid number.' }).min(0, 'Cannot be negative.'),
    maxClaimLimit: z.number({ message: 'Enter a valid number.' }).positive('Must be greater than zero.'),
    effectiveFrom: z.string().min(1, 'Start date is required.'),
    effectiveUntil: z.string().min(1, 'End date is required.'),
    coveragesText: z.string().trim().min(3, 'Enter at least one coverage item.'),
    exclusionsText: z.string().trim().optional(),
  })
  .refine((data) => data.effectiveUntil >= data.effectiveFrom, {
    message: 'End date cannot be before start date.',
    path: ['effectiveUntil'],
  })
  .refine((data) => data.maxClaimLimit <= data.coverageAmount, {
    message: 'Maximum claim limit cannot exceed coverage amount.',
    path: ['maxClaimLimit'],
  })

export type PolicyFormValues = z.infer<typeof policyFormSchema>
