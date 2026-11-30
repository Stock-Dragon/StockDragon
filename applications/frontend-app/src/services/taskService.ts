import { request } from '@/services/httpClient'

export type TaskExecutionStatus = 'PENDING' | 'RUNNING' | 'SUCCEEDED' | 'FAILED' | 'CANCELLED' | 'INTERRUPTED'

/** Mirrors the backend `TaskExecutionResponse`. Timestamps are server-local `LocalDateTime`. */
export interface TaskExecution {
  executionId: string
  taskKey: string
  status: TaskExecutionStatus
  /** Email of the user who started the run (null if the user was deleted). */
  triggeredBy: string | null
  createdAt: string
  startedAt: string | null
  finishedAt: string | null
  progressDone: number | null
  progressTotal: number | null
  cancellationRequested: boolean
  errorMessage: string | null
}

/** Mirrors the backend `TaskResponse`. */
export interface Task {
  key: string
  name: string
  description: string | null
  /** False when the task is in the database but no handler exists for it anymore. */
  available: boolean
  lastExecution: TaskExecution | null
}

/** Mirrors the backend `TaskExecutionDetailsResponse`. */
export interface TaskExecutionDetails {
  execution: TaskExecution
  /** Lines in the form "[HH:mm:ss] message". */
  log: string | null
}

export function isExecutionActive(status: TaskExecutionStatus): boolean {
  return status === 'PENDING' || status === 'RUNNING'
}

export const taskService = {
  list: () => request<Task[]>('/tasks'),
  executions: (key: string, limit = 20) =>
    request<TaskExecution[]>(`/tasks/${encodeURIComponent(key)}/executions`, { query: { limit } }),
  start: (key: string) => request<TaskExecutionDetails>(`/tasks/${encodeURIComponent(key)}/executions`, { method: 'POST' }),
  execution: (id: string) => request<TaskExecutionDetails>(`/task-executions/${encodeURIComponent(id)}`),
  cancel: (id: string) => request<TaskExecutionDetails>(`/task-executions/${encodeURIComponent(id)}/cancel`, { method: 'POST' }),
}
