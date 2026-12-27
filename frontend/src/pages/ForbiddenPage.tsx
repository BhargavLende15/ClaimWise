import { Link } from 'react-router-dom'
import { ShieldAlert } from 'lucide-react'
import { Button } from '@/components/ui/button'

export function ForbiddenPage() {
  return (
    <div className="mx-auto flex max-w-lg flex-col items-start gap-4 rounded-xl border border-slate-200 bg-white p-8">
      <ShieldAlert className="h-8 w-8 text-navy-800" aria-hidden="true" />
      <div>
        <h1 className="text-xl font-semibold text-slate-900">You do not have access to this page</h1>
        <p className="mt-2 text-sm text-slate-600">
          This area is limited to a different role. The API enforces the same restriction.
        </p>
      </div>
      <Button asChild>
        <Link to="/app">Back to dashboard</Link>
      </Button>
    </div>
  )
}
