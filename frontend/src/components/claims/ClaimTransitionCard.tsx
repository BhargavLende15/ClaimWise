import { useEffect, useState } from 'react'
import { useMutation, useQueryClient } from '@tanstack/react-query'
import { transitionClaimStatus } from '@/api/claims'
import { readApiError } from '@/api/errors'
import { Alert } from '@/components/common/Alert'
import { Button } from '@/components/ui/button'
import { Card, CardContent, CardHeader, CardTitle } from '@/components/ui/card'
import { Label } from '@/components/ui/label'
import { Select } from '@/components/ui/select'
import { Textarea } from '@/components/ui/textarea'
import type { ClaimDetail, ClaimStatus } from '@/types/claim'
import { claimStatusLabel } from '@/utils/format'

const NOTE_REQUIRED: ClaimStatus[] = [
  'ADDITIONAL_INFORMATION_REQUIRED',
  'INVESTIGATION_REQUIRED',
  'APPROVED',
  'REJECTED',
]

export function ClaimTransitionCard({ claim }: { claim: ClaimDetail }) {
  const queryClient = useQueryClient()
  const [targetStatus, setTargetStatus] = useState<ClaimStatus | ''>(claim.allowedNextStatuses[0] ?? '')
  const [note, setNote] = useState('')
  const [feedback, setFeedback] = useState<{ tone: 'success' | 'error'; message: string } | null>(null)

  useEffect(() => {
    setTargetStatus(claim.allowedNextStatuses[0] ?? '')
  }, [claim.allowedNextStatuses])

  const mutation = useMutation({
    mutationFn: () => transitionClaimStatus(claim.id, targetStatus as ClaimStatus, note),
    onSuccess: (updated) => {
      setNote('')
      setFeedback({ tone: 'success', message: `Claim moved to ${claimStatusLabel(updated.status)}.` })
      void queryClient.invalidateQueries({ queryKey: ['claim', claim.id] })
      void queryClient.invalidateQueries({ queryKey: ['claim-history', claim.id] })
      void queryClient.invalidateQueries({ queryKey: ['claims'] })
      void queryClient.invalidateQueries({ queryKey: ['claim-stats'] })
    },
    onError: (err) => setFeedback({ tone: 'error', message: readApiError(err).message }),
  })

  if (claim.allowedNextStatuses.length === 0) {
    return (
      <Card>
        <CardHeader>
          <CardTitle className="text-base">Lifecycle status</CardTitle>
        </CardHeader>
        <CardContent>
          <p className="text-sm text-slate-600">
            This claim is in a terminal state ({claimStatusLabel(claim.status)}) and no further transitions are permitted.
          </p>
        </CardContent>
      </Card>
    )
  }

  const requiresNote = targetStatus !== '' && NOTE_REQUIRED.includes(targetStatus)

  return (
    <Card>
      <CardHeader>
        <CardTitle className="text-base">Update status</CardTitle>
      </CardHeader>
      <CardContent className="space-y-4">
        {feedback ? <Alert tone={feedback.tone}>{feedback.message}</Alert> : null}
        <div className="space-y-2">
          <Label htmlFor="next-status">Next valid status</Label>
          <Select
            id="next-status"
            value={targetStatus}
            disabled={mutation.isPending}
            onChange={(e) => setTargetStatus(e.target.value as ClaimStatus)}
          >
            {claim.allowedNextStatuses.map((status) => (
              <option key={status} value={status}>
                {claimStatusLabel(status)}
              </option>
            ))}
          </Select>
        </div>
        <div className="space-y-2">
          <Label htmlFor="transition-note">
            Remarks {requiresNote ? <span className="text-red-600">*</span> : <span className="text-slate-400">(optional)</span>}
          </Label>
          <Textarea
            id="transition-note"
            rows={3}
            value={note}
            placeholder={requiresNote ? 'Provide the reason for this decision or request...' : 'Add context for the status timeline...'}
            disabled={mutation.isPending}
            onChange={(e) => setNote(e.target.value)}
          />
        </div>
        <Button
          className="w-full"
          disabled={!targetStatus || (requiresNote && !note.trim()) || mutation.isPending}
          onClick={() => mutation.mutate()}
        >
          {mutation.isPending ? 'Updating...' : 'Apply transition'}
        </Button>
      </CardContent>
    </Card>
  )
}
