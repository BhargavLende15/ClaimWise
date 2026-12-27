import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { CheckCircle2, HelpCircle, ShieldAlert, Wallet, XCircle } from 'lucide-react'
import { useState } from 'react'
import { readApiError } from '@/api/errors'
import { fetchInvestigators } from '@/api/staff'
import {
  approveClaim,
  escalateClaimInvestigation,
  rejectClaim,
  requestClaimInfo,
  settleClaim,
} from '@/api/workflow'
import { Alert } from '@/components/common/Alert'
import { Button } from '@/components/ui/button'
import { Card, CardContent, CardDescription, CardHeader, CardTitle } from '@/components/ui/card'
import { Input } from '@/components/ui/input'
import { Label } from '@/components/ui/label'
import { Select } from '@/components/ui/select'
import { Textarea } from '@/components/ui/textarea'
import type { ClaimDetail } from '@/types/claim'

type DialogAction = 'request-info' | 'escalate' | 'approve' | 'reject' | 'settle' | null

export function ApprovalWorkspaceBar({ claim }: { claim: ClaimDetail }) {
  const queryClient = useQueryClient()
  const [activeDialog, setActiveDialog] = useState<DialogAction>(null)
  const [reason, setReason] = useState('')
  const [approvedAmount, setApprovedAmount] = useState(String(claim.claimedAmount))
  const [investigatorId, setInvestigatorId] = useState(claim.assignedInvestigator?.id ?? '')
  const [feedback, setFeedback] = useState<{ tone: 'success' | 'error'; message: string } | null>(null)

  const investigators = useQuery({
    queryKey: ['staff', 'investigators'],
    queryFn: fetchInvestigators,
    enabled: activeDialog === 'escalate',
  })

  function invalidateAll() {
    void queryClient.invalidateQueries({ queryKey: ['claim', claim.id] })
    void queryClient.invalidateQueries({ queryKey: ['claim-history', claim.id] })
    void queryClient.invalidateQueries({ queryKey: ['claim-audit', claim.id] })
    void queryClient.invalidateQueries({ queryKey: ['claims'] })
    void queryClient.invalidateQueries({ queryKey: ['claim-stats'] })
    void queryClient.invalidateQueries({ queryKey: ['notifications'] })
    void queryClient.invalidateQueries({ queryKey: ['notifications-unread-count'] })
    void queryClient.invalidateQueries({ queryKey: ['staff-workload'] })
  }

  const mutation = useMutation({
    mutationFn: async () => {
      switch (activeDialog) {
        case 'request-info':
          return requestClaimInfo(claim.id, reason)
        case 'escalate':
          return escalateClaimInvestigation(claim.id, reason, investigatorId || undefined)
        case 'approve':
          return approveClaim(claim.id, reason, approvedAmount ? Number(approvedAmount) : undefined)
        case 'reject':
          return rejectClaim(claim.id, reason)
        case 'settle':
          return settleClaim(claim.id, reason)
        default:
          throw new Error('No action selected')
      }
    },
    onSuccess: (updated) => {
      setFeedback({ tone: 'success', message: `Decision recorded. Claim is now ${updated.status}.` })
      setActiveDialog(null)
      setReason('')
      invalidateAll()
    },
    onError: (err) => setFeedback({ tone: 'error', message: readApiError(err).message }),
  })

  const canRequestInfo = claim.allowedNextStatuses.includes('ADDITIONAL_INFORMATION_REQUIRED')
  const canEscalate = claim.allowedNextStatuses.includes('INVESTIGATION_REQUIRED')
  const canApprove = claim.allowedNextStatuses.includes('APPROVED')
  const canReject = claim.allowedNextStatuses.includes('REJECTED')
  const canSettle = claim.allowedNextStatuses.includes('SETTLED')

  if (!canRequestInfo && !canEscalate && !canApprove && !canReject && !canSettle) {
    return null
  }

  const requiresReason = activeDialog !== null && activeDialog !== 'settle'

  return (
    <Card className="border-slate-300 bg-white">
      <CardHeader className="pb-3">
        <CardTitle className="text-base">Human approval & decision controls</CardTitle>
        <CardDescription>
          Every decision records an immutable audit event with your account and reason, and notifies the policyholder.
        </CardDescription>
      </CardHeader>
      <CardContent className="space-y-4">
        {feedback ? <Alert tone={feedback.tone}>{feedback.message}</Alert> : null}

        <div className="flex flex-wrap gap-2.5">
          {canRequestInfo ? (
            <Button
              variant="outline"
              onClick={() => {
                setActiveDialog('request-info')
                setReason('')
                setFeedback(null)
              }}
            >
              <HelpCircle className="h-4 w-4 text-orange-600" aria-hidden="true" />
              Request info
            </Button>
          ) : null}
          {canEscalate ? (
            <Button
              variant="outline"
              onClick={() => {
                setActiveDialog('escalate')
                setReason('')
                setFeedback(null)
              }}
            >
              <ShieldAlert className="h-4 w-4 text-purple-600" aria-hidden="true" />
              Escalate investigation
            </Button>
          ) : null}
          {canApprove ? (
            <Button
              className="bg-emerald-700 hover:bg-emerald-800"
              onClick={() => {
                setActiveDialog('approve')
                setReason('')
                setApprovedAmount(String(claim.claimedAmount))
                setFeedback(null)
              }}
            >
              <CheckCircle2 className="h-4 w-4" aria-hidden="true" />
              Approve claim
            </Button>
          ) : null}
          {canReject ? (
            <Button
              className="bg-red-700 hover:bg-red-800"
              onClick={() => {
                setActiveDialog('reject')
                setReason('')
                setFeedback(null)
              }}
            >
              <XCircle className="h-4 w-4" aria-hidden="true" />
              Reject claim
            </Button>
          ) : null}
          {canSettle ? (
            <Button
              className="bg-teal-700 hover:bg-teal-800"
              onClick={() => {
                setActiveDialog('settle')
                setReason('')
                setFeedback(null)
              }}
            >
              <Wallet className="h-4 w-4" aria-hidden="true" />
              Mark settled
            </Button>
          ) : null}
        </div>

        {activeDialog ? (
          <div className="space-y-3 rounded-lg border border-slate-200 bg-slate-50 p-4">
            <p className="text-sm font-semibold text-slate-900">
              {activeDialog === 'request-info' && 'Request additional information'}
              {activeDialog === 'escalate' && 'Escalate claim to investigation'}
              {activeDialog === 'approve' && 'Approve claim'}
              {activeDialog === 'reject' && 'Reject claim'}
              {activeDialog === 'settle' && 'Confirm claim settlement'}
            </p>

            {activeDialog === 'approve' ? (
              <div className="max-w-xs space-y-1">
                <Label htmlFor="approved-amount">Approved payout amount (USD, optional)</Label>
                <Input
                  id="approved-amount"
                  type="number"
                  step="0.01"
                  min="0"
                  value={approvedAmount}
                  onChange={(e) => setApprovedAmount(e.target.value)}
                />
              </div>
            ) : null}

            {activeDialog === 'escalate' ? (
              <div className="max-w-sm space-y-1">
                <Label htmlFor="escalate-investigator">Assign investigator (optional)</Label>
                <Select
                  id="escalate-investigator"
                  value={investigatorId}
                  onChange={(e) => setInvestigatorId(e.target.value)}
                >
                  <option value="">Assign later</option>
                  {investigators.data?.map((inv) => (
                    <option key={inv.id} value={inv.id}>
                      {inv.firstName} {inv.lastName}
                    </option>
                  ))}
                </Select>
              </div>
            ) : null}

            <div className="space-y-1">
              <Label htmlFor="decision-reason">
                {requiresReason ? 'Decision remarks (mandatory) *' : 'Settlement note (optional)'}
              </Label>
              <Textarea
                id="decision-reason"
                rows={3}
                value={reason}
                placeholder={
                  activeDialog === 'request-info'
                    ? 'Specify the exact documents or details required from the policyholder...'
                    : activeDialog === 'approve'
                      ? 'Summarize the verified evidence supporting approval...'
                      : activeDialog === 'reject'
                        ? 'Provide the policy basis and clear reason for rejection...'
                        : 'Add remarks for the immutable audit trail...'
                }
                onChange={(e) => setReason(e.target.value)}
              />
            </div>

            <div className="flex flex-wrap gap-2">
              <Button
                disabled={mutation.isPending || (requiresReason && !reason.trim())}
                onClick={() => mutation.mutate()}
              >
                {mutation.isPending ? 'Recording...' : 'Confirm decision'}
              </Button>
              <Button variant="outline" disabled={mutation.isPending} onClick={() => setActiveDialog(null)}>
                Cancel
              </Button>
            </div>
          </div>
        ) : null}
      </CardContent>
    </Card>
  )
}
