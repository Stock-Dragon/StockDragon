import { useState } from 'react'
import { Activity, CircleAlert, Clock, RefreshCw, Workflow } from 'lucide-react'
import { Alert } from '@/components/common/Alert'
import { Button } from '@/components/common/Button'
import { EmptyState } from '@/components/common/EmptyState'
import { PageHeader } from '@/components/common/PageHeader'
import { SectionTitle } from '@/components/common/SectionTitle'
import { StatTile } from '@/components/common/StatTile'
import { isExecutionActive, taskService } from '@/services/taskService'
import { formatCount, formatRelative, parseTimestamp } from '@/utils/format'
import { ExecutionDetails } from './ExecutionDetails'
import { ExecutionHistory } from './ExecutionHistory'
import { TaskCard } from './TaskCard'
import { useExecutionDetails, useTaskExecutions, useTasks } from './useTasks'

export function AdministrationPage() {
  const { tasks, error, reload } = useTasks()
  const [selectedKey, setSelectedKey] = useState<string | null>(null)
  const [selectedExecutionId, setSelectedExecutionId] = useState<string | null>(null)
  const [busyKey, setBusyKey] = useState<string | null>(null)
  const [actionError, setActionError] = useState<string | null>(null)
  const [detailsRefresh, setDetailsRefresh] = useState(0)

  // Defaults: first task, and its latest run.
  const selectedTask = tasks?.find((task) => task.key === selectedKey) ?? tasks?.[0] ?? null
  const last = selectedTask?.lastExecution ?? null
  const executionId = selectedExecutionId ?? last?.executionId ?? null

  // Refresh the history whenever the latest run of the selected task changes.
  const historyKey = last ? `${last.executionId}|${last.status}|${last.progressDone}|${last.cancellationRequested}` : 'none'
  const history = useTaskExecutions(selectedTask?.key ?? null, historyKey)
  const details = useExecutionDetails(executionId, detailsRefresh)

  const perform = async (key: string, action: () => Promise<void>) => {
    setBusyKey(key)
    setActionError(null)
    try {
      await action()
      await reload()
      setDetailsRefresh((value) => value + 1)
    } catch (e) {
      setActionError((e as Error).message)
    } finally {
      setBusyKey(null)
    }
  }

  const run = (key: string) =>
    perform(key, async () => {
      const started = await taskService.start(key)
      setSelectedKey(key)
      setSelectedExecutionId(started.execution.executionId)
    })

  const cancel = (key: string, id: string) => perform(key, async () => void (await taskService.cancel(id)))

  const selectTask = (key: string) => {
    if (key === selectedTask?.key) return
    setSelectedKey(key)
    setSelectedExecutionId(null)
  }

  const available = tasks?.filter((task) => task.available).length ?? 0
  const running = tasks?.filter((task) => task.lastExecution && isExecutionActive(task.lastExecution.status)).length ?? 0
  const failing =
    tasks?.filter((task) => task.lastExecution?.status === 'FAILED' || task.lastExecution?.status === 'INTERRUPTED').length ?? 0
  const latestRun = tasks
    ?.map((task) => task.lastExecution?.createdAt)
    .filter((value): value is string => Boolean(value))
    .sort((a, b) => (parseTimestamp(b)?.getTime() ?? 0) - (parseTimestamp(a)?.getTime() ?? 0))[0]

  return (
    <div className="flex flex-col gap-7">
      <PageHeader
        title="Administration"
        subtitle="Background tasks: run them, follow their progress and check the logs."
        actions={
          <Button variant="ghost" onClick={() => void reload()}>
            <RefreshCw size={16} />
            Refresh
          </Button>
        }
      />

      {error && <Alert>{error}</Alert>}
      {actionError && <Alert>{actionError}</Alert>}

      {tasks && (
        <section className="grid grid-cols-[repeat(auto-fit,minmax(220px,1fr))] gap-4" aria-label="Summary">
          <StatTile icon={Workflow} label="Available tasks" value={formatCount(available)} tone="purple" />
          <StatTile icon={Activity} label="Running now" value={formatCount(running)} tone="cyan" />
          <StatTile icon={CircleAlert} label="Failed last run" value={formatCount(failing)} tone="red" />
          <StatTile icon={Clock} label="Last activity" value={latestRun ? formatRelative(latestRun) : '—'} tone="blue" />
        </section>
      )}

      {tasks?.length === 0 && (
        <EmptyState icon={Workflow} title="No tasks registered" description="The backend did not register any background tasks." />
      )}

      {tasks && tasks.length > 0 && (
        <>
          <div className="flex flex-col gap-4">
            <SectionTitle>Tasks</SectionTitle>
            <div className="grid grid-cols-[repeat(auto-fill,minmax(min(380px,100%),1fr))] gap-4.5">
              {tasks.map((task) => (
                <TaskCard
                  key={task.key}
                  task={task}
                  selected={task.key === selectedTask?.key}
                  busy={busyKey === task.key}
                  onSelect={() => selectTask(task.key)}
                  onRun={() => void run(task.key)}
                  onCancel={(id) => void cancel(task.key, id)}
                />
              ))}
            </div>
          </div>

          {selectedTask && (
            <div className="flex flex-col gap-4">
              <SectionTitle>{selectedTask.name}</SectionTitle>
              <div className="grid items-start gap-4.5 desktop:grid-cols-[minmax(0,1.15fr)_minmax(0,1fr)]">
                <ExecutionHistory
                  executions={history.executions}
                  error={history.error}
                  selectedId={executionId}
                  onSelect={setSelectedExecutionId}
                />
                <ExecutionDetails details={details.details} error={details.error} />
              </div>
            </div>
          )}
        </>
      )}
    </div>
  )
}
