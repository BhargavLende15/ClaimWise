import { api } from '@/api/client'
import type { ClaimDocumentDetail, ClaimDocumentSummary, DocumentType } from '@/types/document'

const API_BASE = import.meta.env.VITE_API_BASE_URL ?? ''

export async function fetchClaimDocuments(claimId: string) {
  const { data } = await api.get<ClaimDocumentSummary[]>(`/api/v1/claims/${claimId}/documents`)
  return data
}

export async function fetchClaimDocument(claimId: string, documentId: string) {
  const { data } = await api.get<ClaimDocumentDetail>(`/api/v1/claims/${claimId}/documents/${documentId}`)
  return data
}

export async function uploadClaimDocument(
  claimId: string,
  file: File,
  documentType: DocumentType,
  onProgress?: (percent: number) => void,
) {
  const formData = new FormData()
  formData.append('file', file)
  formData.append('documentType', documentType)
  const { data } = await api.post<ClaimDocumentDetail>(`/api/v1/claims/${claimId}/documents`, formData, {
    headers: { 'Content-Type': 'multipart/form-data' },
    onUploadProgress: (event) => {
      if (event.total && onProgress) {
        onProgress(Math.round((event.loaded * 100) / event.total))
      }
    },
  })
  return data
}

export async function reprocessClaimDocument(claimId: string, documentId: string) {
  const { data } = await api.post<ClaimDocumentDetail>(`/api/v1/claims/${claimId}/documents/${documentId}/reprocess`)
  return data
}

export async function deleteClaimDocument(claimId: string, documentId: string) {
  await api.delete(`/api/v1/claims/${claimId}/documents/${documentId}`)
}

export function documentContentUrl(claimId: string, documentId: string, download = false) {
  return `${API_BASE}/api/v1/claims/${claimId}/documents/${documentId}/content${download ? '?download=true' : ''}`
}
