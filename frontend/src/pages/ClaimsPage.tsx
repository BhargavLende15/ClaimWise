import { useQuery } from '@tanstack/react-query'
import { FilePlus2, Search } from 'lucide-react'
import { useState } from 'react'
import { Link } from 'react-router-dom'
import { fetchClaims } from '@/api/claims'
import { ClaimTable } from '@/components/claims/ClaimTable'
import { Alert } from '@/components/common/Alert'
import { EmptyState } from '@/components/common/EmptyState'
import { Pagination } from '@/components/common/Pagination'
import { Button } from '@/components/ui/button'
import { Input } from '@/components/ui/input'
import { Select } from '@/components/ui/select'
import { useAuth } from '@/features/auth/AuthProvider'
import { cn } from '@/lib/utils'
import type { ClaimStatus } from '@/types/claim'
import type { PolicyType } from '@/types/policy'
import { ALL_CLAIM_STATUSES, ALL_POLICY_TYPES, claimStatusLabel, policyTypeLabel } from '@/utils/format'

export function ClaimsPage() {
  const { user } = useAuth()
  const isCustomer = user?.role === 'CUSTOMER'
  const isOfficer = user?.role === 'CLAIM_OFFICER'
  const isInvestigator = user?.role === 'INVESTIGATOR'
  const isAdmin = user?.role === 'ADMIN'

  const [scope, setScope] = useState<'all' | 'assigned' | 'unassigned'>('all')
  const [status, setStatus] = useState<ClaimStatus | ''>('')
  const [policyType, setPolicyType] = useState<PolicyType | ''>('')
  const [searchInput, setSearchInput] = useState('')
  const [search, setSearch] = useState('')
  const [page, setPage] = useState(0)

  const claims = useQuery({
    queryKey: ['claims', { scope, status, policyType, search, page }],
    queryFn: () => fetchClaims({ scope, status, policyType, search, page, size: 10 }),
  })

  const heading = isCustomer
    ? 'My Claims'
    : isOfficer
      ? 'Claims Queue'
      : isInvestigator
        ? 'Investigation Cases'
        : 'All Claims'

  const subheading = isCustomer
    ? 'Track drafts, submitted claims, and status updates from review through settlement.'
    : isOfficer
      ? 'Filter, assign, and progress claims through the review lifecycle.'
      : isInvestigator
        ? 'Claims assigned to you or flagged as requiring investigation.'
        : 'Platform-wide view of all insurance claims.'

  const tabs: Array<{ id: 'all' | 'assigned' | 'unassigned'; label: string }> = isOfficer
    ? [
        { id: 'all', label: 'All submitted' },
        { id: 'assigned', label: 'Assigned to me' },
        { id: 'unassigned', label: 'Unassigned' },
      ]
    : isAdmin
      ? [
          { id: 'all', label: 'All claims' },
          { id: 'unassigned', label: 'Unassigned' },
        ]
      : []

  const statusOptions = isCustomer || isAdmin
    ? ALL_CLAIM_STATUSES
    : ALL_CLAIM_STATUSES.filter((s) => s !== 'DRAFT')

  return (
    <div className="mx-auto flex max-w-6xl flex-col gap-6">
      <div className="flex flex-wrap items-start justify-between gap-4">
        <div>
          <h1 className="text-2xl font-semibold text-slate-900">{heading}</h1>
          <p className="mt-1 text-sm text-slate-600">{subheading}</p>
        </div>
        {isCustomer ? (
          <Button asChild>
            <Link to="/app/claims/new">
              <FilePlus2 className="h-4 w-4" aria-hidden="true" />
              Submit claim
            </Link>
          </Button>
        ) : null}
      </div>

      {tabs.length > 0 ? (
        <div className="flex flex-wrap gap-2 border-b border-slate-200">
          {tabs.map((tab) => (
            <button
              key={tab.id}
              type="button"
              onClick={() => {
                setScope(tab.id)
                setPage(0)
              }}
              className={cn(
                '-mb-px border-b-2 px-4 py-2 text-sm font-medium transition-colors',
                scope === tab.id
                  ? 'border-blue-700 text-blue-700'
                  : 'border-transparent text-slate-600 hover:text-slate-900',
              )}
            >
              {tab.label}
            </button>
          ))}
        </div>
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
              aria-label="Search claims"
              placeholder="Search claim #, title, or policy #..."
              className="pl-9"
              value={searchInput}
              onChange={(e) => setSearchInput(e.target.value)}
            />
          </div>
          <Button type="submit" variant="outline">
            Search
          </Button>
        </form>
        <div className="w-48">
          <Select
            aria-label="Filter by status"
            value={status}
            onChange={(e) => {
              setPage(0)
              setStatus(e.target.value as ClaimStatus | '')
            }}
          >
            <option value="">All statuses</option>
            {statusOptions.map((s) => (
              <option key={s} value={s}>
                {claimStatusLabel(s)}
              </option>
            ))}
          </Select>
        </div>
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
      </div>

      {claims.isLoading ? <div className="h-64 animate-pulse rounded-xl bg-white" /> : null}

      {claims.isError ? (
        <div className="space-y-3">
          <Alert>Claims could not be loaded.</Alert>
          <Button variant="outline" onClick={() => void claims.refetch()}>
            Try again
          </Button>
        </div>
      ) : null}

      {claims.data ? (
        claims.data.content.length === 0 ? (
          <EmptyState
            title="No claims match your view"
            description={
              isCustomer
                ? 'Submit a new claim against one of your policies to get started.'
                : 'Try adjusting your filters or switching queue tabs.'
            }
            action={
              isCustomer ? (
                <Button asChild>
                  <Link to="/app/claims/new">Submit claim</Link>
                </Button>
              ) : undefined
            }
          />
        ) : (
          <div className="overflow-hidden rounded-xl border border-slate-200 bg-white">
            <ClaimTable
              claims={claims.data.content}
              showCustomer={!isCustomer}
              showAssignee={!isCustomer}
            />
            <Pagination
              page={claims.data.page}
              totalPages={claims.data.totalPages}
              totalElements={claims.data.totalElements}
              label="claims"
              onPageChange={setPage}
            />
          </div>
        )
      ) : null}
    </div>
  )
}
