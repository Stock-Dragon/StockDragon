import type { ReactNode } from 'react'
import type { LucideIcon } from 'lucide-react'
import { Card } from '@/components/common/Card'

interface EmptyStateProps {
  icon: LucideIcon
  title: string
  description: ReactNode
  /** Buttons or badges shown under the description. */
  children?: ReactNode
}

/** Centered "nothing here" panel with an icon, used for empty lists and unfinished sections. */
export function EmptyState({ icon: Icon, title, description, children }: EmptyStateProps) {
  return (
    <Card className="flex min-h-72 flex-col items-center justify-center gap-4 border-dashed text-center">
      <span className="grid size-16 place-items-center rounded-card bg-violet/12 text-purple ring-1 shadow-glow-purple ring-purple/40 ring-inset">
        <Icon size={30} />
      </span>
      <h2 className="text-lg">{title}</h2>
      <p className="max-w-md text-silver">{description}</p>
      {children}
    </Card>
  )
}
