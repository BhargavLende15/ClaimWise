import { useQuery } from '@tanstack/react-query'
import { Clock, DollarSign, ShieldAlert, TrendingUp } from 'lucide-react'
import { fetchAnalyticsOverview } from '@/api/analytics'
import {
  FraudRiskDonutChart,
  MonthlyTrendsChart,
  OfficerWorkloadChart,
  PolicyTypeChart,
  StatusDistributionChart,
} from '@/components/analytics/AnalyticsCharts'
import { Alert } from '@/components/common/Alert'
import { StatCard } from '@/components/common/StatCard'
import { formatCurrency } from '@/utils/format'

export function AnalyticsPage() {
  const analytics = useQuery({
    queryKey: ['analytics-overview'],
    queryFn: fetchAnalyticsOverview,
  })

  return (
    <div className="mx-auto flex max-w-6xl flex-col gap-6">
      <div>
        <h1 className="text-2xl font-semibold text-slate-900">Analytics & Reporting</h1>
        <p className="mt-1 text-sm text-slate-600">
          Real-time PostgreSQL aggregations across claims, potential payouts, fraud risk signals, and team workload.
        </p>
      </div>

      {analytics.isLoading ? (
        <div className="grid gap-4 sm:grid-cols-2 lg:grid-cols-4">
          <div className="h-24 animate-pulse rounded-xl bg-white" />
          <div className="h-24 animate-pulse rounded-xl bg-white" />
          <div className="h-24 animate-pulse rounded-xl bg-white" />
          <div className="h-24 animate-pulse rounded-xl bg-white" />
        </div>
      ) : analytics.isError ? (
        <Alert>Analytics metrics could not be loaded.</Alert>
      ) : analytics.data ? (
        <>
          <div className="grid gap-4 sm:grid-cols-2 lg:grid-cols-4">
            <StatCard
              label="Total claimed"
              value={formatCurrency(analytics.data.totalClaimedAmount)}
              hint={`${analytics.data.totalClaims} total claims`}
              icon={<DollarSign className="h-5 w-5" aria-hidden="true" />}
              tone="blue"
            />
            <StatCard
              label="Est. potential payout"
              value={formatCurrency(analytics.data.totalPotentialPayout)}
              hint="Deductible & limit adjusted"
              icon={<TrendingUp className="h-5 w-5" aria-hidden="true" />}
              tone="emerald"
            />
            <StatCard
              label="Avg processing time"
              value={
                analytics.data.averageProcessingHours !== null
                  ? `${analytics.data.averageProcessingHours} hrs`
                  : 'N/A'
              }
              hint={`${analytics.data.approvedOrSettledClaims + analytics.data.rejectedClaims} resolved`}
              icon={<Clock className="h-5 w-5" aria-hidden="true" />}
              tone="purple"
            />
            <StatCard
              label="Unassigned queue"
              value={analytics.data.unassignedClaims}
              hint={`${analytics.data.openClaims} open claims`}
              icon={<ShieldAlert className="h-5 w-5" aria-hidden="true" />}
              tone="amber"
            />
          </div>

          <div className="grid gap-6 lg:grid-cols-2">
            <StatusDistributionChart data={analytics.data.statusDistribution} />
            <MonthlyTrendsChart data={analytics.data.monthlyTrends} />
            <PolicyTypeChart data={analytics.data.policyTypeDistribution} />
            <FraudRiskDonutChart data={analytics.data.fraudRiskDistribution} />
          </div>

          <OfficerWorkloadChart data={analytics.data.officerWorkload} />
        </>
      ) : null}
    </div>
  )
}
