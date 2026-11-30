import { formatCount } from '@/utils/format'

interface ProgressBarProps {
  done: number | null
  total: number | null
}

/** Neon progress bar; without a known total it shows an indeterminate shimmer. */
export function ProgressBar({ done, total }: ProgressBarProps) {
  const known = total !== null && total > 0 && done !== null
  const percent = known ? Math.min(100, Math.round((done / total) * 100)) : null

  return (
    <div className="flex flex-col gap-1.5">
      <div
        className="relative h-2 overflow-hidden rounded-full bg-surface ring-1 ring-line ring-inset"
        role="progressbar"
        aria-valuemin={0}
        aria-valuemax={100}
        aria-valuenow={percent ?? undefined}
      >
        {percent !== null ? (
          <div
            className="bg-gradient-energy h-full rounded-full shadow-glow-cyan transition-[width] duration-500 ease-snappy"
            style={{ width: `${percent}%` }}
          />
        ) : (
          <div className="bg-gradient-energy absolute inset-y-0 w-1/3 animate-indeterminate rounded-full" />
        )}
      </div>
      <div className="flex justify-between text-[0.75rem] text-silver tabular-nums">
        <span>{known ? `${formatCount(done)} / ${formatCount(total)}` : 'Preparing…'}</span>
        {percent !== null && <span className="font-semibold text-ice tabular-nums">{percent}%</span>}
      </div>
    </div>
  )
}
