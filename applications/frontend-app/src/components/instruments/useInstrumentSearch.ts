import { useCallback, useEffect, useState } from 'react'
import type { PageResponse } from '@/services/httpClient'
import { instrumentService, type FinancialInstrument } from '@/services/instrumentService'

const DEBOUNCE_MS = 300

interface SearchResult {
  /** Identifies the request this result belongs to. */
  key: string
  data: PageResponse<FinancialInstrument> | null
  error: string | null
}

/**
 * Searches the instrument catalogue. The text query is debounced, so typing doesn't send a
 * request per keystroke; responses of outdated requests are ignored. The previous page stays
 * visible while the next one loads.
 */
export function useInstrumentSearch(query: string, page: number, size: number) {
  const [debouncedQuery, setDebouncedQuery] = useState(query.trim())
  const [reloadKey, setReloadKey] = useState(0)
  const [result, setResult] = useState<SearchResult>({ key: '', data: null, error: null })

  useEffect(() => {
    const timer = setTimeout(() => setDebouncedQuery(query.trim()), DEBOUNCE_MS)
    return () => clearTimeout(timer)
  }, [query])

  const requestKey = `${debouncedQuery}|${page}|${size}|${reloadKey}`

  useEffect(() => {
    let ignore = false
    instrumentService
      .search({ query: debouncedQuery || undefined, page, size })
      .then((data) => !ignore && setResult({ key: requestKey, data, error: null }))
      .catch((error: Error) => !ignore && setResult((previous) => ({ ...previous, key: requestKey, error: error.message })))
    return () => {
      ignore = true
    }
  }, [debouncedQuery, page, size, requestKey])

  const reload = useCallback(() => setReloadKey((key) => key + 1), [])

  return {
    data: result.data,
    error: result.error,
    loading: result.key !== requestKey,
    debouncedQuery,
    reload,
  }
}
