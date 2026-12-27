import type { ReactNode } from 'react'
import { Card, CardContent } from '@/components/ui/card'
import { cn } from '@/lib/utils'

export function StatCard({
  label,
  value,
  hint,
  icon,
  tone = 'default',
}: {
  label: string
  value: string | number
  hint?: string
  icon?: ReactNode
  tone?: 'default' | 'blue' | 'amber' | 'emerald' | 'purple'
}) {
  const accent =
    tone === 'blue'
      ? 'bg-blue-50 text-blue-700'
      : tone === 'amber'
        ? 'bg-amber-50 text-amber-700'
        : tone === 'emerald'
          ? 'bg-emerald-50 text-emerald-700'
          : tone === 'purple'
            ? 'bg-purple-50 text-purple-700'
            : 'bg-slate-100 text-slate-700'

  return (
    <Card>
      <CardContent className="flex items-start justify-between gap-3 p-5">
        <div className="space-y-1">
          <p className="text-xs font-medium uppercase tracking-wide text-slate-500">{label}</p>
          <p className="text-2xl font-semibold text-slate-900">{value}</p>
          {hint ? <p className="text-xs text-slate-500">{hint}</p> : null}
        </div>
        {icon ? (
          <span className={cn('flex h-10 w-10 shrink-0 items-center justify-center rounded-lg', accent)}>
            {icon}
          </span>
        ) : null}
      </CardContent>
    </Card>
  )
}
