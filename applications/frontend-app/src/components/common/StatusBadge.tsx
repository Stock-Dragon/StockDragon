import { cn } from '@/utils/cn'

export type BadgeTone = 'positive' | 'warning' | 'negative' | 'info' | 'neutral'

// Full class names (not built dynamically) so Tailwind can detect them.
const TONES: Record<BadgeTone, { badge: string; dot: string }> = {
  positive: { badge: 'border-positive/45 bg-positive/10 text-positive', dot: 'bg-positive shadow-[0_0_10px_var(--color-positive)]' },
  warning: { badge: 'border-warning/45 bg-warning/10 text-warning', dot: 'bg-warning shadow-[0_0_10px_var(--color-warning)]' },
  negative: { badge: 'border-negative/45 bg-negative/10 text-negative', dot: 'bg-negative shadow-[0_0_10px_var(--color-negative)]' },
  info: { badge: 'border-cyan/45 bg-cyan/10 text-cyan', dot: 'bg-cyan shadow-[0_0_10px_var(--color-cyan)]' },
  neutral: { badge: 'border-line-strong bg-silver/8 text-silver', dot: 'bg-silver' },
}

interface StatusBadgeProps {
  tone: BadgeTone
  label: string
  /** Animated ping around the dot — use for "live" states (running, operational). */
  pulse?: boolean
}

export function StatusBadge({ tone, label, pulse = false }: StatusBadgeProps) {
  const colors = TONES[tone]

  return (
    <span
      className={cn(
        'inline-flex flex-none items-center gap-2 rounded-full border py-1 pr-3 pl-2.5 text-[0.7rem] font-semibold tracking-widest whitespace-nowrap uppercase',
        colors.badge,
      )}
    >
      <span className={cn('relative size-2 rounded-full', colors.dot)}>
        {pulse && <span className={cn('absolute inset-0 animate-ping rounded-full', colors.dot)} />}
      </span>
      {label}
    </span>
  )
}
