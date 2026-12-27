import { Link } from 'react-router-dom'
import { ClaimStatusBadge, PolicyTypeBadge } from '@/components/common/StatusBadge'
import type { ClaimSummary } from '@/types/claim'
import { formatCurrency, formatDate } from '@/utils/format'

export function ClaimTable({
  claims,
  showCustomer = false,
  showAssignee = false,
}: {
  claims: ClaimSummary[]
  showCustomer?: boolean
  showAssignee?: boolean
}) {
  return (
    <div className="overflow-x-auto">
      <table className="min-w-full text-left text-sm">
        <thead className="bg-slate-50 text-xs uppercase tracking-wide text-slate-500">
          <tr>
            <th className="px-4 py-3 font-medium">Claim</th>
            <th className="px-4 py-3 font-medium">Policy</th>
            {showCustomer ? <th className="px-4 py-3 font-medium">Customer</th> : null}
            <th className="px-4 py-3 font-medium">Status</th>
            <th className="px-4 py-3 font-medium">Amount</th>
            <th className="px-4 py-3 font-medium">Incident date</th>
            {showAssignee ? <th className="px-4 py-3 font-medium">Officer</th> : null}
          </tr>
        </thead>
        <tbody>
          {claims.map((claim) => (
            <tr key={claim.id} className="border-t border-slate-100 hover:bg-slate-50/70">
              <td className="px-4 py-3">
                <Link
                  to={`/app/claims/${claim.id}`}
                  className="font-medium text-blue-700 hover:text-blue-900 hover:underline"
                >
                  {claim.claimNumber}
                </Link>
                <p className="max-w-xs truncate text-xs text-slate-600">{claim.title}</p>
              </td>
              <td className="px-4 py-3">
                <div className="flex flex-col items-start gap-1">
                  <PolicyTypeBadge type={claim.policyType} />
                  <span className="text-xs text-slate-500">{claim.policyNumber}</span>
                </div>
              </td>
              {showCustomer ? (
                <td className="px-4 py-3 text-slate-700">
                  {claim.customer.firstName} {claim.customer.lastName}
                </td>
              ) : null}
              <td className="px-4 py-3">
                <ClaimStatusBadge status={claim.status} />
              </td>
              <td className="px-4 py-3 font-medium text-slate-900">
                {formatCurrency(claim.claimedAmount)}
              </td>
              <td className="px-4 py-3 text-slate-600 whitespace-nowrap">
                {formatDate(claim.incidentDate)}
              </td>
              {showAssignee ? (
                <td className="px-4 py-3 text-slate-600 whitespace-nowrap">
                  {claim.assignedOfficer
                    ? `${claim.assignedOfficer.firstName} ${claim.assignedOfficer.lastName}`
                    : <span className="text-slate-400">Unassigned</span>}
                </td>
              ) : null}
            </tr>
          ))}
        </tbody>
      </table>
    </div>
  )
}
