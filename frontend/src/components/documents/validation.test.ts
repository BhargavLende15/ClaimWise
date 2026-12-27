import { describe, expect, it } from 'vitest'
import { MAX_DOCUMENT_BYTES, validateDocumentFile } from '@/components/documents/validation'

describe('validateDocumentFile', () => {
  it('accepts valid PDF, JPEG, and PNG files', () => {
    expect(validateDocumentFile({ name: 'invoice.pdf', type: 'application/pdf', size: 1024 })).toBeNull()
    expect(validateDocumentFile({ name: 'photo.jpg', type: 'image/jpeg', size: 2048 })).toBeNull()
    expect(validateDocumentFile({ name: 'scan.PNG', type: 'image/png', size: 4096 })).toBeNull()
  })

  it('rejects unsupported extensions, empty files, and oversized files', () => {
    expect(validateDocumentFile({ name: 'script.exe', type: 'application/octet-stream', size: 500 })).not.toBeNull()
    expect(validateDocumentFile({ name: 'empty.pdf', type: 'application/pdf', size: 0 })).not.toBeNull()
    expect(validateDocumentFile({ name: 'huge.pdf', type: 'application/pdf', size: MAX_DOCUMENT_BYTES + 1 })).not.toBeNull()
  })
})
