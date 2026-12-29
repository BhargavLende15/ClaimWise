import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { ArrowLeft, Calendar, MapPin, Send } from 'lucide-react'
import { useState } from 'react'
import { Link, useLocation, useParams } from 'react-router-dom'
import { fetchClaim, fetchClaimHistory, submitClaim, updateClaimDraft } from '@/api/claims'
import { readApiError } from '@/api/errors'
import { ApprovalWorkspaceBar } from '@/components/claims/ApprovalWorkspaceBar'
import { ClaimAssignmentCard } from '@/components/claims/ClaimAssignmentCard'
import { ClaimAuditCard } from '@/components/claims/ClaimAuditCard'
import { ClaimForm } from '@/components/claims/ClaimForm'
import { ClaimNotesCard } from '@/components/claims/ClaimNotesCard'
import { ClaimStatusTimeline } from '@/components/claims/ClaimStatusTimeline'
import { ClaimTransitionCard } from '@/components/claims/ClaimTransitionCard'
import { InvestigationActionCard } from '@/components/claims/InvestigationActionCard'
import { Alert } from '@/components/common/Alert'
import { ClaimStatusBadge, PolicyStatusBadge, PolicyTypeBadge } from '@/components/common/StatusBadge'
import { AiInvestigationPanel } from '@/components/ai/AiInvestigationPanel'
import { DocumentsWorkspaceSection } from '@/components/documents/DocumentsWorkspaceSection'
import { FraudRiskPanel } from '@/components/fraud/FraudRiskPanel'
import { PolicyValidationPanel } from '@/components/validation/PolicyValidationPanel'
import { Button } from '@/components/ui/button'
import { Card, CardContent, CardDescription, CardHeader, CardTitle } from '@/components/ui/card'
import { Label } from '@/components/ui/label'
import { Textarea } from '@/components/ui/textarea'
import { useAuth } from '@/features/auth/AuthProvider'
import { formatCurrency, formatDate, formatDateTime } from '@/utils/format'

export function ClaimDetailsPage() {
  const { id } = useParams<{ id: string }>()
  const location = useLocation()
  const { user } = useAuth()
  const queryClient = useQueryClient()

  const initialBanner = (location.state as { banner?: string } | null)?.banner ?? null
  const [banner, setBanner] = useState<string | null>(initialBanner)
  const [actionError, setActionError] = useState<string | null>(null)
  const [editingDraft, setEditingDraft] = useState(false)
  const [resubmitNote, setResubmitNote] = useState('')

  const claim = useQuery({
    queryKey: ['claim', id],
    queryFn: () => fetchClaim(id!),
    enabled: Boolean(id),
  })

  const history = useQuery({
    queryKey: ['claim-history', id],
    queryFn: () => fetchClaimHistory(id!),
    enabled: Boolean(id),
  })

  const submitMutation = useMutation({
    mutationFn: (note?: string) => submitClaim(id!, note),
    onSuccess: () => {
      setResubmitNote('')
      setActionError(null)
      setEditingDraft(false)
      setBanner('Claim submitted and queued for review.')
      void queryClient.invalidateQueries({ queryKey: ['claim', id] })
      void queryClient.invalidateQueries({ queryKey: ['claim-history', id] })
      void queryClient.invalidateQueries({ queryKey: ['claims'] })
      void queryClient.invalidateQueries({ queryKey: ['claim-stats'] })
    },
    onError: (err) => setActionError(readApiError(err).message),
  })

  const updateDraftMutation = useMutation({
    mutationFn: (payload: { title: string; description: string; incidentDate: string; incidentLocation: string; claimedAmount: number }) =>
      updateClaimDraft(id!, payload),
    onSuccess: () => {
      setEditingDraft(false)
      setActionError(null)
      setBanner('Draft updated.')
      void queryClient.invalidateQueries({ queryKey: ['claim', id] })
      void queryClient.invalidateQueries({ queryKey: ['claims'] })
    },
  })

  if (claim.isLoading) {
    return <div className="mx-auto h-72 max-w-7xl animate-pulse rounded-xl bg-white" />
  }

  if (claim.isError || !claim.data || !user) {
    return (
      <div className="mx-auto max-w-5xl space-y-4">
        <Link to="/app/claims" className="inline-flex items-center gap-1.5 text-sm font-medium text-blue-700 hover:underline">
          <ArrowLeft className="h-4 w-4" aria-hidden="true" />
          Back to claims
        </Link>
        <Alert>{readApiError(claim.error).message || 'Claim could not be loaded.'}</Alert>
      </div>
    )
  }

  const data = claim.data
  const isOwner = user.role === 'CUSTOMER' && user.id === data.customer.id
  const canManage = user.role === 'CLAIM_OFFICER' || user.role === 'ADMIN'
  const canUploadDocs =
    user.role === 'ADMIN' ||
    (user.role === 'CLAIM_OFFICER' && data.status !== 'DRAFT') ||
    (isOwner && data.status !== 'REJECTED' && data.status !== 'SETTLED')
  const canDeleteDocs =
    user.role === 'ADMIN' ||
    (isOwner && (data.status === 'DRAFT' || data.status === 'ADDITIONAL_INFORMATION_REQUIRED'))
  const isStaff = user.role === 'CLAIM_OFFICER' || user.role === 'INVESTIGATOR' || user.role === 'ADMIN'

  return (
    <div className="mx-auto flex max-w-7xl flex-col gap-6">
      <div className="flex flex-wrap items-center justify-between gap-3">
        <Link to="/app/claims" className="inline-flex items-center gap-1.5 text-sm font-medium text-blue-700 hover:underline">
          <ArrowLeft className="h-4 w-4" aria-hidden="true" />
          Back to claims
        </Link>
      </div>

      <div className="flex flex-wrap items-start justify-between gap-4 rounded-xl border border-slate-200 bg-white p-5">
        <div className="space-y-1.5">
          <div className="flex flex-wrap items-center gap-2">
            <h1 className="text-xl font-semibold text-slate-900">{data.claimNumber}</h1>
            <ClaimStatusBadge status={data.status} />
            <PolicyTypeBadge type={data.policy.policyType} />
          </div>
          <p className="text-base text-slate-800">{data.title}</p>
          <p className="text-xs text-slate-500">
            Created {formatDateTime(data.createdAt)}
            {data.submittedAt ? ` · Submitted ${formatDateTime(data.submittedAt)}` : ''}
          </p>
        </div>
        <div className="text-left sm:text-right">
          <p className="text-xs font-medium uppercase tracking-wide text-slate-500">Claimed amount</p>
          <p className="text-2xl font-semibold text-slate-900">{formatCurrency(data.claimedAmount)}</p>
        </div>
      </div>

      {banner ? <Alert tone="success">{banner}</Alert> : null}
      {actionError ? <Alert>{actionError}</Alert> : null}

      {canManage ? <ApprovalWorkspaceBar claim={data} /> : null}
      {user.role === 'INVESTIGATOR' ? <InvestigationActionCard claim={data} /> : null}

      <div className="grid gap-6 xl:grid-cols-12">
        {/* Left panel: Customer, Policy & Claim summary */}
        <div className="space-y-4 xl:col-span-3">
          <Card>
            <CardHeader>
              <CardTitle className="text-base">Policyholder</CardTitle>
            </CardHeader>
            <CardContent className="space-y-1 text-sm">
              <p className="font-medium text-slate-900">
                {data.customer.firstName} {data.customer.lastName}
              </p>
              <p className="break-all text-slate-600">{data.customer.email}</p>
            </CardContent>
          </Card>

          <Card>
            <CardHeader>
              <CardTitle className="text-base">Policy</CardTitle>
            </CardHeader>
            <CardContent className="space-y-3 text-sm">
              <div className="flex items-start justify-between gap-2">
                <div>
                  <Link
                    to={`/app/policies/${data.policy.id}`}
                    className="font-medium text-blue-700 hover:underline"
                  >
                    {data.policy.policyNumber}
                  </Link>
                  <p className="text-xs text-slate-600">{data.policy.planName}</p>
                </div>
                <PolicyStatusBadge status={data.policy.status} />
              </div>
              <dl className="grid grid-cols-2 gap-2 border-t border-slate-100 pt-3 text-xs">
                <div>
                  <dt className="text-slate-500">Coverage</dt>
                  <dd className="font-semibold text-slate-900">{formatCurrency(data.policy.coverageAmount)}</dd>
                </div>
                <div>
                  <dt className="text-slate-500">Max limit</dt>
                  <dd className="font-semibold text-slate-900">{formatCurrency(data.policy.maxClaimLimit)}</dd>
                </div>
                <div>
                  <dt className="text-slate-500">Deductible</dt>
                  <dd className="font-semibold text-slate-900">{formatCurrency(data.policy.deductible)}</dd>
                </div>
                <div>
                  <dt className="text-slate-500">Valid until</dt>
                  <dd className="font-semibold text-slate-900">{formatDate(data.policy.effectiveUntil)}</dd>
                </div>
              </dl>
            </CardContent>
          </Card>

          <Card>
            <CardHeader>
              <CardTitle className="text-base">Assigned team</CardTitle>
            </CardHeader>
            <CardContent className="space-y-3 text-sm">
              <div>
                <p className="text-xs text-slate-500">Claim officer</p>
                <p className="font-medium text-slate-900">
                  {data.assignedOfficer
                    ? `${data.assignedOfficer.firstName} ${data.assignedOfficer.lastName}`
                    : 'Unassigned'}
                </p>
              </div>
              <div>
                <p className="text-xs text-slate-500">Investigator</p>
                <p className="font-medium text-slate-900">
                  {data.assignedInvestigator
                    ? `${data.assignedInvestigator.firstName} ${data.assignedInvestigator.lastName}`
                    : 'Unassigned'}
                </p>
              </div>
            </CardContent>
          </Card>
        </div>

        {/* Center panel: Incident narrative, edit/resubmit, and status timeline */}
        <div className="space-y-6 xl:col-span-6">
          <Card>
            <CardHeader className="flex-row items-start justify-between gap-3">
              <div>
                <CardTitle className="text-base">Incident information</CardTitle>
                <CardDescription>Submitted claim details</CardDescription>
              </div>
              {isOwner && data.status === 'DRAFT' ? (
                <Button variant="outline" size="sm" onClick={() => setEditingDraft((prev) => !prev)}>
                  {editingDraft ? 'Cancel edit' : 'Edit draft'}
                </Button>
              ) : null}
            </CardHeader>
            <CardContent className="space-y-4">
              {editingDraft ? (
                <ClaimForm
                  policies={[data.policy]}
                  lockPolicy
                  mode="edit"
                  defaultValues={{
                    policyId: data.policy.id,
                    title: data.title,
                    description: data.description,
                    incidentDate: data.incidentDate,
                    incidentLocation: data.incidentLocation,
                    claimedAmount: data.claimedAmount,
                  }}
                  isPending={updateDraftMutation.isPending}
                  onSubmitClaim={async (values) => {
                    await updateDraftMutation.mutateAsync({
                      title: values.title,
                      description: values.description,
                      incidentDate: values.incidentDate,
                      incidentLocation: values.incidentLocation,
                      claimedAmount: values.claimedAmount,
                    })
                  }}
                />
              ) : (
                <>
                  <div className="flex flex-wrap gap-x-6 gap-y-2 text-sm text-slate-600">
                    <span className="inline-flex items-center gap-1.5">
                      <Calendar className="h-4 w-4 text-slate-400" aria-hidden="true" />
                      {formatDate(data.incidentDate)}
                    </span>
                    <span className="inline-flex items-center gap-1.5">
                      <MapPin className="h-4 w-4 text-slate-400" aria-hidden="true" />
                      {data.incidentLocation}
                    </span>
                  </div>
                  <p className="whitespace-pre-line text-sm leading-6 text-slate-700">{data.description}</p>
                </>
              )}

              {isOwner && data.status === 'DRAFT' && !editingDraft ? (
                <div className="flex flex-wrap items-center gap-3 border-t border-slate-100 pt-4">
                  <Button disabled={submitMutation.isPending} onClick={() => submitMutation.mutate(undefined)}>
                    <Send className="h-4 w-4" aria-hidden="true" />
                    {submitMutation.isPending ? 'Submitting...' : 'Submit claim for review'}
                  </Button>
                </div>
              ) : null}

              {isOwner && data.status === 'ADDITIONAL_INFORMATION_REQUIRED' ? (
                <div className="space-y-3 rounded-lg border border-orange-200 bg-orange-50/70 p-4">
                  <Label htmlFor="resubmit-note">Provide requested information and resubmit</Label>
                  <Textarea
                    id="resubmit-note"
                    rows={3}
                    value={resubmitNote}
                    placeholder="Add the clarification or details requested by the claim officer..."
                    onChange={(e) => setResubmitNote(e.target.value)}
                  />
                  <Button
                    disabled={submitMutation.isPending || !resubmitNote.trim()}
                    onClick={() => submitMutation.mutate(resubmitNote)}
                  >
                    <Send className="h-4 w-4" aria-hidden="true" />
                    {submitMutation.isPending ? 'Resubmitting...' : 'Resubmit claim'}
                  </Button>
                </div>
              ) : null}
            </CardContent>
          </Card>

          <DocumentsWorkspaceSection
            claimId={data.id}
            canUpload={canUploadDocs}
            canDelete={canDeleteDocs}
          />

          <PolicyValidationPanel claimId={data.id} canRun={isStaff} />

          <Card>
            <CardHeader>
              <CardTitle className="text-base">Status timeline</CardTitle>
              <CardDescription>Recorded lifecycle transitions and assignment updates</CardDescription>
            </CardHeader>
            <CardContent>
              {history.isLoading ? (
                <div className="h-32 animate-pulse rounded-lg bg-slate-100" />
              ) : history.isError ? (
                <Alert>Status history could not be loaded.</Alert>
              ) : (
                <ClaimStatusTimeline entries={history.data ?? []} />
              )}
            </CardContent>
          </Card>
        </div>

        {/* Right panel: AI investigation, fraud risk signals, and officer controls */}
        <div className="space-y-4 xl:col-span-3">
          {isStaff ? (
            <>
              <AiInvestigationPanel claimId={data.id} />
              <FraudRiskPanel claimId={data.id} />
            </>
          ) : null}

          {canManage ? (
            <>
              <ClaimTransitionCard claim={data} />
              <ClaimAssignmentCard claim={data} currentUserId={user.id} currentUserRole={user.role} />
            </>
          ) : !isStaff ? (
            <Card>
              <CardHeader>
                <CardTitle className="text-base">Review progress</CardTitle>
              </CardHeader>
              <CardContent className="space-y-2 text-sm text-slate-600">
                <p>
                  Your claim is tracked here through every review step. You will be asked to respond if additional information is needed.
                </p>
              </CardContent>
            </Card>
          ) : null}
        </div>
      </div>

      {/* Bottom section: Officer notes and immutable audit log */}
      <div className="space-y-4">
        <div className={isStaff ? 'grid gap-4 lg:grid-cols-2' : ''}>
          <ClaimNotesCard claimId={data.id} canAdd={isStaff} />
          {isStaff ? <ClaimAuditCard claimId={data.id} /> : null}
        </div>
      </div>
    </div>
  )
}
