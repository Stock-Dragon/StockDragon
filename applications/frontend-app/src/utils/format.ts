const dateTimeFormat = new Intl.DateTimeFormat('en-GB', { dateStyle: 'medium', timeStyle: 'medium' })
const shortDateTimeFormat = new Intl.DateTimeFormat('en-GB', {
  day: 'numeric',
  month: 'short',
  hour: '2-digit',
  minute: '2-digit',
  second: '2-digit',
})
const quantityFormat = new Intl.NumberFormat('en-US', { maximumFractionDigits: 6 })
const countFormat = new Intl.NumberFormat('en-US')
const relativeFormat = new Intl.RelativeTimeFormat('en', { numeric: 'auto' })

/**
 * Parses a backend timestamp. The API sends `LocalDateTime` (no zone, up to nanoseconds),
 * which is interpreted as local time; the fraction is cut to milliseconds for the Date parser.
 */
export function parseTimestamp(value: string | null | undefined): Date | null {
  if (!value) return null
  const date = new Date(value.replace(/(\.\d{3})\d+/, '$1'))
  return Number.isNaN(date.getTime()) ? null : date
}

export function formatDateTime(value: string | null | undefined): string {
  const date = parseTimestamp(value)
  return date ? dateTimeFormat.format(date) : '—'
}

/** Compact form for tables: "30 Nov, 22:10:04". */
export function formatShortDateTime(value: string | null | undefined): string {
  const date = parseTimestamp(value)
  return date ? shortDateTimeFormat.format(date) : '—'
}

/** "5 minutes ago", "yesterday"… */
export function formatRelative(value: string | null | undefined): string {
  const date = parseTimestamp(value)
  if (!date) return '—'
  const seconds = Math.round((date.getTime() - Date.now()) / 1000)
  const units: Array<[Intl.RelativeTimeFormatUnit, number]> = [
    ['day', 86_400],
    ['hour', 3_600],
    ['minute', 60],
  ]
  for (const [unit, size] of units) {
    if (Math.abs(seconds) >= size) return relativeFormat.format(Math.round(seconds / size), unit)
  }
  return 'just now'
}

/** Duration between two timestamps; a missing end means "until now" (still running). */
export function formatDuration(start: string | null | undefined, end?: string | null): string {
  const from = parseTimestamp(start)
  if (!from) return '—'
  const to = parseTimestamp(end) ?? new Date()
  const total = Math.max(0, Math.round((to.getTime() - from.getTime()) / 1000))
  if (total < 1) return '<1s'
  const hours = Math.floor(total / 3600)
  const minutes = Math.floor((total % 3600) / 60)
  const seconds = total % 60
  if (hours > 0) return `${hours}h ${String(minutes).padStart(2, '0')}m`
  if (minutes > 0) return `${minutes}m ${String(seconds).padStart(2, '0')}s`
  return `${seconds}s`
}

export function formatQuantity(value: number | string): string {
  return quantityFormat.format(Number(value))
}

export function formatCount(value: number): string {
  return countFormat.format(value)
}
