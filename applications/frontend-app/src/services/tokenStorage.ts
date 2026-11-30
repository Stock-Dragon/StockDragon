const STORAGE_KEY = 'stockdragon.token'
/** Key used by earlier versions (token + email object); removed on first read. */
const LEGACY_KEY = 'stockdragon.session'

// Storage can throw (private mode, blocked site data) — fail soft, the user just logs in again.
export const tokenStorage = {
  read(): string | null {
    try {
      localStorage.removeItem(LEGACY_KEY)
      return localStorage.getItem(STORAGE_KEY)
    } catch {
      return null
    }
  },
  write(token: string): void {
    try {
      localStorage.setItem(STORAGE_KEY, token)
    } catch {
      /* ignore */
    }
  },
  clear(): void {
    try {
      localStorage.removeItem(STORAGE_KEY)
    } catch {
      /* ignore */
    }
  },
}
