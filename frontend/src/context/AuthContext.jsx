import { useCallback, useEffect, useMemo, useState } from 'react'
import {
  clearStoredSession,
  expireStoredSession,
  readStoredSession,
  SESSION_EXPIRED_EVENT,
  storeSession,
} from '../services/authSession.js'
import { AuthContext, useAuth } from './useAuth.js'

const allowedRoles = new Set(['ADMIN', 'FACULTY', 'STUDENT'])

export function AuthProvider({ children }) {
  const [session, setSession] = useState(readStoredSession)

  const establishSession = useCallback((loginResponse) => {
    const expiresAt = Date.parse(loginResponse?.expiresAt)
    if (
      typeof loginResponse?.accessToken !== 'string' ||
      loginResponse.accessToken.length === 0 ||
      loginResponse.tokenType !== 'Bearer' ||
      !Number.isFinite(expiresAt) ||
      expiresAt <= Date.now() ||
      typeof loginResponse.userId !== 'number' ||
      typeof loginResponse.name !== 'string' ||
      typeof loginResponse.email !== 'string' ||
      !allowedRoles.has(loginResponse.role)
    ) {
      throw new Error('The server returned an invalid login response. Please try again.')
    }

    const nextSession = {
      accessToken: loginResponse.accessToken,
      expiresAt: loginResponse.expiresAt,
      user: {
        userId: loginResponse.userId,
        name: loginResponse.name,
        email: loginResponse.email,
        role: loginResponse.role,
      },
    }
    storeSession(nextSession)
    setSession(nextSession)
  }, [])

  const endSession = useCallback(() => {
    clearStoredSession()
    setSession(null)
  }, [])

  useEffect(() => {
    const handleExpiredSession = () => setSession(null)
    window.addEventListener(SESSION_EXPIRED_EVENT, handleExpiredSession)
    return () => window.removeEventListener(SESSION_EXPIRED_EVENT, handleExpiredSession)
  }, [])

  useEffect(() => {
    if (!session) {
      return undefined
    }
    const delay = Date.parse(session.expiresAt) - Date.now()
    if (delay <= 0) {
      expireStoredSession()
      return undefined
    }
    const timeoutId = window.setTimeout(expireStoredSession, delay)
    return () => window.clearTimeout(timeoutId)
  }, [session])

  const value = useMemo(
    () => ({
      user: session?.user ?? null,
      accessToken: session?.accessToken ?? null,
      isAuthenticated: Boolean(session),
      establishSession,
      endSession,
    }),
    [endSession, establishSession, session],
  )

  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>
}

// oxlint-disable-next-line react/only-export-components
export { useAuth }
