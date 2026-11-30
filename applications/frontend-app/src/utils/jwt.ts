/** Decodes the (unverified) payload of a JWT. Returns null when the token is malformed. */
export function decodeJwtPayload(token: string): Record<string, unknown> | null {
  try {
    const payload = token.split('.')[1]
    const binary = atob(payload.replace(/-/g, '+').replace(/_/g, '/'))
    const bytes = Uint8Array.from(binary, (char) => char.charCodeAt(0))
    const json: unknown = JSON.parse(new TextDecoder().decode(bytes))
    return json !== null && typeof json === 'object' ? (json as Record<string, unknown>) : null
  } catch {
    return null
  }
}

/** Returns the token expiry as a timestamp in ms, or null when the token can't be decoded. */
export function getJwtExpiry(token: string): number | null {
  const exp = decodeJwtPayload(token)?.exp
  return typeof exp === 'number' ? exp * 1000 : null
}

export function isJwtExpired(token: string): boolean {
  const expiry = getJwtExpiry(token)
  return expiry === null || expiry <= Date.now()
}
