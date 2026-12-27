import {
  Area,
  AreaChart,
  Bar,
  BarChart,
  CartesianGrid,
  Cell,
  Legend,
  Pie,
  PieChart,
  ResponsiveContainer,
  Tooltip,
  XAxis,
  YAxis,
} from 'recharts'
import { Card, CardContent, CardDescription, CardHeader, CardTitle } from '@/components/ui/card'
import type { MonthlyTrend, PolicyTypeMetric, RiskCount, StatusCount, WorkloadMetric } from '@/types/analytics'
import { claimStatusLabel, formatCurrency, policyTypeLabel } from '@/utils/format'

const STATUS_COLORS: Record<string, string> = {
  DRAFT: '#94a3b8',
  SUBMITTED: '#3b82f6',
  DOCUMENT_PROCESSING: '#6366f1',
  UNDER_REVIEW: '#f59e0b',
  ADDITIONAL_INFORMATION_REQUIRED: '#f97316',
  INVESTIGATION_REQUIRED: '#a855f7',
  APPROVED: '#10b981',
  REJECTED: '#ef4444',
  SETTLED: '#14b8a6',
}

const RISK_COLORS: Record<string, string> = {
  LOW: '#10b981',
  MEDIUM: '#f59e0b',
  HIGH: '#ef4444',
}

export function StatusDistributionChart({ data }: { data: StatusCount[] }) {
  const chartData = data.map((d) => ({
    name: claimStatusLabel(d.status),
    count: d.count,
    color: STATUS_COLORS[d.status] ?? '#1a3f6e',
  }))

  return (
    <Card>
      <CardHeader className="pb-2">
        <CardTitle className="text-base">Claims by status</CardTitle>
        <CardDescription>Live distribution across workflow stages</CardDescription>
      </CardHeader>
      <CardContent>
        {chartData.length === 0 ? (
          <EmptyChart />
        ) : (
          <div className="h-64 w-full">
            <ResponsiveContainer width="100%" height="100%">
              <BarChart data={chartData} margin={{ top: 8, right: 12, left: -12, bottom: 20 }}>
                <CartesianGrid strokeDasharray="3 3" stroke="#e2e8f0" />
                <XAxis dataKey="name" tick={{ fontSize: 11, fill: '#475569' }} angle={-18} textAnchor="end" interval={0} />
                <YAxis allowDecimals={false} tick={{ fontSize: 11, fill: '#475569' }} />
                <Tooltip formatter={(value) => [String(value), 'Claims']} />
                <Bar dataKey="count" radius={[4, 4, 0, 0]}>
                  {chartData.map((entry) => (
                    <Cell key={entry.name} fill={entry.color} />
                  ))}
                </Bar>
              </BarChart>
            </ResponsiveContainer>
          </div>
        )}
      </CardContent>
    </Card>
  )
}

export function MonthlyTrendsChart({ data }: { data: MonthlyTrend[] }) {
  return (
    <Card>
      <CardHeader className="pb-2">
        <CardTitle className="text-base">Monthly claim amount trend</CardTitle>
        <CardDescription>Total claimed value grouped by incident month</CardDescription>
      </CardHeader>
      <CardContent>
        {data.length === 0 ? (
          <EmptyChart />
        ) : (
          <div className="h-64 w-full">
            <ResponsiveContainer width="100%" height="100%">
              <AreaChart data={data} margin={{ top: 8, right: 16, left: 0, bottom: 8 }}>
                <defs>
                  <linearGradient id="claimAmountGrad" x1="0" y1="0" x2="0" y2="1">
                    <stop offset="5%" stopColor="#1a3f6e" stopOpacity={0.3} />
                    <stop offset="95%" stopColor="#1a3f6e" stopOpacity={0.02} />
                  </linearGradient>
                </defs>
                <CartesianGrid strokeDasharray="3 3" stroke="#e2e8f0" />
                <XAxis dataKey="month" tick={{ fontSize: 11, fill: '#475569' }} />
                <YAxis tick={{ fontSize: 11, fill: '#475569' }} tickFormatter={(v) => `$${v}`} />
                <Tooltip
                  formatter={(value, name) =>
                    name === 'claimedAmount' ? [formatCurrency(Number(value)), 'Claimed amount'] : [String(value), 'Claims']
                  }
                />
                <Area
                  type="monotone"
                  dataKey="claimedAmount"
                  stroke="#1a3f6e"
                  strokeWidth={2}
                  fill="url(#claimAmountGrad)"
                />
              </AreaChart>
            </ResponsiveContainer>
          </div>
        )}
      </CardContent>
    </Card>
  )
}

export function PolicyTypeChart({ data }: { data: PolicyTypeMetric[] }) {
  const chartData = data.map((d) => ({
    name: policyTypeLabel(d.policyType),
    claimedAmount: d.claimedAmount,
    count: d.count,
  }))

  return (
    <Card>
      <CardHeader className="pb-2">
        <CardTitle className="text-base">Exposure by policy type</CardTitle>
        <CardDescription>Total claimed value across insurance lines</CardDescription>
      </CardHeader>
      <CardContent>
        {chartData.length === 0 ? (
          <EmptyChart />
        ) : (
          <div className="h-64 w-full">
            <ResponsiveContainer width="100%" height="100%">
              <BarChart data={chartData} margin={{ top: 8, right: 16, left: 0, bottom: 8 }}>
                <CartesianGrid strokeDasharray="3 3" stroke="#e2e8f0" />
                <XAxis dataKey="name" tick={{ fontSize: 11, fill: '#475569' }} />
                <YAxis tick={{ fontSize: 11, fill: '#475569' }} tickFormatter={(v) => `$${v}`} />
                <Tooltip formatter={(value) => [formatCurrency(Number(value)), 'Claimed amount']} />
                <Bar dataKey="claimedAmount" fill="#2563eb" radius={[4, 4, 0, 0]} />
              </BarChart>
            </ResponsiveContainer>
          </div>
        )}
      </CardContent>
    </Card>
  )
}

export function FraudRiskDonutChart({ data }: { data: RiskCount[] }) {
  const total = data.reduce((sum, item) => sum + item.count, 0)
  const chartData = data.map((d) => ({
    name: d.riskLevel,
    value: d.count,
    color: RISK_COLORS[d.riskLevel] ?? '#64748b',
  }))

  return (
    <Card>
      <CardHeader className="pb-2">
        <CardTitle className="text-base">Fraud risk distribution</CardTitle>
        <CardDescription>Latest automated risk tier per assessed claim</CardDescription>
      </CardHeader>
      <CardContent>
        {total === 0 ? (
          <EmptyChart message="Run fraud assessments on claims to populate risk distribution." />
        ) : (
          <div className="h-64 w-full">
            <ResponsiveContainer width="100%" height="100%">
              <PieChart>
                <Pie
                  data={chartData}
                  dataKey="value"
                  nameKey="name"
                  innerRadius={52}
                  outerRadius={80}
                  paddingAngle={2}
                >
                  {chartData.map((entry) => (
                    <Cell key={entry.name} fill={entry.color} />
                  ))}
                </Pie>
                <Tooltip />
                <Legend />
              </PieChart>
            </ResponsiveContainer>
          </div>
        )}
      </CardContent>
    </Card>
  )
}

export function OfficerWorkloadChart({ data }: { data: WorkloadMetric[] }) {
  return (
    <Card>
      <CardHeader className="pb-2">
        <CardTitle className="text-base">Officer workload</CardTitle>
        <CardDescription>Active open claims vs total assigned</CardDescription>
      </CardHeader>
      <CardContent>
        {data.length === 0 ? (
          <EmptyChart />
        ) : (
          <div className="h-64 w-full">
            <ResponsiveContainer width="100%" height="100%">
              <BarChart data={data} margin={{ top: 8, right: 16, left: -12, bottom: 8 }}>
                <CartesianGrid strokeDasharray="3 3" stroke="#e2e8f0" />
                <XAxis dataKey="name" tick={{ fontSize: 11, fill: '#475569' }} />
                <YAxis allowDecimals={false} tick={{ fontSize: 11, fill: '#475569' }} />
                <Tooltip />
                <Legend />
                <Bar dataKey="activeCount" name="Open claims" fill="#1a3f6e" radius={[4, 4, 0, 0]} />
                <Bar dataKey="totalCount" name="Total assigned" fill="#93c5fd" radius={[4, 4, 0, 0]} />
              </BarChart>
            </ResponsiveContainer>
          </div>
        )}
      </CardContent>
    </Card>
  )
}

function EmptyChart({ message = 'No data available yet.' }: { message?: string }) {
  return (
    <div className="flex h-64 items-center justify-center rounded-lg border border-dashed border-slate-200 bg-slate-50 px-4 text-center text-xs text-slate-500">
      {message}
    </div>
  )
}
