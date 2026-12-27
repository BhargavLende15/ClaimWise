import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { Lock, MessageSquare } from 'lucide-react'
import { useState } from 'react'
import { readApiError } from '@/api/errors'
import { addClaimNote, fetchClaimNotes } from '@/api/workflow'
import { Alert } from '@/components/common/Alert'
import { Button } from '@/components/ui/button'
import { Card, CardContent, CardDescription, CardHeader, CardTitle } from '@/components/ui/card'
import { Textarea } from '@/components/ui/textarea'
import { formatDateTime } from '@/utils/format'
import { roleLabel } from '@/utils/roles'

export function ClaimNotesCard({ claimId, canAdd }: { claimId: string; canAdd: boolean }) {
  const queryClient = useQueryClient()
  const [content, setContent] = useState('')
  const [internalOnly, setInternalOnly] = useState(true)
  const [error, setError] = useState<string | null>(null)

  const notes = useQuery({
    queryKey: ['claim-notes', claimId],
    queryFn: () => fetchClaimNotes(claimId),
  })

  const mutation = useMutation({
    mutationFn: () => addClaimNote(claimId, content, internalOnly),
    onSuccess: () => {
      setContent('')
      setError(null)
      void queryClient.invalidateQueries({ queryKey: ['claim-notes', claimId] })
      void queryClient.invalidateQueries({ queryKey: ['claim-audit', claimId] })
    },
    onError: (err) => setError(readApiError(err).message),
  })

  return (
    <Card>
      <CardHeader className="pb-3">
        <CardTitle className="flex items-center gap-2 text-base">
          <MessageSquare className="h-4 w-4 text-slate-700" aria-hidden="true" />
          Officer & case notes
        </CardTitle>
        <CardDescription>
          {canAdd
            ? 'Internal notes are hidden from policyholders. Customer-visible notes trigger a notification.'
            : 'Updates shared by your claim review team.'}
        </CardDescription>
      </CardHeader>
      <CardContent className="space-y-4">
        {error ? <Alert>{error}</Alert> : null}

        {canAdd ? (
          <div className="space-y-2 rounded-lg border border-slate-200 bg-slate-50 p-3">
            <Textarea
              rows={2}
              value={content}
              placeholder="Write a review note or update..."
              onChange={(e) => setContent(e.target.value)}
            />
            <div className="flex flex-wrap items-center justify-between gap-2">
              <label className="inline-flex cursor-pointer items-center gap-2 text-xs text-slate-700">
                <input
                  type="checkbox"
                  checked={internalOnly}
                  onChange={(e) => setInternalOnly(e.target.checked)}
                />
                Internal only (staff)
              </label>
              <Button
                size="sm"
                disabled={mutation.isPending || !content.trim()}
                onClick={() => mutation.mutate()}
              >
                {mutation.isPending ? 'Saving...' : 'Add note'}
              </Button>
            </div>
          </div>
        ) : null}

        {notes.isLoading ? (
          <div className="h-20 animate-pulse rounded-lg bg-slate-100" />
        ) : notes.isError ? (
          <Alert>Notes could not be loaded.</Alert>
        ) : notes.data && notes.data.length === 0 ? (
          <p className="text-xs text-slate-500">No notes recorded yet.</p>
        ) : notes.data ? (
          <ul className="space-y-2.5">
            {notes.data.map((note) => (
              <li
                key={note.id}
                className="rounded-lg border border-slate-200 bg-white p-3 text-xs"
              >
                <div className="flex flex-wrap items-center justify-between gap-2">
                  <span className="font-semibold text-slate-900">
                    {note.author.firstName} {note.author.lastName}{' '}
                    <span className="font-normal text-slate-500">({roleLabel(note.author.role)})</span>
                  </span>
                  <div className="flex items-center gap-2">
                    {note.internalOnly ? (
                      <span className="inline-flex items-center gap-1 rounded bg-slate-100 px-1.5 py-0.5 text-[10px] font-medium text-slate-700">
                        <Lock className="h-2.5 w-2.5" aria-hidden="true" />
                        Internal
                      </span>
                    ) : (
                      <span className="rounded bg-blue-50 px-1.5 py-0.5 text-[10px] font-medium text-blue-700">
                        Customer-visible
                      </span>
                    )}
                    <span className="text-[11px] text-slate-400">{formatDateTime(note.createdAt)}</span>
                  </div>
                </div>
                <p className="mt-1.5 whitespace-pre-line leading-5 text-slate-700">{note.content}</p>
              </li>
            ))}
          </ul>
        ) : null}
      </CardContent>
    </Card>
  )
}
