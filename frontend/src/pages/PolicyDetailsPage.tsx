import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { ArrowLeft, CheckCircle2, FilePlus2, XCircle } from 'lucide-react'
import { useState } from 'react'
import { Link, useParams } from 'react-router-dom'
import { readApiError } from '@/api/errors'
import { fetchPolicy, updatePolicyStatus } from '@/api/policies'
import { Alert } from '@/components/common/Alert'
import { PolicyStatusBadge, PolicyTypeBadge } from '@/components/common/StatusBadge'
import { Button } from '@/components/ui/button'
import { Card, CardContent, CardHeader, CardTitle } from '@/components/ui/card'
import { Select } from '@/components/ui/select'
import { useAuth } from '@/features/auth/AuthProvider'
import type { PolicyStatus } from '@/types/policy'
import { ALL_POLICY_STATUSES, formatCurrency, formatDate, policyStatusLabel } from '@/utils/format'

export function PolicyDetailsPage() {
  const { id } = useParams<{ id: string }>()
  const { user } = useAuth()
  const queryClient = useQueryClient()
  const [statusFeedback, setStatusFeedback] = useState<{ tone: 'success' | 'error'; message: string } | null>(null)

  const policy = useQuery({
    queryKey: ['policy', id],
    queryFn: () => fetchPolicy(id!),
    enabled: Boolean(id),
  })

  const statusMutation = useMutation({
    mutationFn: (nextStatus: PolicyStatus) => updatePolicyStatus(id!, nextStatus),
    onSuccess: (updated) => {
      setStatusFeedback({ tone: 'success', message: `Policy status updated to ${policyStatusLabel(updated.status)}.` })
      void queryClient.invalidateQueries({ queryKey: ['policy', id] })
      void queryClient.invalidateQueries({ queryKey: ['policies'] })
    },
    onError: (err) => setStatusFeedback({ tone: 'error', message: readApiError(err).message }),
  })

  if (policy.isLoading) {
    return <div className="mx-auto h-64 max-w-5xl animate-pulse rounded-xl bg-white" />
  }

  if (policy.isError || !policy.data) {
    return (
      <div className="mx-auto max-w-5xl space-y-4">
        <Link to="/app/policies" className="inline-flex items-center gap-1.5 text-sm font-medium text-blue-700 hover:underline">
          <ArrowLeft className="h-4 w-4" aria-hidden="true" />
          Back to policies
        </Link>
        <Alert>{readApiError(policy.error).message || 'Policy could not be loaded.'}</Alert>
      </div>
    )
  }

  const data = policy.data
  const isCustomer = user?.role === 'CUSTOMER'
  const isAdmin = user?.role === 'ADMIN'

  return (
    <div className="mx-auto flex max-w-5xl flex-col gap-6">
      <Link to="/app/policies" className="inline-flex w-fit items-center gap-1.5 text-sm font-medium text-blue-700 hover:underline">
        <ArrowLeft className="h-4 w-4" aria-hidden="true" />
        Back to policies
      </Link>

      <div className="flex flex-wrap items-start justify-between gap-4">
        <div className="space-y-1">
          <div className="flex flex-wrap items-center gap-2">
            <h1 className="text-2xl font-semibold text-slate-900">{data.planName}</h1>
            <PolicyStatusBadge status={data.status} />
            <PolicyTypeBadge type={data.policyType} />
          </div>
          <p className="text-sm text-slate-600">{data.policyNumber}</p>
        </div>

        {isCustomer ? (
          <Button asChild>
            <Link to={`/app/claims/new?policyId=${data.id}`}>
              <FilePlus2 className="h-4 w-4" aria-hidden="true" />
              Submit claim
            </Link>
          </Button>
        ) : null}
      </div>

      {statusFeedback ? <Alert tone={statusFeedback.tone}>{statusFeedback.message}</Alert> : null}

      <div className="grid gap-4 sm:grid-cols-2 lg:grid-cols-4">
        <MetricBox label="Total coverage" value={formatCurrency(data.coverageAmount)} />
        <MetricBox label="Max claim limit" value={formatCurrency(data.maxClaimLimit)} />
        <MetricBox label="Deductible" value={formatCurrency(data.deductible)} />
        <MetricBox label="Validity window" value={`${formatDate(data.effectiveFrom)} – ${formatDate(data.effectiveUntil)}`} />
      </div>

      <Card>
        <CardHeader>
          <CardTitle className="text-base">Policy overview</CardTitle>
        </CardHeader>
        <CardContent className="space-y-4">
          <p className="text-sm leading-6 text-slate-700">{data.description}</p>
          <div className="border-t border-slate-100 pt-3 text-sm text-slate-600">
            <span className="font-medium text-slate-800">Policyholder:</span>{' '}
            {data.customer.firstName} {data.customer.lastName} ({data.customer.email})
          </div>
          {isAdmin ? (
            <div className="flex flex-wrap items-center gap-3 border-t border-slate-100 pt-4">
              <span className="text-sm font-medium text-slate-700">Change status:</span>
              <div className="w-44">
                <Select
                  aria-label="Policy status"
                  value={data.status}
                  disabled={statusMutation.isPending}
                  onChange={(e) => statusMutation.mutate(e.target.value as PolicyStatus)}
                >
                  {ALL_POLICY_STATUSES.map((s) => (
                    <option key={s} value={s}>
                      {policyStatusLabel(s)}
                    </option>
                  ))}
                </Select>
              </div>
            </div>
          ) : null}
        </CardContent>
      </Card>

      <div className="grid gap-4 md:grid-cols-2">
        <Card>
          <CardHeader>
            <CardTitle className="text-base">Covered events</CardTitle>
          </CardHeader>
          <CardContent>
            <ul className="space-y-2.5 text-sm text-slate-700">
              {data.coverages.map((item) => (
                <li key={item} className="flex items-start gap-2">
                  <CheckCircle2 className="mt-0.5 h-4 w-4 shrink-0 text-emerald-600" aria-hidden="true" />
                  <span>{item}</span>
                </li>
              ))}
            </ul>
          </CardContent>
        </Card>

        <Card>
          <CardHeader>
            <CardTitle className="text-base">Exclusions</CardTitle>
          </CardHeader>
          <CardContent>
            {data.exclusions.length === 0 ? (
              <p className="text-sm text-slate-500">No exclusions listed for this policy.</p>
            ) : (
              <ul className="space-y-2.5 text-sm text-slate-700">
                {data.exclusions.map((item) => (
                  <li key={item} className="flex items-start gap-2">
                    <XCircle className="mt-0.5 h-4 w-4 shrink-0 text-red-500" aria-hidden="true" />
                    <span>{item}</span>
                  </li>
                ))}
              </ul>
            )}
          </CardContent>
        </Card>
      </div>
    </div>
  )
}

function MetricBox({ label, value }: { label: string; value: string }) {
  return (
    <Card>
      <CardContent className="p-4">
        <p className="text-xs font-medium uppercase tracking-wide text-slate-500">{label}</p>
        <p className="mt-1 text-base font-semibold text-slate-900">{value}</p>
      </CardContent>
    </Card>
  )
}
