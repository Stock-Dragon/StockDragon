import type { ReactNode } from 'react'
import { CircleAlert, CircleCheck, Info } from 'lucide-react'
import { cn } from '@/utils/cn'

interface AlertProps {
  tone?: 'error' | 'success' | 'info'
  children: ReactNode
  /** Optional action rendered on the right (e.g. a retry button). */
  action?: ReactNode
  className?: string
}

const TONES = {
  error: { box: 'border-negative/45 bg-negative/10 text-negative', icon: CircleAlert },
  success: { box: 'border-positive/45 bg-positive/10 text-positive', icon: CircleCheck },
  info: { box: 'border-cyan/40 bg-cyan/8 text-cyan', icon: Info },
}

export function Alert({ tone = 'error', children, action, className }: AlertProps) {
  const { box, icon: Icon } = TONES[tone]

  return (
    <div
      role={tone === 'error' ? 'alert' : 'status'}
      className={cn('flex items-start gap-3 rounded-control border px-3.5 py-2.5 text-[0.9rem]', box, className)}
    >
      <Icon size={18} className="mt-0.5 flex-none" />
      <div className="min-w-0 flex-1 break-words">{children}</div>
      {action}
    </div>
  )
}
