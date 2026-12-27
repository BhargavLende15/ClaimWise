import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { Copy, Download, Eye, FileText, RefreshCw, Trash2 } from 'lucide-react'
import { useEffect, useState } from 'react'
import {
  deleteClaimDocument,
  documentContentUrl,
  fetchClaimDocument,
  fetchClaimDocuments,
  reprocessClaimDocument,
} from '@/api/documents'
import { readApiError } from '@/api/errors'
import { Alert } from '@/components/common/Alert'
import { DocumentStatusBadge } from '@/components/documents/DocumentStatusBadge'
import { DocumentUploadZone } from '@/components/documents/DocumentUploadZone'
import { Button } from '@/components/ui/button'
import { Card, CardContent, CardDescription, CardHeader, CardTitle } from '@/components/ui/card'
import { cn } from '@/lib/utils'
import {
  documentTypeLabel,
  extractionMethodLabel,
  formatFileSize,
} from '@/types/document'
import { formatDateTime } from '@/utils/format'

export function DocumentsWorkspaceSection({
  claimId,
  canUpload,
  canDelete,
}: {
  claimId: string
  canUpload: boolean
  canDelete: boolean
}) {
  const queryClient = useQueryClient()
  const [selectedId, setSelectedId] = useState<string | null>(null)
  const [viewerTab, setViewerTab] = useState<'preview' | 'text'>('preview')
  const [copied, setCopied] = useState(false)
  const [actionError, setActionError] = useState<string | null>(null)

  const documents = useQuery({
    queryKey: ['claim-documents', claimId],
    queryFn: () => fetchClaimDocuments(claimId),
  })

  useEffect(() => {
    if (!documents.data || documents.data.length === 0) {
      setSelectedId(null)
      return
    }
    if (!selectedId || !documents.data.some((d) => d.id === selectedId)) {
      setSelectedId(documents.data[0].id)
    }
  }, [documents.data, selectedId])

  const detail = useQuery({
    queryKey: ['claim-document', claimId, selectedId],
    queryFn: () => fetchClaimDocument(claimId, selectedId!),
    enabled: Boolean(selectedId),
  })

  const reprocessMutation = useMutation({
    mutationFn: (docId: string) => reprocessClaimDocument(claimId, docId),
    onSuccess: (updated) => {
      setActionError(null)
      void queryClient.invalidateQueries({ queryKey: ['claim-documents', claimId] })
      queryClient.setQueryData(['claim-document', claimId, updated.id], updated)
    },
    onError: (err) => setActionError(readApiError(err).message),
  })

  const deleteMutation = useMutation({
    mutationFn: (docId: string) => deleteClaimDocument(claimId, docId),
    onSuccess: () => {
      setActionError(null)
      setSelectedId(null)
      void queryClient.invalidateQueries({ queryKey: ['claim-documents', claimId] })
    },
    onError: (err) => setActionError(readApiError(err).message),
  })

  async function copyExtractedText(text: string) {
    try {
      await navigator.clipboard.writeText(text)
      setCopied(true)
      setTimeout(() => setCopied(false), 1800)
    } catch {
      setActionError('Could not copy text to clipboard.')
    }
  }

  return (
    <Card>
      <CardHeader>
        <CardTitle className="text-base">Supporting documents & OCR</CardTitle>
        <CardDescription>
          Upload invoices, receipts, reports, or photos. PDF text is extracted via Apache PDFBox; images use Tesseract OCR when installed.
        </CardDescription>
      </CardHeader>
      <CardContent className="space-y-5">
        {actionError ? <Alert>{actionError}</Alert> : null}

        {canUpload ? (
          <DocumentUploadZone
            claimId={claimId}
            onUploaded={(doc) => {
              setSelectedId(doc.id)
              setViewerTab(doc.processingStatus === 'COMPLETED' && doc.extractedText ? 'text' : 'preview')
              queryClient.setQueryData(['claim-document', claimId, doc.id], doc)
            }}
          />
        ) : null}

        {documents.isLoading ? (
          <div className="h-24 animate-pulse rounded-lg bg-slate-100" />
        ) : documents.isError ? (
          <Alert>Documents could not be loaded.</Alert>
        ) : documents.data && documents.data.length === 0 ? (
          <p className="rounded-lg border border-dashed border-slate-200 bg-slate-50 px-4 py-6 text-center text-sm text-slate-500">
            No supporting documents uploaded for this claim yet.
          </p>
        ) : documents.data ? (
          <div className="space-y-4">
            <ul className="divide-y divide-slate-100 overflow-hidden rounded-lg border border-slate-200">
              {documents.data.map((doc) => {
                const active = doc.id === selectedId
                return (
                  <li
                    key={doc.id}
                    className={cn(
                      'flex flex-wrap items-center justify-between gap-3 px-3 py-2.5 text-sm transition-colors',
                      active ? 'bg-blue-50/70' : 'bg-white hover:bg-slate-50',
                    )}
                  >
                    <button
                      type="button"
                      onClick={() => setSelectedId(doc.id)}
                      className="flex min-w-0 flex-1 items-start gap-2.5 text-left"
                    >
                      <FileText className="mt-0.5 h-4 w-4 shrink-0 text-blue-700" aria-hidden="true" />
                      <div className="min-w-0">
                        <p className="truncate font-medium text-slate-900">{doc.originalFilename}</p>
                        <p className="text-xs text-slate-500">
                          {documentTypeLabel(doc.documentType)} · {formatFileSize(doc.sizeBytes)} · SHA-256{' '}
                          <span className="font-mono">{doc.sha256Hash.slice(0, 10)}…</span>
                        </p>
                      </div>
                    </button>
                    <div className="flex flex-wrap items-center gap-2">
                      <DocumentStatusBadge status={doc.processingStatus} />
                      <a
                        href={documentContentUrl(claimId, doc.id, true)}
                        className="inline-flex h-7 w-7 items-center justify-center rounded-md border border-slate-200 text-slate-600 hover:bg-slate-100"
                        title="Download document"
                        aria-label={`Download ${doc.originalFilename}`}
                      >
                        <Download className="h-3.5 w-3.5" aria-hidden="true" />
                      </a>
                      {canUpload ? (
                        <button
                          type="button"
                          disabled={reprocessMutation.isPending}
                          onClick={() => reprocessMutation.mutate(doc.id)}
                          className="inline-flex h-7 w-7 items-center justify-center rounded-md border border-slate-200 text-slate-600 hover:bg-slate-100 disabled:opacity-50"
                          title="Retry text extraction"
                          aria-label={`Retry extraction for ${doc.originalFilename}`}
                        >
                          <RefreshCw className={cn('h-3.5 w-3.5', reprocessMutation.isPending && 'animate-spin')} aria-hidden="true" />
                        </button>
                      ) : null}
                      {canDelete ? (
                        <button
                          type="button"
                          disabled={deleteMutation.isPending}
                          onClick={() => deleteMutation.mutate(doc.id)}
                          className="inline-flex h-7 w-7 items-center justify-center rounded-md border border-red-200 text-red-600 hover:bg-red-50 disabled:opacity-50"
                          title="Delete document"
                          aria-label={`Delete ${doc.originalFilename}`}
                        >
                          <Trash2 className="h-3.5 w-3.5" aria-hidden="true" />
                        </button>
                      ) : null}
                    </div>
                  </li>
                )
              })}
            </ul>

            {selectedId ? (
              <div className="overflow-hidden rounded-lg border border-slate-200 bg-white">
                <div className="flex flex-wrap items-center justify-between gap-2 border-b border-slate-200 bg-slate-50 px-3 py-2">
                  <div className="flex gap-1">
                    <button
                      type="button"
                      onClick={() => setViewerTab('preview')}
                      className={cn(
                        'inline-flex items-center gap-1.5 rounded-md px-3 py-1.5 text-xs font-medium',
                        viewerTab === 'preview' ? 'bg-white text-blue-700 shadow-xs' : 'text-slate-600 hover:text-slate-900',
                      )}
                    >
                      <Eye className="h-3.5 w-3.5" aria-hidden="true" />
                      Preview
                    </button>
                    <button
                      type="button"
                      onClick={() => setViewerTab('text')}
                      className={cn(
                        'inline-flex items-center gap-1.5 rounded-md px-3 py-1.5 text-xs font-medium',
                        viewerTab === 'text' ? 'bg-white text-blue-700 shadow-xs' : 'text-slate-600 hover:text-slate-900',
                      )}
                    >
                      <FileText className="h-3.5 w-3.5" aria-hidden="true" />
                      Extracted text
                    </button>
                  </div>
                  {detail.data ? (
                    <span className="text-xs text-slate-500">
                      {extractionMethodLabel(detail.data.extractionMethod)}
                      {detail.data.pageCount ? ` · ${detail.data.pageCount} page${detail.data.pageCount > 1 ? 's' : ''}` : ''}
                      {` · ${formatDateTime(detail.data.createdAt)}`}
                    </span>
                  ) : null}
                </div>

                {detail.isLoading ? (
                  <div className="h-48 animate-pulse bg-slate-100" />
                ) : detail.isError || !detail.data ? (
                  <div className="p-4">
                    <Alert>Document details could not be loaded.</Alert>
                  </div>
                ) : viewerTab === 'preview' ? (
                  <div className="bg-slate-100 p-3">
                    {detail.data.contentType === 'application/pdf' ? (
                      <iframe
                        title={detail.data.originalFilename}
                        src={documentContentUrl(claimId, detail.data.id)}
                        className="h-96 w-full rounded border border-slate-200 bg-white"
                      />
                    ) : (
                      <img
                        src={documentContentUrl(claimId, detail.data.id)}
                        alt={detail.data.originalFilename}
                        className="mx-auto max-h-96 rounded border border-slate-200 bg-white object-contain"
                      />
                    )}
                  </div>
                ) : (
                  <div className="space-y-3 p-4">
                    {detail.data.processingStatus === 'FAILED' ? (
                      <div className="space-y-2">
                        <Alert>{detail.data.processingError ?? 'Text extraction failed for this document.'}</Alert>
                        {canUpload ? (
                          <Button
                            size="sm"
                            variant="outline"
                            disabled={reprocessMutation.isPending}
                            onClick={() => reprocessMutation.mutate(detail.data.id)}
                          >
                            <RefreshCw className={cn('h-3.5 w-3.5', reprocessMutation.isPending && 'animate-spin')} aria-hidden="true" />
                            Retry extraction
                          </Button>
                        ) : null}
                      </div>
                    ) : detail.data.extractedText ? (
                      <>
                        <div className="flex justify-end">
                          <Button
                            size="sm"
                            variant="outline"
                            onClick={() => void copyExtractedText(detail.data.extractedText!)}
                          >
                            <Copy className="h-3.5 w-3.5" aria-hidden="true" />
                            {copied ? 'Copied' : 'Copy text'}
                          </Button>
                        </div>
                        <pre className="max-h-80 overflow-auto whitespace-pre-wrap rounded-md border border-slate-200 bg-slate-50 p-3 font-mono text-xs leading-5 text-slate-800">
                          {detail.data.extractedText}
                        </pre>
                      </>
                    ) : (
                      <p className="text-sm text-slate-500">No text was detected in this document.</p>
                    )}
                  </div>
                )}
              </div>
            ) : null}
          </div>
        ) : null}
      </CardContent>
    </Card>
  )
}
