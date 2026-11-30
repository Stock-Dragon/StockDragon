import { useCallback, useEffect, useState } from 'react'
import { isExecutionActive, taskService, type Task, type TaskExecution, type TaskExecutionDetails } from '@/services/taskService'

/** Faster refresh while something runs, slow background refresh otherwise. */
const ACTIVE_POLL_MS = 2_000
const IDLE_POLL_MS = 15_000
const DETAILS_POLL_MS = 1_500
const HISTORY_LIMIT = 20

/** All tasks with their last execution, refreshed periodically. */
export function useTasks() {
  const [tasks, setTasks] = useState<Task[] | null>(null)
  const [error, setError] = useState<string | null>(null)

  const reload = useCallback(async () => {
    try {
      const data = await taskService.list()
      setTasks(data)
      setError(null)
    } catch (e) {
      setError((e as Error).message)
    }
  }, [])

  const anyActive = tasks?.some((task) => task.lastExecution && isExecutionActive(task.lastExecution.status)) ?? false

  useEffect(() => {
    let ignore = false
    const load = () =>
      taskService
        .list()
        .then((data) => {
          if (ignore) return
          setTasks(data)
          setError(null)
        })
        .catch((e: Error) => !ignore && setError(e.message))
    void load()
    const timer = setInterval(load, anyActive ? ACTIVE_POLL_MS : IDLE_POLL_MS)
    return () => {
      ignore = true
      clearInterval(timer)
    }
  }, [anyActive])

  return { tasks, error, reload, anyActive }
}

/** Recent executions of one task. Reloads whenever `refreshKey` changes (e.g. last run progressed). */
export function useTaskExecutions(taskKey: string | null, refreshKey: string) {
  const [result, setResult] = useState<{ taskKey: string; executions: TaskExecution[] | null; error: string | null }>({
    taskKey: '',
    executions: null,
    error: null,
  })

  useEffect(() => {
    if (!taskKey) return
    let ignore = false
    taskService
      .executions(taskKey, HISTORY_LIMIT)
      .then((executions) => !ignore && setResult({ taskKey, executions, error: null }))
      .catch((e: Error) => !ignore && setResult((previous) => ({ ...previous, taskKey, error: e.message })))
    return () => {
      ignore = true
    }
  }, [taskKey, refreshKey])

  // Don't show the history of a previously selected task while the new one loads.
  const current = result.taskKey === taskKey
  return { executions: current ? result.executions : null, error: current ? result.error : null }
}

/** Details (with log) of one execution, polled while it is still active. */
export function useExecutionDetails(executionId: string | null, refreshKey: number) {
  const [details, setDetails] = useState<TaskExecutionDetails | null>(null)
  const [error, setError] = useState<string | null>(null)

  useEffect(() => {
    if (!executionId) return
    let ignore = false
    let timer: ReturnType<typeof setTimeout> | undefined

    const load = async () => {
      try {
        const data = await taskService.execution(executionId)
        if (ignore) return
        setDetails(data)
        setError(null)
        if (isExecutionActive(data.execution.status)) timer = setTimeout(load, DETAILS_POLL_MS)
      } catch (e) {
        if (!ignore) setError((e as Error).message)
      }
    }

    void load()
    return () => {
      ignore = true
      clearTimeout(timer)
    }
  }, [executionId, refreshKey])

  // Don't show details of a previously selected execution while the new one loads.
  const current = details?.execution.executionId === executionId ? details : null
  return { details: current, error }
}
