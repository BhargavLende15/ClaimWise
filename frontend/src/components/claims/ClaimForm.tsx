import { zodResolver } from '@hookform/resolvers/zod'
import { useState } from 'react'
import { useForm } from 'react-hook-form'
import { readApiError } from '@/api/errors'
import { Alert } from '@/components/common/Alert'
import { Field } from '@/components/common/Field'
import { Button } from '@/components/ui/button'
import { Input } from '@/components/ui/input'
import { Select } from '@/components/ui/select'
import { Textarea } from '@/components/ui/textarea'
import { claimFormSchema, type ClaimFormValues } from '@/features/claims/schemas'
import type { PolicySummary } from '@/types/policy'
import { formatCurrency, policyTypeLabel } from '@/utils/format'

export function ClaimForm({
  policies,
  defaultValues,
  lockPolicy = false,
  mode = 'create',
  onSubmitClaim,
  isPending,
}: {
  policies: PolicySummary[]
  defaultValues: Partial<ClaimFormValues>
  lockPolicy?: boolean
  mode?: 'create' | 'edit'
  onSubmitClaim: (values: ClaimFormValues, submitImmediately: boolean) => Promise<void>
  isPending: boolean
}) {
  const [formError, setFormError] = useState<string | null>(null)
  const {
    register,
    handleSubmit,
    watch,
    setError,
    formState: { errors },
  } = useForm<ClaimFormValues>({
    resolver: zodResolver(claimFormSchema),
    defaultValues: {
      policyId: defaultValues.policyId ?? '',
      title: defaultValues.title ?? '',
      description: defaultValues.description ?? '',
      incidentDate: defaultValues.incidentDate ?? '',
      incidentLocation: defaultValues.incidentLocation ?? '',
      claimedAmount: defaultValues.claimedAmount ?? undefined,
    },
  })

  const selectedPolicyId = watch('policyId')
  const selectedPolicy = policies.find((p) => p.id === selectedPolicyId)

  const handleAction = (submitImmediately: boolean) =>
    handleSubmit(async (values) => {
      setFormError(null)
      try {
        await onSubmitClaim(values, submitImmediately)
      } catch (error) {
        const parsed = readApiError(error)
        for (const [field, message] of Object.entries(parsed.fields)) {
          if (field in values) {
            setError(field as keyof ClaimFormValues, { message })
          }
        }
        setFormError(parsed.message)
      }
    })

  return (
    <form className="space-y-5" onSubmit={handleAction(mode === 'create')}>
      {formError ? <Alert>{formError}</Alert> : null}

      <Field htmlFor="policyId" label="Policy" error={errors.policyId?.message}>
        <Select id="policyId" disabled={lockPolicy || isPending} {...register('policyId')}>
          <option value="">Select a policy...</option>
          {policies.map((policy) => (
            <option key={policy.id} value={policy.id}>
              {policy.policyNumber} — {policy.planName} ({policyTypeLabel(policy.policyType)}, {policy.status})
            </option>
          ))}
        </Select>
      </Field>

      {selectedPolicy ? (
        <div className="grid gap-3 rounded-lg border border-blue-100 bg-blue-50/60 p-3 text-xs text-slate-700 sm:grid-cols-3">
          <div>
            <p className="font-medium text-slate-500">Coverage</p>
            <p className="mt-0.5 font-semibold text-slate-900">{formatCurrency(selectedPolicy.coverageAmount)}</p>
          </div>
          <div>
            <p className="font-medium text-slate-500">Max claim limit</p>
            <p className="mt-0.5 font-semibold text-slate-900">{formatCurrency(selectedPolicy.maxClaimLimit)}</p>
          </div>
          <div>
            <p className="font-medium text-slate-500">Deductible</p>
            <p className="mt-0.5 font-semibold text-slate-900">{formatCurrency(selectedPolicy.deductible)}</p>
          </div>
        </div>
      ) : null}

      <Field htmlFor="title" label="Claim title" error={errors.title?.message}>
        <Input
          id="title"
          placeholder="e.g., Rear bumper collision at intersection"
          disabled={isPending}
          {...register('title')}
        />
      </Field>

      <div className="grid gap-4 sm:grid-cols-2">
        <Field htmlFor="incidentDate" label="Incident date" error={errors.incidentDate?.message}>
          <Input id="incidentDate" type="date" disabled={isPending} {...register('incidentDate')} />
        </Field>
        <Field htmlFor="claimedAmount" label="Claimed amount (USD)" error={errors.claimedAmount?.message}>
          <Input
            id="claimedAmount"
            type="number"
            step="0.01"
            min="0.01"
            placeholder="0.00"
            disabled={isPending}
            {...register('claimedAmount', { valueAsNumber: true })}
          />
        </Field>
      </div>

      <Field htmlFor="incidentLocation" label="Incident location" error={errors.incidentLocation?.message}>
        <Input
          id="incidentLocation"
          placeholder="Street address, hospital, or city"
          disabled={isPending}
          {...register('incidentLocation')}
        />
      </Field>

      <Field htmlFor="description" label="Incident description" error={errors.description?.message}>
        <Textarea
          id="description"
          rows={5}
          placeholder="Provide a clear account of what happened, damages sustained, and any relevant context."
          disabled={isPending}
          {...register('description')}
        />
      </Field>

      <div className="flex flex-wrap items-center gap-3 pt-2">
        {mode === 'create' ? (
          <>
            <Button type="button" disabled={isPending} onClick={() => void handleAction(true)()}>
              {isPending ? 'Submitting...' : 'Submit claim'}
            </Button>
            <Button type="button" variant="outline" disabled={isPending} onClick={() => void handleAction(false)()}>
              Save as draft
            </Button>
          </>
        ) : (
          <Button type="submit" disabled={isPending}>
            {isPending ? 'Saving...' : 'Save draft changes'}
          </Button>
        )}
      </div>
    </form>
  )
}
