/**
 * Exact decimal arithmetic for position quantities.
 * The backend stores NUMERIC(19, 6): up to 13 integer and 6 fraction digits, so values are
 * handled as integer "micro units" (BigInt) to avoid floating point errors when adding.
 */
const SCALE = 6
const FACTOR = 10n ** BigInt(SCALE)
const QUANTITY_PATTERN = /^\d{1,13}(\.\d{1,6})?$/

/** Accepts both "1.5" and "1,5"; returns the canonical "1.5" form. */
export function normalizeQuantity(input: string): string {
  return input.trim().replace(',', '.')
}

/** Returns an error message, or null when the input is a valid positive quantity. */
export function validateQuantity(input: string): string | null {
  const value = normalizeQuantity(input)
  if (value === '') return 'Enter a quantity.'
  if (value.startsWith('-')) return 'Quantity must be greater than zero.'
  if (!QUANTITY_PATTERN.test(value)) return 'Use up to 13 digits and 6 decimal places.'
  if (toMicros(value) === 0n) return 'Quantity must be greater than zero.'
  return null
}

function toMicros(value: number | string): bigint {
  const text = typeof value === 'number' ? value.toFixed(SCALE) : normalizeQuantity(value)
  const [integer, fraction = ''] = text.split('.')
  return BigInt(integer) * FACTOR + BigInt(fraction.padEnd(SCALE, '0').slice(0, SCALE))
}

function fromMicros(micros: bigint): string {
  const integer = micros / FACTOR
  const fraction = (micros % FACTOR).toString().padStart(SCALE, '0').replace(/0+$/, '')
  return fraction ? `${integer}.${fraction}` : integer.toString()
}

export function addQuantities(a: number | string, b: number | string): string {
  return fromMicros(toMicros(a) + toMicros(b))
}
