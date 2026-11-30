import { useEffect, useRef } from 'react'
import { Terminal } from 'lucide-react'
import { Alert } from '@/components/common/Alert'
import { Card } from '@/components/common/Card'
import { ProgressBar } from '@/components/common/ProgressBar'
import { StatusBadge } from '@/components/common/StatusBadge'
import { isExecutionActive, type TaskExecutionDetails } from '@/services/taskService'
import { formatDateTime, formatDuration } from '@/utils/format'
import { TASK_STATUS } from './taskStatus'

interface ExecutionDetailsProps {
  details: TaskExecutionDetails | null
  error: string | null
}

export function ExecutionDetails({ details, error }: ExecutionDetailsProps) {
  if (error) return <Alert>{error}</Alert>
  if (!details) {
    return (
      <Card interactive={false} className="flex min-h-60 items-center justify-center text-silver">
        Select a run to see its details and log.
      </Card>
    )
  }

  const { execution, log } = details
  const status = TASK_STATUS[execution.status]
  const active = isExecutionActive(execution.status)

  return (
    <Card interactive={false} className="flex min-w-0 flex-col gap-4">
      <div className="flex flex-wrap items-center justify-between gap-3">
        <div className="min-w-0">
          <h3 className="text-base">Run details</h3>
          <p className="truncate font-mono text-[0.75rem] text-silver" title={execution.executionId}>
            {execution.executionId}
          </p>
        </div>
        <StatusBadge tone={status.tone} label={status.label} pulse={status.pulse} />
      </div>

      <dl className="grid grid-cols-2 gap-x-4 gap-y-3">
        <Field label="Queued" value={formatDateTime(execution.createdAt)} />
        <Field label="Started" value={formatDateTime(execution.startedAt)} />
        <Field label="Finished" value={formatDateTime(execution.finishedAt)} />
        <Field label="Duration" value={execution.startedAt ? formatDuration(execution.startedAt, execution.finishedAt) : '—'} />
        <Field label="Started by" value={execution.triggeredBy ?? '—'} />
        <Field label="Cancel requested" value={execution.cancellationRequested ? 'Yes' : 'No'} />
      </dl>

      {(active || execution.progressTotal !== null) && (
        <ProgressBar done={execution.progressDone} total={execution.progressTotal} />
      )}

      {execution.errorMessage && <Alert>{execution.errorMessage}</Alert>}

      <LogConsole log={log} live={active} />
    </Card>
  )
}

function Field({ label, value }: { label: string; value: string }) {
  return (
    <div className="min-w-0">
      <dt className="label-caps">{label}</dt>
      <dd className="truncate text-[0.85rem]" title={value}>
        {value}
      </dd>
    </div>
  )
}

const LOG_LINE = /^\[(\d{2}:\d{2}:\d{2})\] (.*)$/

/** Terminal-style log view; follows new lines while the user stays at the bottom. */
function LogConsole({ log, live }: { log: string | null; live: boolean }) {
  const ref = useRef<HTMLPreElement>(null)
  const stickToBottom = useRef(true)
  const lines = log ? log.trimEnd().split('\n') : []

  useEffect(() => {
    const element = ref.current
    if (element && stickToBottom.current) element.scrollTop = element.scrollHeight
  }, [log])

  return (
    <div className="flex flex-col gap-2">
      <div className="flex items-center gap-2">
        <Terminal size={15} className="text-cyan" />
        <span className="label-caps">Log</span>
        {live && <span className="ml-auto text-[0.72rem] text-cyan">● live</span>}
      </div>
      <pre
        ref={ref}
        onScroll={(event) => {
          const element = event.currentTarget
          stickToBottom.current = element.scrollHeight - element.scrollTop - element.clientHeight < 24
        }}
        className="max-h-80 min-h-32 overflow-auto rounded-control border border-line bg-void/85 p-3.5 font-mono text-[0.78rem] leading-relaxed whitespace-pre-wrap shadow-[inset_0_0_30px_rgb(123_44_255/8%)]"
      >
        {lines.length === 0 ? (
          <span className="text-silver/70">{live ? 'Waiting for output…' : 'No log output.'}</span>
        ) : (
          lines.map((line, index) => {
            const match = LOG_LINE.exec(line)
            return (
              <div key={index}>
                {match ? (
                  <>
                    <span className="text-cyan/80">[{match[1]}]</span> {match[2]}
                  </>
                ) : (
                  line
                )}
              </div>
            )
          })
        )}
      </pre>
    </div>
  )
}
