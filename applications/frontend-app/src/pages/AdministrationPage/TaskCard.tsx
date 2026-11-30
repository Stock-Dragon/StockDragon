import { Ban, Play, Workflow } from 'lucide-react'
import { Alert } from '@/components/common/Alert'
import { Button } from '@/components/common/Button'
import { Card } from '@/components/common/Card'
import { ProgressBar } from '@/components/common/ProgressBar'
import { StatusBadge } from '@/components/common/StatusBadge'
import { Tag } from '@/components/common/Tag'
import { isExecutionActive, type Task } from '@/services/taskService'
import { cn } from '@/utils/cn'
import { formatDateTime, formatDuration, formatRelative } from '@/utils/format'
import { TASK_STATUS } from './taskStatus'

interface TaskCardProps {
  task: Task
  selected: boolean
  busy: boolean
  onSelect: () => void
  onRun: () => void
  onCancel: (executionId: string) => void
}

export function TaskCard({ task, selected, busy, onSelect, onRun, onCancel }: TaskCardProps) {
  const last = task.lastExecution
  const active = last !== null && isExecutionActive(last.status)
  const status = last ? TASK_STATUS[last.status] : null

  return (
    <Card
      className={cn(
        'flex cursor-pointer flex-col gap-4',
        selected && 'border-purple/60 shadow-[0_0_0_1px_rgb(176_38_255/35%),0_0_30px_rgb(176_38_255/20%)]',
      )}
      onClick={onSelect}
      onKeyDown={(event) => event.key === 'Enter' && event.target === event.currentTarget && onSelect()}
      tabIndex={0}
      aria-pressed={selected}
    >
      <div className="flex items-start justify-between gap-3">
        <div className="flex min-w-0 items-start gap-3">
          <span className="grid size-11 flex-none place-items-center rounded-control bg-blue/12 text-blue ring-1 ring-blue/40 ring-inset">
            <Workflow size={20} />
          </span>
          <div className="min-w-0">
            <h3 className="text-base">{task.name}</h3>
            <Tag className="mt-1 font-mono">{task.key}</Tag>
          </div>
        </div>
        {!task.available ? (
          <StatusBadge tone="neutral" label="Unavailable" />
        ) : status ? (
          <StatusBadge tone={status.tone} label={status.label} pulse={status.pulse} />
        ) : (
          <StatusBadge tone="neutral" label="Never run" />
        )}
      </div>

      {task.description && <p className="text-[0.9rem] text-silver">{task.description}</p>}

      {active && (
        <div className="flex flex-col gap-2">
          <ProgressBar done={last.progressDone} total={last.progressTotal} />
          {last.cancellationRequested && <p className="text-[0.8rem] text-warning">Cancellation requested — stopping…</p>}
        </div>
      )}

      {last && (
        <dl className="grid grid-cols-3 gap-3 border-t border-line pt-3.5">
          <Meta label="Last run" value={formatRelative(last.createdAt)} title={formatDateTime(last.createdAt)} />
          <Meta label="Duration" value={last.startedAt ? formatDuration(last.startedAt, last.finishedAt) : '—'} />
          <Meta label="Started by" value={last.triggeredBy ?? '—'} title={last.triggeredBy ?? undefined} />
        </dl>
      )}

      {last?.status === 'FAILED' && last.errorMessage && <Alert>{last.errorMessage}</Alert>}
      {!task.available && (
        <Alert tone="info">This task is no longer provided by the backend and cannot be started.</Alert>
      )}

      {/* Buttons don't select the card */}
      <div className="mt-auto flex flex-wrap gap-2.5" onClick={(event) => event.stopPropagation()}>
        <Button size="sm" onClick={onRun} disabled={!task.available || active || busy}>
          <Play size={14} />
          {active ? 'Running' : 'Run now'}
        </Button>
        {active && (
          <Button
            size="sm"
            variant="danger"
            onClick={() => onCancel(last.executionId)}
            disabled={last.cancellationRequested || busy}
          >
            <Ban size={14} />
            Cancel
          </Button>
        )}
      </div>
    </Card>
  )
}

function Meta({ label, value, title }: { label: string; value: string; title?: string }) {
  return (
    <div className="min-w-0">
      <dt className="label-caps">{label}</dt>
      <dd className="truncate text-[0.85rem]" title={title}>
        {value}
      </dd>
    </div>
  )
}
