import type { ButtonHTMLAttributes } from 'react'
import { cn } from '@/utils/cn'

interface IconButtonProps extends ButtonHTMLAttributes<HTMLButtonElement> {
  /** Accessible name — icon buttons have no visible text. */
  label: string
  tone?: 'neutral' | 'positive' | 'negative'
}

const tones = {
  neutral: 'hover:border-cyan hover:text-cyan hover:shadow-glow-cyan',
  positive: 'hover:border-positive hover:text-positive hover:shadow-[0_0_18px_rgb(0_255_156/25%)]',
  negative: 'hover:border-negative hover:text-negative hover:shadow-[0_0_18px_rgb(255_51_102/25%)]',
}

/** Small square button holding a single icon (row actions, toolbars). */
export function IconButton({ label, tone = 'neutral', className, type = 'button', children, ...rest }: IconButtonProps) {
  return (
    <button
      type={type}
      aria-label={label}
      title={label}
      className={cn(
        'grid size-9 flex-none cursor-pointer place-items-center rounded-control border border-line-strong text-silver',
        'transition duration-300 disabled:pointer-events-none disabled:opacity-40',
        tones[tone],
        className,
      )}
      {...rest}
    >
      {children}
    </button>
  )
}
