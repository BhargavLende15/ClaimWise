import { useState } from 'react'
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { assignClaimInvestigator, assignClaimOfficer } from '@/api/claims'
import { readApiError } from '@/api/errors'
import { fetchInvestigators, fetchOfficers } from '@/api/staff'
import { Alert } from '@/components/common/Alert'
import { Button } from '@/components/ui/button'
import { Card, CardContent, CardHeader, CardTitle } from '@/components/ui/card'
import { Label } from '@/components/ui/label'
import { Select } from '@/components/ui/select'
import type { ClaimDetail } from '@/types/claim'

export function ClaimAssignmentCard({
  claim,
  currentUserId,
  currentUserRole,
}: {
  claim: ClaimDetail
  currentUserId: string
  currentUserRole: string
}) {
  const queryClient = useQueryClient()
  const [officerId, setOfficerId] = useState(claim.assignedOfficer?.id ?? '')
  const [investigatorId, setInvestigatorId] = useState(claim.assignedInvestigator?.id ?? '')
  const [feedback, setFeedback] = useState<{ tone: 'success' | 'error'; message: string } | null>(null)

  const officers = useQuery({
    queryKey: ['staff', 'officers'],
    queryFn: fetchOfficers,
  })
  const investigators = useQuery({
    queryKey: ['staff', 'investigators'],
    queryFn: fetchInvestigators,
  })

  const assignOfficerMutation = useMutation({
    mutationFn: (targetId: string) => assignClaimOfficer(claim.id, targetId),
    onSuccess: (updated) => {
      setOfficerId(updated.assignedOfficer?.id ?? '')
      setFeedback({ tone: 'success', message: 'Claim officer updated.' })
      void queryClient.invalidateQueries({ queryKey: ['claim', claim.id] })
      void queryClient.invalidateQueries({ queryKey: ['claim-history', claim.id] })
      void queryClient.invalidateQueries({ queryKey: ['claims'] })
    },
    onError: (err) => setFeedback({ tone: 'error', message: readApiError(err).message }),
  })

  const assignInvestigatorMutation = useMutation({
    mutationFn: (targetId: string) => assignClaimInvestigator(claim.id, targetId),
    onSuccess: (updated) => {
      setInvestigatorId(updated.assignedInvestigator?.id ?? '')
      setFeedback({ tone: 'success', message: 'Investigator updated.' })
      void queryClient.invalidateQueries({ queryKey: ['claim', claim.id] })
      void queryClient.invalidateQueries({ queryKey: ['claim-history', claim.id] })
      void queryClient.invalidateQueries({ queryKey: ['claims'] })
    },
    onError: (err) => setFeedback({ tone: 'error', message: readApiError(err).message }),
  })

  const disabledDraft = claim.status === 'DRAFT'

  return (
    <Card>
      <CardHeader>
        <CardTitle className="text-base">Assignment</CardTitle>
      </CardHeader>
      <CardContent className="space-y-4">
        {feedback ? <Alert tone={feedback.tone}>{feedback.message}</Alert> : null}
        {disabledDraft ? (
          <p className="text-xs text-slate-500">Draft claims cannot be assigned until submitted by the customer.</p>
        ) : null}

        <div className="space-y-2">
          <Label htmlFor="assign-officer">Claim officer</Label>
          <Select
            id="assign-officer"
            value={officerId}
            disabled={disabledDraft || officers.isLoading || assignOfficerMutation.isPending}
            onChange={(e) => setOfficerId(e.target.value)}
          >
            <option value="">Unassigned</option>
            {officers.data?.map((user) => (
              <option key={user.id} value={user.id}>
                {user.firstName} {user.lastName}
              </option>
            ))}
          </Select>
          <div className="flex flex-wrap gap-2">
            <Button
              size="sm"
              variant="outline"
              disabled={!officerId || disabledDraft || assignOfficerMutation.isPending}
              onClick={() => assignOfficerMutation.mutate(officerId)}
            >
              Save officer
            </Button>
            {currentUserRole === 'CLAIM_OFFICER' && claim.assignedOfficer?.id !== currentUserId ? (
              <Button
                size="sm"
                disabled={disabledDraft || assignOfficerMutation.isPending}
                onClick={() => assignOfficerMutation.mutate(currentUserId)}
              >
                Assign to me
              </Button>
            ) : null}
          </div>
        </div>

        <div className="space-y-2 border-t border-slate-100 pt-4">
          <Label htmlFor="assign-investigator">Investigator</Label>
          <Select
            id="assign-investigator"
            value={investigatorId}
            disabled={disabledDraft || investigators.isLoading || assignInvestigatorMutation.isPending}
            onChange={(e) => setInvestigatorId(e.target.value)}
          >
            <option value="">Unassigned</option>
            {investigators.data?.map((user) => (
              <option key={user.id} value={user.id}>
                {user.firstName} {user.lastName}
              </option>
            ))}
          </Select>
          <Button
            size="sm"
            variant="outline"
            disabled={!investigatorId || disabledDraft || assignInvestigatorMutation.isPending}
            onClick={() => assignInvestigatorMutation.mutate(investigatorId)}
          >
            Save investigator
          </Button>
        </div>
      </CardContent>
    </Card>
  )
}
