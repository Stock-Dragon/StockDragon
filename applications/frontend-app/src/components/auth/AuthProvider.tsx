import { useCallback, useEffect, useMemo, useState, type ReactNode } from 'react'
import { authService, type AuthResponse, type Credentials } from '@/services/authService'
import { setUnauthorizedHandler } from '@/services/httpClient'
import { tokenStorage } from '@/services/tokenStorage'
import { decodeJwtPayload, getJwtExpiry, isJwtExpired } from '@/utils/jwt'
import { AuthContext, type AuthContextValue, type AuthUser } from './AuthContext'

interface Session {
  token: string
  user: AuthUser
}

/** Builds a session from a token; null when it is expired or lacks the expected claims. */
function toSession(token: string): Session | null {
  const claims = decodeJwtPayload(token)
  if (!claims || isJwtExpired(token)) return null
  const { sub, email, role } = claims
  if (typeof sub !== 'string' || typeof email !== 'string' || (role !== 'USER' && role !== 'ADMIN')) return null
  return { token, user: { id: sub, email, role } }
}

/** Restores the session from storage, dropping tokens that are expired or in an old format. */
function loadSession(): Session | null {
  const token = tokenStorage.read()
  const session = token ? toSession(token) : null
  if (!session) tokenStorage.clear()
  return session
}

export function AuthProvider({ children }: { children: ReactNode }) {
  const [session, setSession] = useState<Session | null>(loadSession)

  const startSession = useCallback(({ token }: AuthResponse) => {
    const next = toSession(token)
    if (!next) throw new Error('The server returned an invalid session token.')
    tokenStorage.write(token)
    setSession(next)
  }, [])

  const logout = useCallback(() => {
    tokenStorage.clear()
    setSession(null)
  }, [])

  const login = useCallback(async (credentials: Credentials) => startSession(await authService.login(credentials)), [startSession])
  const register = useCallback(async (credentials: Credentials) => startSession(await authService.register(credentials)), [startSession])

  // Sign out automatically when the token expires, and when the API rejects it.
  useEffect(() => {
    setUnauthorizedHandler(logout)
    return () => setUnauthorizedHandler(null)
  }, [logout])

  useEffect(() => {
    if (!session) return
    const expiry = getJwtExpiry(session.token)
    if (expiry === null) return
    const timer = setTimeout(logout, Math.max(expiry - Date.now(), 0))
    return () => clearTimeout(timer)
  }, [session, logout])

  const value = useMemo<AuthContextValue>(
    () => ({
      user: session?.user ?? null,
      isAuthenticated: session !== null,
      isAdmin: session?.user.role === 'ADMIN',
      login,
      register,
      logout,
    }),
    [session, login, register, logout],
  )

  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>
}
