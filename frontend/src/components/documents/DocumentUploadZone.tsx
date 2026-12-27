import { useMutation, useQueryClient } from '@tanstack/react-query'
import { UploadCloud } from 'lucide-react'
import { useRef, useState } from 'react'
import { uploadClaimDocument } from '@/api/documents'
import { readApiError } from '@/api/errors'
import { Alert } from '@/components/common/Alert'
import { validateDocumentFile } from '@/components/documents/validation'
import { Button } from '@/components/ui/button'
import { Label } from '@/components/ui/label'
import { Select } from '@/components/ui/select'
import { cn } from '@/lib/utils'
import {
  ALL_DOCUMENT_TYPES,
  documentTypeLabel,
  type ClaimDocumentDetail,
  type DocumentType,
} from '@/types/document'

export function DocumentUploadZone({
  claimId,
  onUploaded,
}: {
  claimId: string
  onUploaded?: (doc: ClaimDocumentDetail) => void
}) {
  const queryClient = useQueryClient()
  const inputRef = useRef<HTMLInputElement>(null)
  const [documentType, setDocumentType] = useState<DocumentType>('INVOICE')
  const [isDragging, setIsDragging] = useState(false)
  const [progress, setProgress] = useState<number>(0)
  const [feedback, setFeedback] = useState<{ tone: 'success' | 'error' | 'info'; message: string } | null>(null)

  const mutation = useMutation({
    mutationFn: (file: File) => uploadClaimDocument(claimId, file, documentType, setProgress),
    onSuccess: (doc) => {
      setProgress(0)
      if (doc.processingStatus === 'FAILED') {
        setFeedback({
          tone: 'info',
          message: `Uploaded "${doc.originalFilename}", but text extraction failed: ${doc.processingError ?? 'OCR unavailable.'}`,
        })
      } else {
        setFeedback({
          tone: 'success',
          message: `Uploaded "${doc.originalFilename}" and extracted text successfully.`,
        })
      }
      void queryClient.invalidateQueries({ queryKey: ['claim-documents', claimId] })
      onUploaded?.(doc)
    },
    onError: (err) => {
      setProgress(0)
      setFeedback({ tone: 'error', message: readApiError(err).message })
    },
  })

  function handleFile(file: File | undefined) {
    if (!file || mutation.isPending) return
    const validationError = validateDocumentFile(file)
    if (validationError) {
      setFeedback({ tone: 'error', message: validationError })
      return
    }
    setFeedback(null)
    setProgress(5)
    mutation.mutate(file)
  }

  return (
    <div className="space-y-3">
      {feedback ? <Alert tone={feedback.tone}>{feedback.message}</Alert> : null}

      <div className="flex flex-wrap items-end gap-3">
        <div className="w-48 space-y-1">
          <Label htmlFor="doc-type-select">Document type</Label>
          <Select
            id="doc-type-select"
            value={documentType}
            disabled={mutation.isPending}
            onChange={(e) => setDocumentType(e.target.value as DocumentType)}
          >
            {ALL_DOCUMENT_TYPES.map((t) => (
              <option key={t} value={t}>
                {documentTypeLabel(t)}
              </option>
            ))}
          </Select>
        </div>
        <Button
          type="button"
          variant="outline"
          disabled={mutation.isPending}
          onClick={() => inputRef.current?.click()}
        >
          Choose file
        </Button>
        <input
          ref={inputRef}
          type="file"
          className="hidden"
          accept=".pdf,.jpg,.jpeg,.png,application/pdf,image/jpeg,image/png"
          onChange={(e) => {
            handleFile(e.target.files?.[0])
            e.target.value = ''
          }}
        />
      </div>

      <div
        role="button"
        tabIndex={0}
        onKeyDown={(e) => {
          if (e.key === 'Enter' || e.key === ' ') {
            e.preventDefault()
            inputRef.current?.click()
          }
        }}
        onClick={() => inputRef.current?.click()}
        onDragOver={(e) => {
          e.preventDefault()
          setIsDragging(true)
        }}
        onDragLeave={() => setIsDragging(false)}
        onDrop={(e) => {
          e.preventDefault()
          setIsDragging(false)
          handleFile(e.dataTransfer.files[0])
        }}
        className={cn(
          'flex cursor-pointer flex-col items-center justify-center gap-2 rounded-lg border-2 border-dashed px-4 py-6 text-center transition-colors',
          isDragging ? 'border-blue-600 bg-blue-50' : 'border-slate-300 bg-slate-50/70 hover:border-blue-400 hover:bg-blue-50/40',
          mutation.isPending && 'pointer-events-none opacity-75',
        )}
      >
        <UploadCloud className="h-6 w-6 text-blue-700" aria-hidden="true" />
        <div className="text-sm text-slate-700">
          <span className="font-medium text-blue-700">Click to upload</span> or drag and drop
        </div>
        <p className="text-xs text-slate-500">PDF, JPEG, or PNG up to 10 MB. Verified with magic-byte scanning.</p>
      </div>

      {mutation.isPending ? (
        <div className="space-y-1">
          <div className="flex justify-between text-xs text-slate-600">
            <span>Uploading and extracting text...</span>
            <span>{progress}%</span>
          </div>
          <div className="h-2 w-full overflow-hidden rounded-full bg-slate-200">
            <div
              className="h-full bg-blue-600 transition-all duration-200"
              style={{ width: `${Math.max(progress, 8)}%` }}
            />
          </div>
        </div>
      ) : null}
    </div>
  )
}
