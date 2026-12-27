import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { ArrowLeft } from 'lucide-react'
import { Link, useNavigate, useSearchParams } from 'react-router-dom'
import { createClaim } from '@/api/claims'
import { fetchPolicies } from '@/api/policies'
import { ClaimForm } from '@/components/claims/ClaimForm'
import { Alert } from '@/components/common/Alert'
import { EmptyState } from '@/components/common/EmptyState'
import { Card, CardContent, CardDescription, CardHeader, CardTitle } from '@/components/ui/card'

export function NewClaimPage() {
  const [searchParams] = useSearchParams()
  const navigate = useNavigate()
  const queryClient = useQueryClient()
  const preselectedPolicyId = searchParams.get('policyId') ?? ''

  const policies = useQuery({
    queryKey: ['policies', 'for-claim-form'],
    queryFn: () => fetchPolicies({ page: 0, size: 100 }),
  })

  const mutation = useMutation({
    mutationFn: createClaim,
    onSuccess: (created) => {
      void queryClient.invalidateQueries({ queryKey: ['claims'] })
      void queryClient.invalidateQueries({ queryKey: ['claim-stats'] })
      navigate(`/app/claims/${created.id}`, {
        state: {
          banner:
            created.status === 'SUBMITTED'
              ? 'Your claim has been submitted and queued for review.'
              : 'Your claim draft has been saved. You can review and submit it anytime.',
        },
      })
    },
  })

  return (
    <div className="mx-auto flex max-w-3xl flex-col gap-6">
      <Link to="/app/claims" className="inline-flex w-fit items-center gap-1.5 text-sm font-medium text-blue-700 hover:underline">
        <ArrowLeft className="h-4 w-4" aria-hidden="true" />
        Back to my claims
      </Link>

      <div>
        <h1 className="text-2xl font-semibold text-slate-900">Submit a new claim</h1>
        <p className="mt-1 text-sm text-slate-600">
          Select a policy and provide incident details. You can save a draft or submit immediately for officer review.
        </p>
      </div>

      {policies.isLoading ? <div className="h-64 animate-pulse rounded-xl bg-white" /> : null}
      {policies.isError ? <Alert>Your policies could not be loaded.</Alert> : null}

      {policies.data && policies.data.content.length === 0 ? (
        <EmptyState
          title="No policies available"
          description="You need an insurance policy before you can submit a claim."
        />
      ) : null}

      {policies.data && policies.data.content.length > 0 ? (
        <Card>
          <CardHeader>
            <CardTitle className="text-lg">Claim details</CardTitle>
            <CardDescription>
              Supporting documents and automated OCR extraction will be available in the next phase.
            </CardDescription>
          </CardHeader>
          <CardContent>
            <ClaimForm
              policies={policies.data.content}
              defaultValues={{ policyId: preselectedPolicyId }}
              isPending={mutation.isPending}
              onSubmitClaim={async (values, submitImmediately) => {
                await mutation.mutateAsync({
                  ...values,
                  submitImmediately,
                })
              }}
            />
          </CardContent>
        </Card>
      ) : null}
    </div>
  )
}
