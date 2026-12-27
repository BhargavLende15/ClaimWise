import type { UserSummary } from '@/types/policy'

export type DocumentType =
  | 'INVOICE'
  | 'RECEIPT'
  | 'MEDICAL_REPORT'
  | 'POLICE_REPORT'
  | 'REPAIR_ESTIMATE'
  | 'PHOTO_EVIDENCE'
  | 'ID_PROOF'
  | 'OTHER'

export type DocumentProcessingStatus = 'PENDING' | 'PROCESSING' | 'COMPLETED' | 'FAILED'

export type ExtractionMethod = 'PDFBOX' | 'TIKA' | 'TESSERACT_OCR' | 'NONE'

export interface ClaimDocumentSummary {
  id: string
  claimId: string
  documentType: DocumentType
  originalFilename: string
  contentType: string
  sizeBytes: number
  sha256Hash: string
  processingStatus: DocumentProcessingStatus
  extractionMethod: ExtractionMethod
  pageCount: number | null
  hasExtractedText: boolean
  processingError: string | null
  uploadedBy: UserSummary
  processedAt: string | null
  createdAt: string
}

export interface ClaimDocumentDetail {
  id: string
  claimId: string
  documentType: DocumentType
  originalFilename: string
  contentType: string
  sizeBytes: number
  sha256Hash: string
  processingStatus: DocumentProcessingStatus
  extractionMethod: ExtractionMethod
  pageCount: number | null
  extractedText: string | null
  processingError: string | null
  uploadedBy: UserSummary
  processedAt: string | null
  createdAt: string
}

export const ALL_DOCUMENT_TYPES: DocumentType[] = [
  'INVOICE',
  'RECEIPT',
  'REPAIR_ESTIMATE',
  'MEDICAL_REPORT',
  'POLICE_REPORT',
  'PHOTO_EVIDENCE',
  'ID_PROOF',
  'OTHER',
]

export function documentTypeLabel(type: DocumentType) {
  switch (type) {
    case 'INVOICE':
      return 'Invoice'
    case 'RECEIPT':
      return 'Receipt'
    case 'REPAIR_ESTIMATE':
      return 'Repair estimate'
    case 'MEDICAL_REPORT':
      return 'Medical report'
    case 'POLICE_REPORT':
      return 'Police report'
    case 'PHOTO_EVIDENCE':
      return 'Photo evidence'
    case 'ID_PROOF':
      return 'ID proof'
    case 'OTHER':
      return 'Other'
  }
}

export function extractionMethodLabel(method: ExtractionMethod) {
  switch (method) {
    case 'PDFBOX':
      return 'Apache PDFBox'
    case 'TIKA':
      return 'Apache Tika'
    case 'TESSERACT_OCR':
      return 'Tesseract OCR'
    case 'NONE':
      return 'None'
  }
}

export function formatFileSize(bytes: number) {
  if (bytes < 1024) return `${bytes} B`
  if (bytes < 1024 * 1024) return `${(bytes / 1024).toFixed(1)} KB`
  return `${(bytes / (1024 * 1024)).toFixed(2)} MB`
}
