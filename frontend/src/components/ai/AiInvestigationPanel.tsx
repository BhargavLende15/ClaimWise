import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { AlertCircle, History, Loader2, RefreshCw, Sparkles, WifiOff } from 'lucide-react'
import { useState } from 'react'
import { Link } from 'react-router-dom'
import { fetchAiReportHistory, fetchAiStatus, fetchLatestAiReport, generateAiReport } from '@/api/ai'
import { readApiError } from '@/api/errors'
import { Alert } from '@/components/common/Alert'
import { Button } from '@/components/ui/button'
import { Card, CardContent, CardDescription, CardHeader, CardTitle } from '@/components/ui/card'
import { cn } from '@/lib/utils'
import { formatCurrency, formatDateTime } from '@/utils/format'

export function AiInvestigationPanel({ claimId }: { claimId: string }) {
  const queryClient = useQueryClient()
  const [showHistory, setShowHistory] = useState(false)
  const [actionError, setActionError] = useState<string | null>(null)

  const status = useQuery({
    queryKey: ['ai-status'],
    queryFn: fetchAiStatus,
    staleTime: 30_000,
  })

  const latest = useQuery({
    queryKey: ['claim-ai', claimId],
    queryFn: () => fetchLatestAiReport(claimId),
  })

  const history = useQuery({
    queryKey: ['claim-ai-history', claimId],
    queryFn: () => fetchAiReportHistory(claimId),
    enabled: showHistory,
  })

  const generateMutation = useMutation({
    mutationFn: () => generateAiReport(claimId),
    onSuccess: (report) => {
      setActionError(null)
      queryClient.setQueryData(['claim-ai', claimId], report)
      void queryClient.invalidateQueries({ queryKey: ['claim-ai-history', claimId] })
    },
    onError: (err) => setActionError(readApiError(err).message),
  })

  const report = latest.data

  return (
    <Card className="border-indigo-200 bg-indigo-50/20">
      <CardHeader className="pb-3">
        <div className="flex items-start justify-between gap-2">
          <CardTitle className="flex items-center gap-2 text-base text-indigo-950">
            <Sparkles className="h-4 w-4 text-indigo-600" aria-hidden="true" />
            AI investigation
          </CardTitle>
          {status.data ? (
            <span
              className={cn(
                'inline-flex shrink-0 items-center gap-1 rounded-full border px-2 py-0.5 text-[10px] font-semibold uppercase tracking-wide',
                status.data.available
                  ? 'border-emerald-200 bg-emerald-50 text-emerald-800'
                  : 'border-amber-200 bg-amber-50 text-amber-800',
              )}
            >
              {status.data.available ? 'Ollama ready' : 'Offline'}
            </span>
          ) : null}
        </div>
        <CardDescription className="text-indigo-900/70">
          {status.data
            ? `Advisory RAG (${status.data.chatModel} · ${status.data.embeddingModel})`
            : 'Advisory assistant distinct from deterministic rules'}
        </CardDescription>
      </CardHeader>

      <CardContent className="space-y-4">
        {actionError ? <Alert>{actionError}</Alert> : null}

        {status.data && !status.data.available ? (
          <div className="flex items-start gap-2 rounded-md border border-amber-200 bg-amber-50 px-3 py-2 text-xs text-amber-900">
            <WifiOff className="mt-0.5 h-3.5 w-3.5 shrink-0" aria-hidden="true" />
            <span>{status.data.message}</span>
          </div>
        ) : null}

        <div className="flex flex-wrap gap-2">
          <Button
            size="sm"
            className="flex-1 bg-indigo-700 hover:bg-indigo-800"
            disabled={generateMutation.isPending}
            onClick={() => generateMutation.mutate()}
          >
            {generateMutation.isPending ? (
              <>
                <Loader2 className="h-3.5 w-3.5 animate-spin" aria-hidden="true" />
                Analyzing...
              </>
            ) : (
              <>
                <RefreshCw className="h-3.5 w-3.5" aria-hidden="true" />
                {report ? 'Regenerate report' : 'Generate report'}
              </>
            )}
          </Button>
          {report ? (
            <Button size="sm" variant="outline" onClick={() => setShowHistory((prev) => !prev)}>
              <History className="h-3.5 w-3.5" aria-hidden="true" />
              {showHistory ? 'Hide' : 'History'}
            </Button>
          ) : null}
        </div>

        {latest.isLoading ? (
          <div className="h-24 animate-pulse rounded-lg bg-white" />
        ) : latest.isError ? (
          <Alert>AI investigation report could not be loaded.</Alert>
        ) : !report ? (
          <p className="rounded-lg border border-dashed border-indigo-200 bg-white/70 px-3 py-5 text-center text-xs text-slate-600">
            No AI report generated yet. Click &ldquo;Generate report&rdquo; to request an advisory synthesis using claim data, documents, and historical cases.
          </p>
        ) : (
          <div className="space-y-3">
            <p className="rounded-md border border-indigo-200 bg-white px-2.5 py-2 text-[11px] leading-4 text-indigo-950">
              <strong className="font-semibold">AI-Generated Advisory:</strong> {report.disclaimer}
            </p>

            {report.status !== 'COMPLETED' ? (
              <div className="flex items-start gap-2 rounded-lg border border-amber-200 bg-amber-50 p-3 text-xs text-amber-950">
                <AlertCircle className="mt-0.5 h-4 w-4 shrink-0 text-amber-700" aria-hidden="true" />
                <div className="space-y-1">
                  <p className="font-semibold">
                    {report.status === 'UNAVAILABLE' ? 'AI provider unavailable' : 'Report generation failed'}
                  </p>
                  <p className="leading-5">{report.errorMessage ?? 'Please verify Ollama is running and retry.'}</p>
                  <p className="text-[11px] text-amber-800">{formatDateTime(report.generatedAt)}</p>
                </div>
              </div>
            ) : (
              <div className="space-y-3 text-xs">
                <div className="rounded-lg border border-indigo-100 bg-white p-3">
                  <div className="mb-1 flex flex-wrap items-center justify-between gap-1">
                    <span className="font-semibold text-indigo-950">Summary</span>
                    <span className="text-[10px] font-medium text-slate-500">
                      {report.usedRag ? 'pgvector RAG' : 'No vector matches'} · {formatDateTime(report.generatedAt)}
                    </span>
                  </div>
                  <p className="leading-5 text-slate-700">{report.summary}</p>
                </div>

                {Object.keys(report.extractedInformation).length > 0 ? (
                  <SectionBox title="Extracted information">
                    <dl className="grid grid-cols-1 gap-1.5">
                      {Object.entries(report.extractedInformation).map(([k, v]) => (
                        <div key={k} className="flex justify-between gap-2 border-b border-slate-100 pb-1 last:border-0 last:pb-0">
                          <dt className="font-medium text-slate-500">{k}</dt>
                          <dd className="text-right text-slate-800">{v}</dd>
                        </div>
                      ))}
                    </dl>
                  </SectionBox>
                ) : null}

                {report.inconsistencies.length > 0 ? (
                  <BulletSection title="Potential inconsistencies" items={report.inconsistencies} tone="amber" />
                ) : null}

                {report.missingInformation.length > 0 ? (
                  <BulletSection title="Missing documents / info" items={report.missingInformation} tone="slate" />
                ) : null}

                {report.investigationSteps.length > 0 ? (
                  <BulletSection title="Suggested next steps" items={report.investigationSteps} tone="indigo" />
                ) : null}

                {report.uncertainties.length > 0 ? (
                  <BulletSection title="Uncertainties noted" items={report.uncertainties} tone="amber" />
                ) : null}

                {report.evidenceReferences.length > 0 ? (
                  <SectionBox title="Evidence references">
                    <div className="flex flex-wrap gap-1.5">
                      {report.evidenceReferences.map((ref) => (
                        <span key={ref} className="rounded bg-slate-100 px-2 py-0.5 font-mono text-[11px] text-slate-700">
                          {ref}
                        </span>
                      ))}
                    </div>
                  </SectionBox>
                ) : null}
              </div>
            )}

            {report.similarClaims.length > 0 ? (
              <SectionBox title="Historical claim comparisons">
                <ul className="space-y-2">
                  {report.similarClaims.map((sim) => (
                    <li key={sim.claimId} className="rounded border border-slate-100 bg-slate-50 p-2 text-xs">
                      <div className="flex items-center justify-between gap-2">
                        <Link to={`/app/claims/${sim.claimId}`} className="font-semibold text-blue-700 hover:underline">
                          {sim.claimNumber}
                        </Link>
                        <span className="text-[10px] font-medium text-slate-500">
                          {sim.similarityMethod === 'PGVECTOR_COSINE'
                            ? `${Math.round(sim.similarityScore * 100)}% similar`
                            : 'Same policy type'}
                        </span>
                      </div>
                      <p className="truncate text-slate-700">{sim.title}</p>
                      <p className="text-[11px] text-slate-500">
                        {formatCurrency(sim.claimedAmount)} · {sim.status}
                      </p>
                    </li>
                  ))}
                </ul>
              </SectionBox>
            ) : null}

            {showHistory && history.data ? (
              <div className="space-y-1.5 border-t border-indigo-100 pt-3">
                <p className="text-[11px] font-semibold uppercase tracking-wide text-slate-500">
                  Report history ({history.data.length})
                </p>
                <ul className="space-y-1 text-xs">
                  {history.data.map((item) => (
                    <li key={item.id} className="flex items-center justify-between gap-2 rounded bg-white px-2.5 py-1.5">
                      <span
                        className={cn(
                          'font-medium',
                          item.status === 'COMPLETED' ? 'text-emerald-700' : 'text-amber-700',
                        )}
                      >
                        {item.status}
                      </span>
                      <span className="text-[11px] text-slate-500">{formatDateTime(item.generatedAt)}</span>
                    </li>
                  ))}
                </ul>
              </div>
            ) : null}
          </div>
        )}
      </CardContent>
    </Card>
  )
}

function SectionBox({ title, children }: { title: string; children: React.ReactNode }) {
  return (
    <div className="space-y-1.5 rounded-lg border border-indigo-100 bg-white p-3">
      <p className="text-[11px] font-semibold uppercase tracking-wide text-slate-500">{title}</p>
      {children}
    </div>
  )
}

function BulletSection({
  title,
  items,
  tone,
}: {
  title: string
  items: string[]
  tone: 'amber' | 'slate' | 'indigo'
}) {
  const dot = tone === 'amber' ? 'bg-amber-500' : tone === 'indigo' ? 'bg-indigo-500' : 'bg-slate-400'
  return (
    <SectionBox title={title}>
      <ul className="space-y-1.5 text-slate-700">
        {items.map((item, idx) => (
          <li key={`${title}-${idx}`} className="flex items-start gap-2 leading-5">
            <span className={cn('mt-2 h-1.5 w-1.5 shrink-0 rounded-full', dot)} aria-hidden="true" />
            <span>{item}</span>
          </li>
        ))}
      </ul>
    </SectionBox>
  )
}
