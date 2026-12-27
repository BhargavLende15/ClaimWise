import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { AlertTriangle, CheckCircle2, History, Play, XCircle } from 'lucide-react'
import { useState } from 'react'
import { readApiError } from '@/api/errors'
import { fetchLatestValidation, fetchValidationHistory, runPolicyValidation } from '@/api/validation'
import { Alert } from '@/components/common/Alert'
import { Button } from '@/components/ui/button'
import { Card, CardContent, CardDescription, CardHeader, CardTitle } from '@/components/ui/card'
import { cn } from '@/lib/utils'
import type { ValidationCheckStatus, ValidationOverallStatus } from '@/types/validation'
import { formatCurrency, formatDateTime } from '@/utils/format'

const overallBadge: Record<ValidationOverallStatus, { label: string; className: string }> = {
  ELIGIBLE: { label: 'Eligible', className: 'border-emerald-200 bg-emerald-50 text-emerald-800' },
  REVIEW_REQUIRED: { label: 'Review required', className: 'border-amber-200 bg-amber-50 text-amber-800' },
  INELIGIBLE: { label: 'Ineligible', className: 'border-red-200 bg-red-50 text-red-700' },
}

function CheckIcon({ status }: { status: ValidationCheckStatus }) {
  if (status === 'PASSED') {
    return <CheckCircle2 className="mt-0.5 h-4 w-4 shrink-0 text-emerald-600" aria-hidden="true" />
  }
  if (status === 'WARNING') {
    return <AlertTriangle className="mt-0.5 h-4 w-4 shrink-0 text-amber-600" aria-hidden="true" />
  }
  return <XCircle className="mt-0.5 h-4 w-4 shrink-0 text-red-600" aria-hidden="true" />
}

export function PolicyValidationPanel({
  claimId,
  canRun,
}: {
  claimId: string
  canRun: boolean
}) {
  const queryClient = useQueryClient()
  const [showHistory, setShowHistory] = useState(false)
  const [actionError, setActionError] = useState<string | null>(null)

  const latest = useQuery({
    queryKey: ['claim-validation', claimId],
    queryFn: () => fetchLatestValidation(claimId),
  })

  const history = useQuery({
    queryKey: ['claim-validation-history', claimId],
    queryFn: () => fetchValidationHistory(claimId),
    enabled: canRun && showHistory,
  })

  const runMutation = useMutation({
    mutationFn: () => runPolicyValidation(claimId),
    onSuccess: (result) => {
      setActionError(null)
      queryClient.setQueryData(['claim-validation', claimId], result)
      void queryClient.invalidateQueries({ queryKey: ['claim-validation-history', claimId] })
    },
    onError: (err) => setActionError(readApiError(err).message),
  })

  return (
    <Card>
      <CardHeader className="flex-row flex-wrap items-start justify-between gap-3">
        <div>
          <CardTitle className="text-base">Deterministic policy validation</CardTitle>
          <CardDescription>
            Java business-rule checks on ownership, policy status, dates, coverages, exclusions, deductible, and limits.
          </CardDescription>
        </div>
        <div className="flex flex-wrap gap-2">
          {canRun && latest.data ? (
            <Button
              size="sm"
              variant="outline"
              onClick={() => setShowHistory((prev) => !prev)}
            >
              <History className="h-3.5 w-3.5" aria-hidden="true" />
              {showHistory ? 'Hide history' : 'History'}
            </Button>
          ) : null}
          {canRun ? (
            <Button
              size="sm"
              disabled={runMutation.isPending}
              onClick={() => runMutation.mutate()}
            >
              <Play className="h-3.5 w-3.5" aria-hidden="true" />
              {runMutation.isPending ? 'Validating...' : latest.data ? 'Re-run validation' : 'Run validation'}
            </Button>
          ) : null}
        </div>
      </CardHeader>

      <CardContent className="space-y-4">
        {actionError ? <Alert>{actionError}</Alert> : null}

        {latest.isLoading ? (
          <div className="h-28 animate-pulse rounded-lg bg-slate-100" />
        ) : latest.isError ? (
          <Alert>Policy validation results could not be loaded.</Alert>
        ) : !latest.data ? (
          <p className="rounded-lg border border-dashed border-slate-200 bg-slate-50 px-4 py-6 text-center text-sm text-slate-500">
            {canRun
              ? 'No policy validation has been run yet. Click "Run validation" to compute eligibility and estimated payout.'
              : 'Policy eligibility review has not been completed yet.'}
          </p>
        ) : (
          <div className="space-y-4">
            <div className="flex flex-wrap items-center justify-between gap-3 rounded-lg border border-slate-200 bg-slate-50 p-3">
              <div className="space-y-1">
                <span
                  className={cn(
                    'inline-flex items-center rounded-full border px-2.5 py-0.5 text-xs font-semibold',
                    overallBadge[latest.data.overallStatus].className,
                  )}
                >
                  {overallBadge[latest.data.overallStatus].label}
                </span>
                <p className="text-sm text-slate-700">{latest.data.summary}</p>
              </div>
              <p className="text-xs text-slate-500">
                Checked {formatDateTime(latest.data.evaluatedAt)} by {latest.data.evaluatedBy.firstName}
              </p>
            </div>

            <div className="grid gap-3 sm:grid-cols-4">
              <AmountTile label="Claimed" value={formatCurrency(latest.data.claimedAmount)} />
              <AmountTile label="Deductible" value={`− ${formatCurrency(latest.data.deductibleApplied)}`} />
              <AmountTile label="Max limit" value={formatCurrency(latest.data.maxClaimLimit)} />
              <AmountTile
                label="Est. eligible payout"
                value={formatCurrency(latest.data.eligibleAmount)}
                highlight={latest.data.overallStatus !== 'INELIGIBLE'}
              />
            </div>

            <ul className="divide-y divide-slate-100 overflow-hidden rounded-lg border border-slate-200">
              {latest.data.checks.map((check) => (
                <li key={check.id} className="flex items-start gap-2.5 bg-white px-3.5 py-2.5 text-sm">
                  <CheckIcon status={check.status} />
                  <div className="min-w-0 flex-1">
                    <div className="flex flex-wrap items-center justify-between gap-2">
                      <span className="font-medium text-slate-900">{check.label}</span>
                      <span
                        className={cn(
                          'text-[11px] font-semibold uppercase tracking-wide',
                          check.status === 'PASSED'
                            ? 'text-emerald-700'
                            : check.status === 'WARNING'
                              ? 'text-amber-700'
                              : 'text-red-700',
                        )}
                      >
                        {check.status}
                      </span>
                    </div>
                    <p className="mt-0.5 text-xs leading-5 text-slate-600">{check.message}</p>
                  </div>
                </li>
              ))}
            </ul>

            {showHistory && history.data ? (
              <div className="space-y-2 border-t border-slate-100 pt-3">
                <p className="text-xs font-semibold uppercase tracking-wide text-slate-500">
                  Validation run history ({history.data.length})
                </p>
                <ul className="space-y-1.5 text-xs text-slate-600">
                  {history.data.map((run) => (
                    <li key={run.id} className="flex flex-wrap items-center justify-between gap-2 rounded-md bg-slate-50 px-3 py-1.5">
                      <span>
                        <span className="font-medium text-slate-800">{overallBadge[run.overallStatus].label}</span> · Eligible{' '}
                        {formatCurrency(run.eligibleAmount)}
                      </span>
                      <span>
                        {run.evaluatedBy.firstName} {run.evaluatedBy.lastName} · {formatDateTime(run.evaluatedAt)}
                      </span>
                    </li>
                  ))}
                </ul>
              </div>
            ) : null}
          </div>
        )}
      </CardContent>
    </Card>
  )
}

function AmountTile({ label, value, highlight = false }: { label: string; value: string; highlight?: boolean }) {
  return (
    <div
      className={cn(
        'rounded-lg border px-3 py-2.5',
        highlight ? 'border-emerald-200 bg-emerald-50/70' : 'border-slate-200 bg-white',
      )}
    >
      <p className="text-[11px] font-medium uppercase tracking-wide text-slate-500">{label}</p>
      <p className={cn('mt-0.5 text-sm font-semibold', highlight ? 'text-emerald-900' : 'text-slate-900')}>
        {value}
      </p>
    </div>
  )
}
