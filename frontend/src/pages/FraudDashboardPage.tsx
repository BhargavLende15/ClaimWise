import { useQuery } from '@tanstack/react-query'
import { AlertTriangle, CheckCircle2, ShieldAlert, ShieldCheck } from 'lucide-react'
import { Link } from 'react-router-dom'
import { fetchFraudDashboard } from '@/api/fraud'
import { Alert } from '@/components/common/Alert'
import { EmptyState } from '@/components/common/EmptyState'
import { StatCard } from '@/components/common/StatCard'
import { ClaimStatusBadge, PolicyTypeBadge } from '@/components/common/StatusBadge'
import { RiskLevelBadge } from '@/components/fraud/FraudRiskPanel'
import { Card, CardContent, CardDescription, CardHeader, CardTitle } from '@/components/ui/card'
import { formatCurrency, formatDateTime } from '@/utils/format'

export function FraudDashboardPage() {
  const dashboard = useQuery({
    queryKey: ['fraud-dashboard'],
    queryFn: fetchFraudDashboard,
  })

  return (
    <div className="mx-auto flex max-w-6xl flex-col gap-6">
      <div>
        <h1 className="text-2xl font-semibold text-slate-900">Fraud Risk Dashboard</h1>
        <p className="mt-1 text-sm text-slate-600">
          Explainable automated investigation signals across assessed claims. Scores prioritize review and never prove fraud.
        </p>
      </div>

      {dashboard.isLoading ? (
        <div className="grid gap-4 sm:grid-cols-2 lg:grid-cols-4">
          <div className="h-24 animate-pulse rounded-xl bg-white" />
          <div className="h-24 animate-pulse rounded-xl bg-white" />
          <div className="h-24 animate-pulse rounded-xl bg-white" />
          <div className="h-24 animate-pulse rounded-xl bg-white" />
        </div>
      ) : dashboard.isError ? (
        <Alert>Fraud dashboard metrics could not be loaded.</Alert>
      ) : dashboard.data ? (
        <>
          <Alert tone="info">{dashboard.data.disclaimer}</Alert>

          <div className="grid gap-4 sm:grid-cols-2 lg:grid-cols-4">
            <StatCard
              label="Assessed claims"
              value={dashboard.data.totalAssessedClaims}
              icon={<ShieldCheck className="h-5 w-5" aria-hidden="true" />}
              tone="blue"
            />
            <StatCard
              label="High risk (60–100)"
              value={dashboard.data.highRiskCount}
              icon={<ShieldAlert className="h-5 w-5" aria-hidden="true" />}
              tone="purple"
            />
            <StatCard
              label="Medium risk (30–59)"
              value={dashboard.data.mediumRiskCount}
              icon={<AlertTriangle className="h-5 w-5" aria-hidden="true" />}
              tone="amber"
            />
            <StatCard
              label="Low risk (0–29)"
              value={dashboard.data.lowRiskCount}
              icon={<CheckCircle2 className="h-5 w-5" aria-hidden="true" />}
              tone="emerald"
            />
          </div>

          {dashboard.data.totalAssessedClaims > 0 ? (
            <Card>
              <CardHeader>
                <CardTitle className="text-base">Risk distribution</CardTitle>
                <CardDescription>Proportion of assessed claims by classification level</CardDescription>
              </CardHeader>
              <CardContent className="space-y-3">
                <DistributionBar
                  label="High risk"
                  count={dashboard.data.highRiskCount}
                  total={dashboard.data.totalAssessedClaims}
                  barClass="bg-red-500"
                />
                <DistributionBar
                  label="Medium risk"
                  count={dashboard.data.mediumRiskCount}
                  total={dashboard.data.totalAssessedClaims}
                  barClass="bg-amber-500"
                />
                <DistributionBar
                  label="Low risk"
                  count={dashboard.data.lowRiskCount}
                  total={dashboard.data.totalAssessedClaims}
                  barClass="bg-emerald-500"
                />
              </CardContent>
            </Card>
          ) : null}

          <Card>
            <CardHeader>
              <CardTitle className="text-base">Latest assessed claims</CardTitle>
              <CardDescription>Sorted by highest risk score first</CardDescription>
            </CardHeader>
            <CardContent className="px-0 pb-0 pt-4">
              {dashboard.data.assessedClaims.length === 0 ? (
                <div className="px-6 pb-6">
                  <EmptyState
                    title="No claims assessed yet"
                    description="Open any claim in the Claims Queue and click 'Run risk check' to generate persisted fraud risk indicators."
                  />
                </div>
              ) : (
                <div className="overflow-x-auto">
                  <table className="min-w-full text-left text-sm">
                    <thead className="bg-slate-50 text-xs uppercase tracking-wide text-slate-500">
                      <tr>
                        <th className="px-4 py-3 font-medium">Claim</th>
                        <th className="px-4 py-3 font-medium">Customer</th>
                        <th className="px-4 py-3 font-medium">Risk</th>
                        <th className="px-4 py-3 font-medium">Signals</th>
                        <th className="px-4 py-3 font-medium">Claim status</th>
                        <th className="px-4 py-3 font-medium">Amount</th>
                        <th className="px-4 py-3 font-medium">Assessed</th>
                      </tr>
                    </thead>
                    <tbody>
                      {dashboard.data.assessedClaims.map((item) => (
                        <tr key={item.assessmentId} className="border-t border-slate-100 hover:bg-slate-50/70">
                          <td className="px-4 py-3">
                            <Link
                              to={`/app/claims/${item.claimId}`}
                              className="font-medium text-blue-700 hover:underline"
                            >
                              {item.claimNumber}
                            </Link>
                            <div className="mt-0.5 flex items-center gap-1.5">
                              <PolicyTypeBadge type={item.policyType} />
                              <span className="max-w-[180px] truncate text-xs text-slate-500">{item.title}</span>
                            </div>
                          </td>
                          <td className="px-4 py-3 text-slate-700">{item.customerName}</td>
                          <td className="px-4 py-3">
                            <div className="flex items-center gap-2">
                              <RiskLevelBadge level={item.riskLevel} />
                              <span className="font-semibold text-slate-900">{item.riskScore}</span>
                            </div>
                          </td>
                          <td className="px-4 py-3 text-slate-700">{item.indicatorCount}</td>
                          <td className="px-4 py-3">
                            <ClaimStatusBadge status={item.claimStatus} />
                          </td>
                          <td className="px-4 py-3 font-medium text-slate-900">{formatCurrency(item.claimedAmount)}</td>
                          <td className="px-4 py-3 text-xs text-slate-500 whitespace-nowrap">
                            {formatDateTime(item.evaluatedAt)}
                          </td>
                        </tr>
                      ))}
                    </tbody>
                  </table>
                </div>
              )}
            </CardContent>
          </Card>
        </>
      ) : null}
    </div>
  )
}

function DistributionBar({
  label,
  count,
  total,
  barClass,
}: {
  label: string
  count: number
  total: number
  barClass: string
}) {
  const pct = total > 0 ? Math.round((count / total) * 100) : 0
  return (
    <div className="space-y-1">
      <div className="flex justify-between text-xs text-slate-600">
        <span className="font-medium text-slate-800">{label}</span>
        <span>
          {count} ({pct}%)
        </span>
      </div>
      <div className="h-2.5 w-full overflow-hidden rounded-full bg-slate-100">
        <div className={`h-full rounded-full transition-all ${barClass}`} style={{ width: `${pct}%` }} />
      </div>
    </div>
  )
}
