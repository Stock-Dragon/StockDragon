import type { BadgeTone } from '@/components/common/StatusBadge'
import type { TaskExecutionStatus } from '@/services/taskService'

/** How each execution status is presented in the UI. */
export const TASK_STATUS: Record<TaskExecutionStatus, { label: string; tone: BadgeTone; pulse: boolean }> = {
  PENDING: { label: 'Pending', tone: 'info', pulse: true },
  RUNNING: { label: 'Running', tone: 'info', pulse: true },
  SUCCEEDED: { label: 'Succeeded', tone: 'positive', pulse: false },
  FAILED: { label: 'Failed', tone: 'negative', pulse: false },
  CANCELLED: { label: 'Cancelled', tone: 'warning', pulse: false },
  // The server restarted while the task was running.
  INTERRUPTED: { label: 'Interrupted', tone: 'warning', pulse: false },
}
