import type { LucideIcon } from 'lucide-react'
import { Card } from '@/components/common/Card'

export type StatTone = 'cyan' | 'blue' | 'purple' | 'red'

// Full class names (not built dynamically) so Tailwind can detect them.
const TONES: Record<StatTone, string> = {
  cyan: 'bg-cyan/12 text-cyan ring-cyan/40 shadow-cyan/25',
  blue: 'bg-blue/12 text-blue ring-blue/40 shadow-blue/25',
  purple: 'bg-purple/12 text-purple ring-purple/40 shadow-purple/25',
  red: 'bg-negative/12 text-negative ring-negative/40 shadow-negative/25',
}

interface StatTileProps {
  icon: LucideIcon
  label: string
  value: string
  tone: StatTone
}

/** Small KPI card: glowing icon + big value + caption. */
export function StatTile({ icon: Icon, label, value, tone }: StatTileProps) {
  return (
    <Card className="flex items-center gap-4 px-5 py-4.5">
      <span className={`grid size-11 flex-none place-items-center rounded-control ring-1 shadow-[0_0_18px] ring-inset ${TONES[tone]}`}>
        <Icon size={20} />
      </span>
      <div className="min-w-0">
        <span className="block truncate text-2xl font-bold tabular-nums">{value}</span>
        <span className="label-caps block">{label}</span>
      </div>
    </Card>
  )
}
