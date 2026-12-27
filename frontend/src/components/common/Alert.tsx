import { cn } from '@/lib/utils'

export function Alert({
  tone = 'error',
  children,
}: {
  tone?: 'error' | 'info'
  children: string
}) {
  return (
    <div
      role="alert"
      className={cn(
        'rounded-md border px-3 py-2 text-sm',
        tone === 'error' ? 'border-red-200 bg-red-50 text-red-800' : 'border-blue-200 bg-blue-50 text-blue-900',
      )}
    >
      {children}
    </div>
  )
}
