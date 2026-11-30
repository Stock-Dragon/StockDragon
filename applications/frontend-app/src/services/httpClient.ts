import { tokenStorage } from '@/services/tokenStorage'

const API_BASE = '/api/v1'

export class ApiError extends Error {
  readonly status: number

  constructor(status: number, message: string) {
    super(message)
    this.name = 'ApiError'
    this.status = status
  }
}

/** Called when an authenticated request is rejected with 401 (expired / invalid token). */
let onUnauthorized: (() => void) | null = null
export function setUnauthorizedHandler(handler: (() => void) | null) {
  onUnauthorized = handler
}

/** Paged list returned by the backend (Spring `Page` mapped to a record). */
export interface PageResponse<T> {
  content: T[]
  page: number
  size: number
  totalElements: number
  totalPages: number
}

interface RequestOptions {
  method?: 'GET' | 'POST' | 'PUT' | 'PATCH' | 'DELETE'
  body?: unknown
  /** Query string parameters; undefined and empty values are skipped. */
  query?: Record<string, string | number | undefined>
}

function buildUrl(path: string, query: RequestOptions['query']): string {
  const params = new URLSearchParams()
  for (const [key, value] of Object.entries(query ?? {})) {
    if (value !== undefined && value !== '') params.append(key, String(value))
  }
  const search = params.toString()
  return `${API_BASE}${path}${search ? `?${search}` : ''}`
}

export async function request<T>(path: string, { method = 'GET', body, query }: RequestOptions = {}): Promise<T> {
  const token = tokenStorage.read()

  let response: Response
  try {
    response = await fetch(buildUrl(path, query), {
      method,
      headers: {
        ...(body !== undefined && { 'Content-Type': 'application/json' }),
        ...(token && { Authorization: `Bearer ${token}` }),
      },
      body: body !== undefined ? JSON.stringify(body) : undefined,
    })
  } catch {
    throw new ApiError(0, 'Cannot reach the server. Please try again later.')
  }

  if (!response.ok) {
    // A 401 on a request that carried a token means the session is no longer valid.
    if (response.status === 401 && token) onUnauthorized?.()
    throw new ApiError(response.status, await readErrorMessage(response))
  }

  return (response.status === 204 ? undefined : await response.json()) as T
}

/** Backend errors look like { "error": "message" }; anything else gets a generic text. */
async function readErrorMessage(response: Response): Promise<string> {
  try {
    const data = (await response.json()) as { error?: string }
    if (typeof data.error === 'string' && data.error.length < 200) return data.error
  } catch {
    /* body is not JSON */
  }
  return response.status >= 500 ? 'Server error. Please try again later.' : 'Request failed. Check your data and try again.'
}
