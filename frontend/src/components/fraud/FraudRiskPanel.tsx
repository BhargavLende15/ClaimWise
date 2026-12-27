import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { History, ShieldAlert } from 'lucide-react'
import { useState } from 'react'
import { readApiError } from '@/api/errors'
import { fetchFraudHistory, fetchLatestFraudAssessment, runFraudAssessment } from '@/api/fraud'
import { Alert } from '@/components/common/Alert'
import { Button } from '@/components/ui/button'
import { Card, CardContent, CardDescription, CardHeader, CardTitle } from '@/components/ui/card'
import { cn } from '@/lib/utils'
import type { RiskLevel } from '@/types/fraud'
import { formatDateTime } from '@/utils/format'

const riskStyles: Record<RiskLevel, { badge: string; ring: string; text: string }> = {
  LOW: {
    badge: 'border-emerald-200 bg-emerald-50 text-emerald-800',
    ring: 'stroke-emerald-500',
    text: 'text-emerald-700',
  },
  MEDIUM: {
    badge: 'border-amber-200 bg-amber-50 text-amber-800',
    ring: 'stroke-amber-500',
    text: 'text-amber-700',
  },
  HIGH: {
    badge: 'border-red-200 bg-red-50 text-red-700',
    ring: 'stroke-red-500',
    text: 'text-red-700',
  },
}

export function RiskLevelBadge({ level }: { level: RiskLevel }) {
  return (
    <span className={cn('inline-flex items-center rounded-full border px-2 py-0.5 text-xs font-semibold', riskStyles[level].badge)}>
      {level}
    </span>
  )
}

export function FraudRiskPanel({ claimId }: { claimId: string }) {
  const queryClient = useQueryClient()
  const [showHistory, setShowHistory] = useState(false)
  const [actionError, setActionError] = useState<string | null>(null)

  const latest = useQuery({
    queryKey: ['claim-fraud', claimId],
    queryFn: () => fetchLatestFraudAssessment(claimId),
  })

  const history = useQuery({
    queryKey: ['claim-fraud-history', claimId],
    queryFn: () => fetchFraudHistory(claimId),
    enabled: showHistory,
  })

  const runMutation = useMutation({
    mutationFn: () => runFraudAssessment(claimId),
    onSuccess: (assessment) => {
      setActionError(null)
      queryClient.setQueryData(['claim-fraud', claimId], assessment)
      void queryClient.invalidateQueries({ queryKey: ['claim-fraud-history', claimId] })
      void queryClient.invalidateQueries({ queryKey: ['fraud-dashboard'] })
    },
    onError: (err) => setActionError(readApiError(err).message),
  })

  const score = latest.data?.riskScore ?? 0
  const level = latest.data?.riskLevel ?? 'LOW'
  const circumference = 2 * Math.PI * 36
  const dashOffset = circumference - (score / 100) * circumference

  return (
    <Card>
      <CardHeader>
        <CardTitle className="flex items-center gap-2 text-base">
          <ShieldAlert className="h-4 w-4 text-navy-800" aria-hidden="true" />
          Fraud risk signals
        </CardTitle>
        <CardDescription>Explainable investigation indicators (0–100)</CardDescription>
      </CardHeader>
      <CardContent className="space-y-4">
        {actionError ? <Alert>{actionError}</Alert> : null}

        <div className="flex flex-wrap gap-2">
          <Button size="sm" className="flex-1" disabled={runMutation.isPending} onClick={() => runMutation.mutate()}>
            {runMutation.isPending ? 'Analyzing...' : latest.data ? 'Re-run risk check' : 'Run risk check'}
          </Button>
          {latest.data ? (
            <Button size="sm" variant="outline" onClick={() => setShowHistory((prev) => !prev)}>
              <History className="h-3.5 w-3.5" aria-hidden="true" />
              {showHistory ? 'Hide' : 'History'}
            </Button>
          ) : null}
        </div>

        {latest.isLoading ? (
          <div className="h-28 animate-pulse rounded-lg bg-slate-100" />
        ) : latest.isError ? (
          <Alert>Fraud risk assessment could not be loaded.</Alert>
        ) : !latest.data ? (
          <p className="rounded-lg border border-dashed border-slate-200 bg-slate-50 px-3 py-5 text-center text-xs text-slate-500">
            No risk assessment recorded yet. Run a check to screen duplicate hashes, invoice numbers, amounts, and dates.
          </p>
        ) : (
          <div className="space-y-4">
            <div className="flex items-center gap-4 rounded-lg border border-slate-200 bg-slate-50 p-3">
              <div className="relative flex h-20 w-20 shrink-0 items-center justify-center">
                <svg viewBox="0 0 88 88" className="h-20 w-20 -rotate-90" aria-hidden="true">
                  <circle cx="44" cy="44" r="36" fill="none" stroke="#e2e8f0" strokeWidth="8" />
                  <circle
                    cx="44"
                    cy="44"
                    r="36"
                    fill="none"
                    strokeWidth="8"
                    strokeLinecap="round"
                    strokeDasharray={circumference}
                    strokeDashoffset={dashOffset}
                    className={riskStyles[level].ring}
                  />
                </svg>
                <span className={cn('absolute text-lg font-bold', riskStyles[level].text)}>{score}</span>
              </div>
              <div className="min-w-0 space-y-1">
                <RiskLevelBadge level={level} />
                <p className="text-xs leading-5 text-slate-700">{latest.data.summary}</p>
                <p className="text-[11px] text-slate-500">{formatDateTime(latest.data.evaluatedAt)}</p>
              </div>
            </div>

            <p className="rounded-md border border-blue-100 bg-blue-50/70 px-2.5 py-2 text-[11px] leading-4 text-blue-900">
              {latest.data.disclaimer}
            </p>

            {latest.data.indicators.length > 0 ? (
              <ul className="space-y-2.5">
                {latest.data.indicators.map((ind) => (
                  <li key={ind.id} className="rounded-lg border border-slate-200 bg-white p-3 text-xs">
                    <div className="flex items-start justify-between gap-2">
                      <span className="font-semibold text-slate-900">{ind.title}</span>
                      <span className={cn('shrink-0 font-semibold', riskStyles[ind.severity].text)}>
                        +{ind.scoreContribution}
                      </span>
                    </div>
                    <p className="mt-1 leading-5 text-slate-600">{ind.explanation}</p>
                    {ind.evidenceReference ? (
                      <p className="mt-1.5 rounded bg-slate-50 px-2 py-1 font-mono text-[11px] text-slate-600">
                        {ind.evidenceReference}
                      </p>
                    ) : null}
                  </li>
                ))}
              </ul>
            ) : (
              <p className="text-xs text-emerald-700">No risk indicators triggered.</p>
            )}

            {showHistory && history.data ? (
              <div className="space-y-1.5 border-t border-slate-100 pt-3">
                <p className="text-[11px] font-semibold uppercase tracking-wide text-slate-500">
                  Risk history ({history.data.length})
                </p>
                <ul className="space-y-1 text-xs">
                  {history.data.map((item) => (
                    <li key={item.id} className="flex items-center justify-between gap-2 rounded bg-slate-50 px-2.5 py-1.5">
                      <span className="flex items-center gap-1.5">
                        <RiskLevelBadge level={item.riskLevel} />
                        <span className="font-medium text-slate-800">{item.riskScore}/100</span>
                      </span>
                      <span className="text-[11px] text-slate-500">{formatDateTime(item.evaluatedAt)}</span>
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
