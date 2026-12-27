import axios from 'axios'
import type { ApiErrorBody } from '@/types/auth'

export interface ParsedApiError {
  message: string
  fields: Record<string, string>
}

export function readApiError(error: unknown): ParsedApiError {
  if (!axios.isAxiosError(error)) {
    return { message: 'Something went wrong. Try again.', fields: {} }
  }
  if (!error.response) {
    return { message: 'ClaimWise API is unavailable.', fields: {} }
  }
  const data = error.response.data as ApiErrorBody | undefined
  const fields: Record<string, string> = {}
  for (const fieldError of data?.fieldErrors ?? []) {
    const name = fieldError.field.split('.').at(-1) ?? fieldError.field
    fields[name] = fieldError.message
  }
  return {
    message: data?.message || 'Request failed.',
    fields,
  }
}
