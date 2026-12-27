import { zodResolver } from '@hookform/resolvers/zod'
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { Plus, Search, Shield } from 'lucide-react'
import { useState } from 'react'
import { useForm } from 'react-hook-form'
import { Link } from 'react-router-dom'
import { readApiError } from '@/api/errors'
import { createPolicy, fetchPolicies } from '@/api/policies'
import { fetchCustomers } from '@/api/staff'
import { Alert } from '@/components/common/Alert'
import { EmptyState } from '@/components/common/EmptyState'
import { Field } from '@/components/common/Field'
import { Pagination } from '@/components/common/Pagination'
import { PolicyStatusBadge, PolicyTypeBadge } from '@/components/common/StatusBadge'
import { Button } from '@/components/ui/button'
import { Card, CardContent, CardHeader, CardTitle } from '@/components/ui/card'
import { Input } from '@/components/ui/input'
import { Select } from '@/components/ui/select'
import { Textarea } from '@/components/ui/textarea'
import { useAuth } from '@/features/auth/AuthProvider'
import { policyFormSchema, type PolicyFormValues } from '@/features/claims/schemas'
import type { PolicyStatus, PolicyType } from '@/types/policy'
import {
  ALL_POLICY_STATUSES,
  ALL_POLICY_TYPES,
  formatCurrency,
  formatDate,
  policyStatusLabel,
  policyTypeLabel,
} from '@/utils/format'

export function PoliciesPage() {
  const { user } = useAuth()
  const isAdmin = user?.role === 'ADMIN'
  const isCustomer = user?.role === 'CUSTOMER'

  const [policyType, setPolicyType] = useState<PolicyType | ''>('')
  const [status, setStatus] = useState<PolicyStatus | ''>('')
  const [searchInput, setSearchInput] = useState('')
  const [search, setSearch] = useState('')
  const [page, setPage] = useState(0)
  const [showCreate, setShowCreate] = useState(false)

  const policies = useQuery({
    queryKey: ['policies', { policyType, status, search, page }],
    queryFn: () => fetchPolicies({ policyType, status, search, page, size: 12 }),
  })

  return (
    <div className="mx-auto flex max-w-6xl flex-col gap-6">
      <div className="flex flex-wrap items-start justify-between gap-4">
        <div>
          <h1 className="text-2xl font-semibold text-slate-900">
            {isCustomer ? 'My Policies' : 'Insurance Policies'}
          </h1>
          <p className="mt-1 text-sm text-slate-600">
            {isCustomer
              ? 'Review your coverage terms, deductibles, limits, and active policy dates.'
              : 'Browse issued insurance policies, coverage limits, and validity windows.'}
          </p>
        </div>
        {isAdmin ? (
          <Button onClick={() => setShowCreate((prev) => !prev)}>
            <Plus className="h-4 w-4" aria-hidden="true" />
            {showCreate ? 'Close form' : 'Issue policy'}
          </Button>
        ) : null}
      </div>

      {isAdmin && showCreate ? (
        <IssuePolicyPanel onCreated={() => setShowCreate(false)} />
      ) : null}

      <div className="flex flex-wrap items-end gap-3 rounded-xl border border-slate-200 bg-white p-4">
        <form
          className="flex min-w-[220px] flex-1 gap-2"
          onSubmit={(e) => {
            e.preventDefault()
            setPage(0)
            setSearch(searchInput)
          }}
        >
          <div className="relative flex-1">
            <Search className="pointer-events-none absolute left-3 top-2.5 h-4 w-4 text-slate-400" aria-hidden="true" />
            <Input
              aria-label="Search policies"
              placeholder="Search policy number or plan name..."
              className="pl-9"
              value={searchInput}
              onChange={(e) => setSearchInput(e.target.value)}
            />
          </div>
          <Button type="submit" variant="outline">
            Search
          </Button>
        </form>
        <div className="w-40">
          <Select
            aria-label="Filter by policy type"
            value={policyType}
            onChange={(e) => {
              setPage(0)
              setPolicyType(e.target.value as PolicyType | '')
            }}
          >
            <option value="">All types</option>
            {ALL_POLICY_TYPES.map((t) => (
              <option key={t} value={t}>
                {policyTypeLabel(t)}
              </option>
            ))}
          </Select>
        </div>
        <div className="w-40">
          <Select
            aria-label="Filter by policy status"
            value={status}
            onChange={(e) => {
              setPage(0)
              setStatus(e.target.value as PolicyStatus | '')
            }}
          >
            <option value="">All statuses</option>
            {ALL_POLICY_STATUSES.map((s) => (
              <option key={s} value={s}>
                {policyStatusLabel(s)}
              </option>
            ))}
          </Select>
        </div>
      </div>

      {policies.isLoading ? (
        <div className="grid gap-4 md:grid-cols-2">
          <div className="h-44 animate-pulse rounded-xl bg-white" />
          <div className="h-44 animate-pulse rounded-xl bg-white" />
        </div>
      ) : null}

      {policies.isError ? (
        <div className="space-y-3">
          <Alert>Policies could not be loaded.</Alert>
          <Button variant="outline" onClick={() => void policies.refetch()}>
            Try again
          </Button>
        </div>
      ) : null}

      {policies.data ? (
        policies.data.content.length === 0 ? (
          <EmptyState
            title="No policies found"
            description="Adjust your filters or check back after a policy has been issued."
          />
        ) : (
          <div className="space-y-4">
            <div className="grid gap-4 md:grid-cols-2">
              {policies.data.content.map((policy) => (
                <Card key={policy.id} className="transition-shadow hover:shadow-md">
                  <CardContent className="flex h-full flex-col gap-4 p-5">
                    <div className="flex items-start justify-between gap-3">
                      <div className="flex items-start gap-3">
                        <span className="flex h-10 w-10 shrink-0 items-center justify-center rounded-lg bg-navy-900/5 text-navy-800">
                          <Shield className="h-5 w-5" aria-hidden="true" />
                        </span>
                        <div>
                          <Link
                            to={`/app/policies/${policy.id}`}
                            className="font-semibold text-slate-900 hover:text-blue-700 hover:underline"
                          >
                            {policy.planName}
                          </Link>
                          <p className="text-xs text-slate-500">{policy.policyNumber}</p>
                        </div>
                      </div>
                      <PolicyStatusBadge status={policy.status} />
                    </div>

                    <div className="flex flex-wrap items-center gap-2">
                      <PolicyTypeBadge type={policy.policyType} />
                      {!isCustomer ? (
                        <span className="text-xs text-slate-500">
                          {policy.customer.firstName} {policy.customer.lastName}
                        </span>
                      ) : null}
                    </div>

                    <div className="grid grid-cols-3 gap-2 rounded-lg bg-slate-50 p-3 text-xs">
                      <div>
                        <p className="text-slate-500">Coverage</p>
                        <p className="mt-0.5 font-semibold text-slate-900">{formatCurrency(policy.coverageAmount)}</p>
                      </div>
                      <div>
                        <p className="text-slate-500">Max limit</p>
                        <p className="mt-0.5 font-semibold text-slate-900">{formatCurrency(policy.maxClaimLimit)}</p>
                      </div>
                      <div>
                        <p className="text-slate-500">Deductible</p>
                        <p className="mt-0.5 font-semibold text-slate-900">{formatCurrency(policy.deductible)}</p>
                      </div>
                    </div>

                    <div className="mt-auto flex flex-wrap items-center justify-between gap-2 pt-1 text-xs text-slate-600">
                      <span>
                        Valid {formatDate(policy.effectiveFrom)} – {formatDate(policy.effectiveUntil)}
                      </span>
                      <Link
                        to={`/app/policies/${policy.id}`}
                        className="font-medium text-blue-700 hover:text-blue-900 hover:underline"
                      >
                        View details →
                      </Link>
                    </div>
                  </CardContent>
                </Card>
              ))}
            </div>
            <div className="overflow-hidden rounded-xl border border-slate-200 bg-white">
              <Pagination
                page={policies.data.page}
                totalPages={policies.data.totalPages}
                totalElements={policies.data.totalElements}
                label="policies"
                onPageChange={setPage}
              />
            </div>
          </div>
        )
      ) : null}
    </div>
  )
}

function IssuePolicyPanel({ onCreated }: { onCreated: () => void }) {
  const queryClient = useQueryClient()
  const [error, setError] = useState<string | null>(null)
  const customers = useQuery({
    queryKey: ['staff', 'customers'],
    queryFn: fetchCustomers,
  })

  const {
    register,
    handleSubmit,
    formState: { errors },
  } = useForm<PolicyFormValues>({
    resolver: zodResolver(policyFormSchema),
    defaultValues: {
      policyType: 'AUTO',
      deductible: 500,
      effectiveFrom: '2026-01-01',
      effectiveUntil: '2026-12-31',
    },
  })

  const mutation = useMutation({
    mutationFn: (values: PolicyFormValues) =>
      createPolicy({
        customerId: values.customerId,
        policyType: values.policyType,
        planName: values.planName,
        description: values.description,
        coverageAmount: values.coverageAmount,
        deductible: values.deductible,
        maxClaimLimit: values.maxClaimLimit,
        effectiveFrom: values.effectiveFrom,
        effectiveUntil: values.effectiveUntil,
        coverages: values.coveragesText.split('\n').map((s) => s.trim()).filter(Boolean),
        exclusions: (values.exclusionsText ?? '').split('\n').map((s) => s.trim()).filter(Boolean),
      }),
    onSuccess: () => {
      void queryClient.invalidateQueries({ queryKey: ['policies'] })
      void queryClient.invalidateQueries({ queryKey: ['claim-stats'] })
      onCreated()
    },
    onError: (err) => setError(readApiError(err).message),
  })

  return (
    <Card>
      <CardHeader>
        <CardTitle className="text-lg">Issue new policy</CardTitle>
      </CardHeader>
      <CardContent>
        <form
          className="space-y-4"
          onSubmit={handleSubmit((values) => {
            setError(null)
            mutation.mutate(values)
          })}
        >
          {error ? <Alert>{error}</Alert> : null}
          <div className="grid gap-4 sm:grid-cols-2">
            <Field htmlFor="customerId" label="Customer" error={errors.customerId?.message}>
              <Select id="customerId" {...register('customerId')}>
                <option value="">Select customer...</option>
                {customers.data?.map((c) => (
                  <option key={c.id} value={c.id}>
                    {c.firstName} {c.lastName} ({c.email})
                  </option>
                ))}
              </Select>
            </Field>
            <Field htmlFor="policyType" label="Policy type" error={errors.policyType?.message}>
              <Select id="policyType" {...register('policyType')}>
                {ALL_POLICY_TYPES.map((t) => (
                  <option key={t} value={t}>
                    {policyTypeLabel(t)}
                  </option>
                ))}
              </Select>
            </Field>
          </div>
          <Field htmlFor="planName" label="Plan name" error={errors.planName?.message}>
            <Input id="planName" placeholder="e.g., Comprehensive Auto Shield" {...register('planName')} />
          </Field>
          <Field htmlFor="policyDescription" label="Description" error={errors.description?.message}>
            <Textarea id="policyDescription" rows={2} {...register('description')} />
          </Field>
          <div className="grid gap-4 sm:grid-cols-3">
            <Field htmlFor="coverageAmount" label="Coverage amount" error={errors.coverageAmount?.message}>
              <Input id="coverageAmount" type="number" step="0.01" {...register('coverageAmount', { valueAsNumber: true })} />
            </Field>
            <Field htmlFor="maxClaimLimit" label="Max claim limit" error={errors.maxClaimLimit?.message}>
              <Input id="maxClaimLimit" type="number" step="0.01" {...register('maxClaimLimit', { valueAsNumber: true })} />
            </Field>
            <Field htmlFor="deductible" label="Deductible" error={errors.deductible?.message}>
              <Input id="deductible" type="number" step="0.01" {...register('deductible', { valueAsNumber: true })} />
            </Field>
          </div>
          <div className="grid gap-4 sm:grid-cols-2">
            <Field htmlFor="effectiveFrom" label="Effective from" error={errors.effectiveFrom?.message}>
              <Input id="effectiveFrom" type="date" {...register('effectiveFrom')} />
            </Field>
            <Field htmlFor="effectiveUntil" label="Effective until" error={errors.effectiveUntil?.message}>
              <Input id="effectiveUntil" type="date" {...register('effectiveUntil')} />
            </Field>
          </div>
          <div className="grid gap-4 sm:grid-cols-2">
            <Field htmlFor="coveragesText" label="Coverages (one per line)" error={errors.coveragesText?.message}>
              <Textarea id="coveragesText" rows={3} placeholder="Collision damage&#10;Theft and vandalism" {...register('coveragesText')} />
            </Field>
            <Field htmlFor="exclusionsText" label="Exclusions (one per line)" error={errors.exclusionsText?.message}>
              <Textarea id="exclusionsText" rows={3} placeholder="Intentional damage&#10;Normal wear and tear" {...register('exclusionsText')} />
            </Field>
          </div>
          <div className="flex gap-2">
            <Button type="submit" disabled={mutation.isPending}>
              {mutation.isPending ? 'Issuing...' : 'Issue policy'}
            </Button>
            <Button type="button" variant="outline" onClick={onCreated}>
              Cancel
            </Button>
          </div>
        </form>
      </CardContent>
    </Card>
  )
}
