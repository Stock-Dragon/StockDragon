import type { LucideIcon } from 'lucide-react'
import { EmptyState } from '@/components/common/EmptyState'

interface PlaceholderCardProps {
  icon: LucideIcon
  title: string
  description: string
}

/** Temporary filler for sections that are not implemented yet. */
export function PlaceholderCard({ icon, title, description }: PlaceholderCardProps) {
  return (
    <EmptyState icon={icon} title={title} description={description}>
      <span className="label-caps rounded-full border border-warning/45 bg-warning/10 px-3 py-1 text-warning">
        Under construction
      </span>
    </EmptyState>
  )
}
