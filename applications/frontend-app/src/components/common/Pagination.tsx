import { ChevronLeft, ChevronRight } from 'lucide-react'
import { IconButton } from '@/components/common/IconButton'
import { formatCount } from '@/utils/format'

interface PaginationProps {
  /** Zero-based page index (as in the backend). */
  page: number
  totalPages: number
  onChange: (page: number) => void
  disabled?: boolean
}

export function Pagination({ page, totalPages, onChange, disabled = false }: PaginationProps) {
  if (totalPages <= 1) return null

  return (
    <nav className="flex items-center justify-center gap-3" aria-label="Pagination">
      <IconButton label="Previous page" disabled={disabled || page === 0} onClick={() => onChange(page - 1)}>
        <ChevronLeft size={18} />
      </IconButton>
      <span className="text-[0.85rem] text-silver">
        Page <b className="font-semibold text-ice tabular-nums">{formatCount(page + 1)}</b> of {formatCount(totalPages)}
      </span>
      <IconButton
        label="Next page"
        disabled={disabled || page >= totalPages - 1}
        onClick={() => onChange(page + 1)}
      >
        <ChevronRight size={18} />
      </IconButton>
    </nav>
  )
}
