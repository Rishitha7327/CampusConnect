const SESSION_KEY = 'campusconnect.session'
export const SESSION_EXPIRED_EVENT = 'campusconnect:session-expired'

const allowedRoles = new Set(['ADMIN', 'FACULTY', 'STUDENT'])

export function readStoredSession() {
  if (typeof window === 'undefined') {
    return null
  }

  const serializedSession = window.sessionStorage.getItem(SESSION_KEY)
  if (!serializedSession) {
    return null
  }

  let session
  try {
    session = JSON.parse(serializedSession)
  } catch (error) {
    if (!(error instanceof SyntaxError)) {
      throw error
    }
    expireStoredSession()
    return null
  }

  const expiresAt = Date.parse(session?.expiresAt)
  const validSession =
    typeof session?.accessToken === 'string' &&
    session.accessToken.length > 0 &&
    Number.isFinite(expiresAt) &&
    expiresAt > Date.now() &&
    typeof session?.user?.userId === 'number' &&
    typeof session.user.name === 'string' &&
    typeof session.user.email === 'string' &&
    allowedRoles.has(session.user.role)

  if (!validSession) {
    expireStoredSession()
    return null
  }

  return session
}

export function storeSession(session) {
  try {
    window.sessionStorage.setItem(SESSION_KEY, JSON.stringify(session))
  } catch (error) {
    if (error instanceof DOMException) {
      throw new Error('This browser could not store the session. Enable session storage and try again.')
    }
    throw error
  }
}

export function clearStoredSession() {
  if (typeof window !== 'undefined') {
    window.sessionStorage.removeItem(SESSION_KEY)
  }
}

export function expireStoredSession() {
  clearStoredSession()
  if (typeof window !== 'undefined') {
    window.dispatchEvent(new Event(SESSION_EXPIRED_EVENT))
  }
}
