import { useQuery } from '@tanstack/react-query'
import { AlertCircle, BarChart3, CheckCircle2, ClipboardList, FilePlus2, Shield, UserCheck } from 'lucide-react'
import { Link } from 'react-router-dom'
import { fetchAnalyticsOverview, fetchCustomerAnalytics } from '@/api/analytics'
import { fetchClaims, fetchClaimStats } from '@/api/claims'
import { fetchPolicies } from '@/api/policies'
import {
  FraudRiskDonutChart,
  PolicyTypeChart,
  StatusDistributionChart,
} from '@/components/analytics/AnalyticsCharts'
import { ClaimTable } from '@/components/claims/ClaimTable'
import { Alert } from '@/components/common/Alert'
import { EmptyState } from '@/components/common/EmptyState'
import { StatCard } from '@/components/common/StatCard'
import { PolicyStatusBadge, PolicyTypeBadge } from '@/components/common/StatusBadge'
import { Button } from '@/components/ui/button'
import { Card, CardContent, CardDescription, CardHeader, CardTitle } from '@/components/ui/card'
import { useAuth } from '@/features/auth/AuthProvider'
import { formatCurrency } from '@/utils/format'
import { roleLabel } from '@/utils/roles'

export function DashboardPage() {
  const { user } = useAuth()
  const isCustomer = user?.role === 'CUSTOMER'
  const isOfficer = user?.role === 'CLAIM_OFFICER'
  const isInvestigator = user?.role === 'INVESTIGATOR'
  const isStaff = !isCustomer && Boolean(user)

  const stats = useQuery({
    queryKey: ['claim-stats', user?.id],
    queryFn: fetchClaimStats,
    enabled: Boolean(user),
  })

  const staffAnalytics = useQuery({
    queryKey: ['analytics-overview'],
    queryFn: fetchAnalyticsOverview,
    enabled: isStaff,
  })

  const customerAnalytics = useQuery({
    queryKey: ['analytics-customer', user?.id],
    queryFn: fetchCustomerAnalytics,
    enabled: Boolean(user) && isCustomer,
  })

  const recentClaims = useQuery({
    queryKey: ['claims', 'dashboard', user?.role],
    queryFn: () =>
      fetchClaims({
        scope: isOfficer ? 'assigned' : 'all',
        page: 0,
        size: 5,
      }),
    enabled: Boolean(user),
  })

  const myPolicies = useQuery({
    queryKey: ['policies', 'dashboard', user?.id],
    queryFn: () => fetchPolicies({ page: 0, size: 4 }),
    enabled: Boolean(user) && isCustomer,
  })

  if (!user) {
    return null
  }

  return (
    <div className="mx-auto flex max-w-6xl flex-col gap-6">
      <div className="flex flex-wrap items-start justify-between gap-4">
        <div>
          <h1 className="text-2xl font-semibold text-slate-900">Welcome, {user.firstName}</h1>
          <p className="mt-1 text-sm text-slate-600">
            {roleLabel(user.role)} dashboard — live claims, policy, and analytics overview.
          </p>
        </div>
        <div className="flex flex-wrap gap-2">
          {isCustomer ? (
            <Button asChild>
              <Link to="/app/claims/new">
                <FilePlus2 className="h-4 w-4" aria-hidden="true" />
                Submit claim
              </Link>
            </Button>
          ) : (
            <>
              <Button asChild variant="outline">
                <Link to="/app/analytics">
                  <BarChart3 className="h-4 w-4" aria-hidden="true" />
                  Full analytics
                </Link>
              </Button>
              <Button asChild>
                <Link to="/app/claims">{isInvestigator ? 'Open cases' : 'Open claims queue'}</Link>
              </Button>
            </>
          )}
        </div>
      </div>

      {stats.isLoading ? (
        <div className="grid gap-4 sm:grid-cols-2 lg:grid-cols-4">
          <div className="h-24 animate-pulse rounded-xl bg-white" />
          <div className="h-24 animate-pulse rounded-xl bg-white" />
          <div className="h-24 animate-pulse rounded-xl bg-white" />
          <div className="h-24 animate-pulse rounded-xl bg-white" />
        </div>
      ) : stats.isError ? (
        <Alert>Dashboard metrics could not be loaded.</Alert>
      ) : stats.data ? (
        <div className="grid gap-4 sm:grid-cols-2 lg:grid-cols-4">
          {isCustomer ? (
            <>
              <StatCard
                label="Active policies"
                value={stats.data.activePolicies}
                icon={<Shield className="h-5 w-5" aria-hidden="true" />}
                tone="blue"
              />
              <StatCard
                label="Open claims"
                value={stats.data.openClaims}
                icon={<ClipboardList className="h-5 w-5" aria-hidden="true" />}
                tone="amber"
              />
              <StatCard
                label="Drafts / action needed"
                value={stats.data.actionRequiredClaims}
                icon={<AlertCircle className="h-5 w-5" aria-hidden="true" />}
                tone="purple"
              />
              <StatCard
                label="Resolved claims"
                value={stats.data.resolvedClaims}
                icon={<CheckCircle2 className="h-5 w-5" aria-hidden="true" />}
                tone="emerald"
              />
            </>
          ) : isOfficer ? (
            <>
              <StatCard
                label="Assigned to me"
                value={stats.data.assignedToMe}
                hint="Open claims"
                icon={<UserCheck className="h-5 w-5" aria-hidden="true" />}
                tone="blue"
              />
              <StatCard
                label="Unassigned queue"
                value={stats.data.unassignedClaims}
                icon={<AlertCircle className="h-5 w-5" aria-hidden="true" />}
                tone="amber"
              />
              <StatCard
                label="Open claims"
                value={stats.data.openClaims}
                icon={<ClipboardList className="h-5 w-5" aria-hidden="true" />}
                tone="purple"
              />
              <StatCard
                label="Potential payout"
                value={staffAnalytics.data ? formatCurrency(staffAnalytics.data.totalPotentialPayout) : '—'}
                hint="Active & resolved est."
                icon={<CheckCircle2 className="h-5 w-5" aria-hidden="true" />}
                tone="emerald"
              />
            </>
          ) : isInvestigator ? (
            <>
              <StatCard
                label="Escalated cases"
                value={stats.data.totalClaims}
                hint="Investigation required"
                icon={<AlertCircle className="h-5 w-5" aria-hidden="true" />}
                tone="purple"
              />
              <StatCard
                label="Assigned to me"
                value={stats.data.assignedToMe}
                icon={<UserCheck className="h-5 w-5" aria-hidden="true" />}
                tone="blue"
              />
              <StatCard
                label="Active investigations"
                value={stats.data.actionRequiredClaims}
                icon={<ClipboardList className="h-5 w-5" aria-hidden="true" />}
                tone="amber"
              />
              <StatCard
                label="Resolved claims"
                value={stats.data.resolvedClaims}
                icon={<CheckCircle2 className="h-5 w-5" aria-hidden="true" />}
                tone="emerald"
              />
            </>
          ) : (
            <>
              <StatCard
                label="Total claims"
                value={stats.data.totalClaims}
                icon={<ClipboardList className="h-5 w-5" aria-hidden="true" />}
                tone="blue"
              />
              <StatCard
                label="Unassigned claims"
                value={stats.data.unassignedClaims}
                icon={<AlertCircle className="h-5 w-5" aria-hidden="true" />}
                tone="amber"
              />
              <StatCard
                label="Potential payout"
                value={staffAnalytics.data ? formatCurrency(staffAnalytics.data.totalPotentialPayout) : '—'}
                icon={<UserCheck className="h-5 w-5" aria-hidden="true" />}
                tone="purple"
              />
              <StatCard
                label="Active policies"
                value={stats.data.activePolicies}
                icon={<Shield className="h-5 w-5" aria-hidden="true" />}
                tone="emerald"
              />
            </>
          )}
        </div>
      ) : null}

      {isStaff && staffAnalytics.data ? (
        <div className="grid gap-6 lg:grid-cols-2">
          <StatusDistributionChart data={staffAnalytics.data.statusDistribution} />
          <FraudRiskDonutChart data={staffAnalytics.data.fraudRiskDistribution} />
        </div>
      ) : null}

      {isCustomer && customerAnalytics.data && customerAnalytics.data.totalClaims > 0 ? (
        <div className="grid gap-6 lg:grid-cols-2">
          <StatusDistributionChart data={customerAnalytics.data.statusDistribution} />
          <PolicyTypeChart data={customerAnalytics.data.policyTypeDistribution} />
        </div>
      ) : null}

      <Card>
        <CardHeader className="flex-row items-center justify-between gap-3">
          <div>
            <CardTitle className="text-lg">
              {isCustomer ? 'Recent claims' : isOfficer ? 'My assigned claims' : isInvestigator ? 'Recent cases' : 'Recent claims'}
            </CardTitle>
            <CardDescription>Click a claim number to open its full review workspace.</CardDescription>
          </div>
          <Link to="/app/claims" className="text-sm font-medium text-blue-700 hover:underline">
            View all →
          </Link>
        </CardHeader>
        <CardContent className="px-0 pb-0 pt-4">
          {recentClaims.isLoading ? (
            <div className="mx-6 mb-6 h-32 animate-pulse rounded-lg bg-slate-100" />
          ) : recentClaims.isError ? (
            <div className="px-6 pb-6">
              <Alert>Recent claims could not be loaded.</Alert>
            </div>
          ) : recentClaims.data && recentClaims.data.content.length > 0 ? (
            <ClaimTable
              claims={recentClaims.data.content}
              showCustomer={!isCustomer}
              showAssignee={!isCustomer && !isOfficer}
            />
          ) : (
            <div className="px-6 pb-6">
              <EmptyState
                title={isOfficer ? 'No claims assigned yet' : 'No claims yet'}
                description={
                  isOfficer
                    ? 'Open the Claims Queue to assign unassigned claims to yourself.'
                    : 'Claims will appear here once submitted.'
                }
              />
            </div>
          )}
        </CardContent>
      </Card>

      {isCustomer ? (
        <Card>
          <CardHeader className="flex-row items-center justify-between gap-3">
            <div>
              <CardTitle className="text-lg">Your policies</CardTitle>
              <CardDescription>Active and past insurance coverage on your account.</CardDescription>
            </div>
            <Link to="/app/policies" className="text-sm font-medium text-blue-700 hover:underline">
              View all →
            </Link>
          </CardHeader>
          <CardContent>
            {myPolicies.isLoading ? (
              <div className="h-24 animate-pulse rounded-lg bg-slate-100" />
            ) : myPolicies.data && myPolicies.data.content.length > 0 ? (
              <div className="grid gap-3 sm:grid-cols-2">
                {myPolicies.data.content.map((policy) => (
                  <Link
                    key={policy.id}
                    to={`/app/policies/${policy.id}`}
                    className="flex items-start justify-between gap-3 rounded-lg border border-slate-200 p-4 transition-colors hover:border-blue-300 hover:bg-blue-50/30"
                  >
                    <div className="space-y-1">
                      <p className="font-medium text-slate-900">{policy.planName}</p>
                      <p className="text-xs text-slate-500">{policy.policyNumber}</p>
                      <div className="flex items-center gap-2 pt-1">
                        <PolicyTypeBadge type={policy.policyType} />
                        <span className="text-xs text-slate-600">{formatCurrency(policy.coverageAmount)} coverage</span>
                      </div>
                    </div>
                    <PolicyStatusBadge status={policy.status} />
                  </Link>
                ))}
              </div>
            ) : (
              <p className="text-sm text-slate-500">No policies have been issued to your account yet.</p>
            )}
          </CardContent>
        </Card>
      ) : null}
    </div>
  )
}
