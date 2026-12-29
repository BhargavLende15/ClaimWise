import { useMutation, useQueryClient } from '@tanstack/react-query'
import { ClipboardCheck } from 'lucide-react'
import { useState } from 'react'
import { readApiError } from '@/api/errors'
import { completeInvestigation, type InvestigationRecommendation } from '@/api/workflow'
import { Alert } from '@/components/common/Alert'
import { Button } from '@/components/ui/button'
import { Card, CardContent, CardDescription, CardHeader, CardTitle } from '@/components/ui/card'
import { Label } from '@/components/ui/label'
import { Select } from '@/components/ui/select'
import { Textarea } from '@/components/ui/textarea'
import type { ClaimDetail } from '@/types/claim'
import { claimStatusLabel } from '@/utils/format'

export function InvestigationActionCard({ claim }: { claim: ClaimDetail }) {
  const queryClient = useQueryClient()
  const [recommendation, setRecommendation] = useState<InvestigationRecommendation | ''>('')
  const [findings, setFindings] = useState('')
  const [feedback, setFeedback] = useState<{ tone: 'success' | 'error'; message: string } | null>(null)

  const mutation = useMutation({
    mutationFn: () => completeInvestigation(claim.id, findings, recommendation),
    onSuccess: (updated) => {
      setFindings('')
      setRecommendation('')
      setFeedback({
        tone: 'success',
        message: `Findings submitted. Claim returned to ${claimStatusLabel(updated.status)} for officer decision.`,
      })
      void queryClient.invalidateQueries({ queryKey: ['claim', claim.id] })
      void queryClient.invalidateQueries({ queryKey: ['claim-history', claim.id] })
      void queryClient.invalidateQueries({ queryKey: ['claim-audit', claim.id] })
      void queryClient.invalidateQueries({ queryKey: ['claims'] })
      void queryClient.invalidateQueries({ queryKey: ['claim-stats'] })
      void queryClient.invalidateQueries({ queryKey: ['notifications'] })
      void queryClient.invalidateQueries({ queryKey: ['notifications-unread-count'] })
    },
    onError: (err) => setFeedback({ tone: 'error', message: readApiError(err).message }),
  })

  const canComplete = claim.status === 'INVESTIGATION_REQUIRED'

  return (
    <Card className="border-purple-200 bg-white">
      <CardHeader className="pb-3">
        <CardTitle className="text-base">Investigation actions</CardTitle>
        <CardDescription>
          Submit your findings and optional recommendation to return this claim to the claim officer. Final approval,
          rejection, and settlement are recorded by a Claim Officer or Administrator.
        </CardDescription>
      </CardHeader>
      <CardContent className="space-y-4">
        {feedback ? <Alert tone={feedback.tone}>{feedback.message}</Alert> : null}

        {canComplete ? (
          <div className="space-y-3 rounded-lg border border-slate-200 bg-slate-50 p-4">
            <div className="max-w-xs space-y-1">
              <Label htmlFor="investigation-recommendation">Recommendation (optional)</Label>
              <Select
                id="investigation-recommendation"
                value={recommendation}
                disabled={mutation.isPending}
                onChange={(e) => setRecommendation(e.target.value as InvestigationRecommendation | '')}
              >
                <option value="">No recommendation</option>
                <option value="APPROVE">Recommend approval</option>
                <option value="REJECT">Recommend rejection</option>
                <option value="REQUEST_INFO">Recommend requesting info</option>
              </Select>
            </div>
            <div className="space-y-1">
              <Label htmlFor="investigation-findings">Investigation findings (mandatory) *</Label>
              <Textarea
                id="investigation-findings"
                rows={3}
                value={findings}
                disabled={mutation.isPending}
                placeholder="Summarize verified evidence, interviews, or policy exclusion findings..."
                onChange={(e) => setFindings(e.target.value)}
              />
            </div>
            <Button
              className="bg-purple-700 hover:bg-purple-800"
              disabled={mutation.isPending || !findings.trim()}
              onClick={() => mutation.mutate()}
            >
              <ClipboardCheck className="h-4 w-4" aria-hidden="true" />
              {mutation.isPending ? 'Submitting...' : 'Return to review'}
            </Button>
          </div>
        ) : (
          <p className="text-sm text-slate-600">
            This claim is currently <span className="font-medium text-slate-900">{claimStatusLabel(claim.status)}</span>.
            Investigation actions are available when a claim is in Investigation Required status.
          </p>
        )}
      </CardContent>
    </Card>
  )
}
