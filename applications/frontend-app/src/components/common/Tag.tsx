import type { ReactNode } from 'react'
import { cn } from '@/utils/cn'

/** Small neutral pill for metadata (market, currency, type…). */
export function Tag({ children, className }: { children: ReactNode; className?: string }) {
  return (
    <span
      className={cn(
        'inline-flex items-center gap-1 rounded-md border border-line-strong bg-surface/60 px-2 py-0.5 text-[0.72rem] font-medium whitespace-nowrap text-silver',
        className,
      )}
    >
      {children}
    </span>
  )
}
