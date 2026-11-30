import { createContext } from 'react'
import type { Credentials } from '@/services/authService'

export type UserRole = 'USER' | 'ADMIN'

/** Signed-in user, read from the JWT claims (`sub`, `email`, `role`). */
export interface AuthUser {
  id: string
  email: string
  role: UserRole
}

export interface AuthContextValue {
  /** The signed-in user, or null when signed out. */
  user: AuthUser | null
  isAuthenticated: boolean
  isAdmin: boolean
  login: (credentials: Credentials) => Promise<void>
  register: (credentials: Credentials) => Promise<void>
  logout: () => void
}

export const AuthContext = createContext<AuthContextValue | null>(null)
