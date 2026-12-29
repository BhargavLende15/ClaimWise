import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { CheckCircle2, HelpCircle, ShieldAlert, Wallet, XCircle } from 'lucide-react'
import { useEffect, useState } from 'react'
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
import { claimStatusLabel } from '@/utils/format'

type DialogAction = 'request-info' | 'escalate' | 'approve' | 'reject' | 'settle' | null

function statusGuidance(status: ClaimDetail['status']): string {
  switch (status) {
    case 'DRAFT':
      return 'This claim is still a draft. Approval and settlement controls activate once submitted and moved to Under Review.'
    case 'SUBMITTED':
      return 'Move the claim through Document Processing → Under Review using "Update status" before requesting info, escalating, approving, or rejecting.'
    case 'DOCUMENT_PROCESSING':
      return 'Move the claim to Under Review using "Update status" before requesting info, escalating, approving, or rejecting.'
    case 'ADDITIONAL_INFORMATION_REQUIRED':
      return 'Waiting for policyholder response, or move the claim back to Under Review using "Update status" to record a decision.'
    case 'UNDER_REVIEW':
      return 'Ready for decision. Approve or reject the claim below. Mark settled becomes available once the claim is approved.'
    case 'INVESTIGATION_REQUIRED':
      return 'Investigation is active. You can record a decision here or wait for the investigator to return findings to Under Review.'
    case 'APPROVED':
      return 'Claim approved. Click "Mark settled" to record payout completion and close the claim.'
    case 'REJECTED':
    case 'SETTLED':
      return `This claim is in a terminal state (${claimStatusLabel(status)}). No further decisions are permitted.`
  }
}

export function ApprovalWorkspaceBar({ claim }: { claim: ClaimDetail }) {
  const queryClient = useQueryClient()
  const [activeDialog, setActiveDialog] = useState<DialogAction>(null)
  const [reason, setReason] = useState('')
  const [approvedAmount, setApprovedAmount] = useState(String(claim.claimedAmount))
  const [investigatorId, setInvestigatorId] = useState(claim.assignedInvestigator?.id ?? '')
  const [feedback, setFeedback] = useState<{ tone: 'success' | 'error'; message: string } | null>(null)

  useEffect(() => {
    setActiveDialog(null)
  }, [claim.status])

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
      setFeedback({ tone: 'success', message: `Decision recorded. Claim is now ${claimStatusLabel(updated.status)}.` })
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

  const requiresReason = activeDialog !== null && activeDialog !== 'settle'

  return (
    <Card className="border-slate-300 bg-white">
      <CardHeader className="pb-3">
        <CardTitle className="text-base">Human approval & decision controls</CardTitle>
        <CardDescription>
          {statusGuidance(claim.status)}
        </CardDescription>
      </CardHeader>
      <CardContent className="space-y-4">
        {feedback ? <Alert tone={feedback.tone}>{feedback.message}</Alert> : null}

        <div className="flex flex-wrap gap-2.5">
          <Button
            variant="outline"
            disabled={!canRequestInfo}
            title={canRequestInfo ? undefined : 'Available when claim is Under Review'}
            onClick={() => {
              setActiveDialog('request-info')
              setReason('')
              setFeedback(null)
            }}
          >
            <HelpCircle className="h-4 w-4 text-orange-600" aria-hidden="true" />
            Request info
          </Button>
          <Button
            variant="outline"
            disabled={!canEscalate}
            title={canEscalate ? undefined : 'Available when claim is Under Review'}
            onClick={() => {
              setActiveDialog('escalate')
              setReason('')
              setFeedback(null)
            }}
          >
            <ShieldAlert className="h-4 w-4 text-purple-600" aria-hidden="true" />
            Escalate investigation
          </Button>
          <Button
            className="bg-emerald-700 hover:bg-emerald-800"
            disabled={!canApprove}
            title={canApprove ? undefined : 'Available when claim is Under Review or Investigation Required'}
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
          <Button
            className="bg-red-700 hover:bg-red-800"
            disabled={!canReject}
            title={canReject ? undefined : 'Available when claim is Under Review or Investigation Required'}
            onClick={() => {
              setActiveDialog('reject')
              setReason('')
              setFeedback(null)
            }}
          >
            <XCircle className="h-4 w-4" aria-hidden="true" />
            Reject claim
          </Button>
          <Button
            className="bg-teal-700 hover:bg-teal-800"
            disabled={!canSettle}
            title={canSettle ? undefined : 'Available once claim is Approved'}
            onClick={() => {
              setActiveDialog('settle')
              setReason('')
              setFeedback(null)
            }}
          >
            <Wallet className="h-4 w-4" aria-hidden="true" />
            Mark settled
          </Button>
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
