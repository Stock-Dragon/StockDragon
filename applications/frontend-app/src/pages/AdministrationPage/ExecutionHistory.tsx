import { Alert } from '@/components/common/Alert'
import { Card } from '@/components/common/Card'
import { StatusBadge } from '@/components/common/StatusBadge'
import type { TaskExecution } from '@/services/taskService'
import { cn } from '@/utils/cn'
import { formatCount, formatDateTime, formatDuration, formatShortDateTime } from '@/utils/format'
import { TASK_STATUS } from './taskStatus'

interface ExecutionHistoryProps {
  executions: TaskExecution[] | null
  error: string | null
  selectedId: string | null
  onSelect: (executionId: string) => void
}

export function ExecutionHistory({ executions, error, selectedId, onSelect }: ExecutionHistoryProps) {
  return (
    <Card interactive={false} className="flex min-w-0 flex-col gap-4 p-0">
      <h3 className="px-5 pt-5 text-base">Run history</h3>
      {error && <Alert className="mx-5">{error}</Alert>}
      {executions?.length === 0 && <p className="px-5 pb-5 text-silver">This task has not been run yet.</p>}
      {!executions && !error && <p className="px-5 pb-5 text-silver">Loading…</p>}

      {executions && executions.length > 0 && (
        <div className="overflow-x-auto pb-2">
          <table className="w-full min-w-100 text-left text-[0.85rem]">
            <thead>
              <tr className="border-b border-line">
                {['Status', 'Started', 'Duration', 'Progress'].map((column) => (
                  <th key={column} className="label-caps px-3.5 py-2.5 font-semibold first:pl-5 last:pr-5">
                    {column}
                  </th>
                ))}
              </tr>
            </thead>
            <tbody>
              {executions.map((execution) => {
                const status = TASK_STATUS[execution.status]
                const selected = execution.executionId === selectedId
                return (
                  <tr
                    key={execution.executionId}
                    onClick={() => onSelect(execution.executionId)}
                    onKeyDown={(event) => event.key === 'Enter' && onSelect(execution.executionId)}
                    tabIndex={0}
                    aria-selected={selected}
                    className={cn(
                      'cursor-pointer border-b border-line/60 transition-colors last:border-b-0',
                      selected ? 'bg-purple/14' : 'hover:bg-violet/8',
                    )}
                  >
                    <td className="px-3.5 py-3 first:pl-5 last:pr-5">
                      <StatusBadge tone={status.tone} label={status.label} pulse={status.pulse} />
                    </td>
                    <td className="px-3.5 py-3 first:pl-5 last:pr-5 whitespace-nowrap" title={formatDateTime(execution.startedAt ?? execution.createdAt)}>
                      {formatShortDateTime(execution.startedAt ?? execution.createdAt)}
                    </td>
                    <td className="px-3.5 py-3 first:pl-5 last:pr-5 whitespace-nowrap">
                      {execution.startedAt ? formatDuration(execution.startedAt, execution.finishedAt) : '—'}
                    </td>
                    <td className="px-3.5 py-3 first:pl-5 last:pr-5 whitespace-nowrap">
                      {execution.progressTotal !== null && execution.progressDone !== null
                        ? `${formatCount(execution.progressDone)} / ${formatCount(execution.progressTotal)}`
                        : '—'}
                    </td>
                  </tr>
                )
              })}
            </tbody>
          </table>
        </div>
      )}
    </Card>
  )
}
