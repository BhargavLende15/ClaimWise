import { Button } from '@/components/ui/button'

export function Pagination({
  page,
  totalPages,
  totalElements,
  label,
  onPageChange,
}: {
  page: number
  totalPages: number
  totalElements: number
  label: string
  onPageChange: (nextPage: number) => void
}) {
  return (
    <div className="flex flex-wrap items-center justify-between gap-2 border-t border-slate-100 px-4 py-3 text-sm text-slate-600">
      <span>
        Page {page + 1} of {Math.max(totalPages, 1)} · {totalElements} {label}
      </span>
      <div className="flex gap-2">
        <Button
          variant="outline"
          size="sm"
          disabled={page === 0}
          onClick={() => onPageChange(page - 1)}
        >
          Previous
        </Button>
        <Button
          variant="outline"
          size="sm"
          disabled={page + 1 >= totalPages}
          onClick={() => onPageChange(page + 1)}
        >
          Next
        </Button>
      </div>
    </div>
  )
}
