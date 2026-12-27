export const MAX_DOCUMENT_BYTES = 10 * 1024 * 1024

export const ALLOWED_EXTENSIONS = ['.pdf', '.jpg', '.jpeg', '.png']

export const ALLOWED_MIME_TYPES = ['application/pdf', 'image/jpeg', 'image/png']

export function validateDocumentFile(file: { name: string; type: string; size: number }): string | null {
  if (file.size <= 0) {
    return 'Selected file is empty.'
  }
  if (file.size > MAX_DOCUMENT_BYTES) {
    return 'File exceeds the maximum allowed size of 10 MB.'
  }
  const lower = file.name.toLowerCase()
  const hasAllowedExt = ALLOWED_EXTENSIONS.some((ext) => lower.endsWith(ext))
  const hasAllowedMime = !file.type || ALLOWED_MIME_TYPES.includes(file.type)
  if (!hasAllowedExt || !hasAllowedMime) {
    return 'Only PDF, JPEG, and PNG files are accepted.'
  }
  return null
}
