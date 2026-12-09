import axios from 'axios'
import { expireStoredSession, readStoredSession } from './authSession.js'

const apiClient = axios.create({
  baseURL: import.meta.env?.VITE_API_BASE_URL || '/api/v1',
  headers: {
    Accept: 'application/json',
    'Content-Type': 'application/json',
  },
  timeout: 15000,
})

function isPublicAuthRequest(url = '') {
  const path = url.split('?')[0]
  return (
    path.endsWith('/auth/login') ||
    path.endsWith('/auth/register') ||
    path.endsWith('/auth/verify-email') ||
    path.endsWith('/auth/resend-verification') ||
    path.endsWith('/auth/password-reset-requests') ||
    path.endsWith('/auth/password-resets')
  )
}

apiClient.interceptors.request.use((config) => {
  // Public authentication calls must not inherit a stale session's bearer token.
  if (!isPublicAuthRequest(config.url)) {
    const session = readStoredSession()
    if (session?.accessToken) {
      config.headers.Authorization = `Bearer ${session.accessToken}`
    }
  }
  return config
})

apiClient.interceptors.response.use(
  (response) => response,
  (error) => {
    if (error.response?.status === 401 && !isPublicAuthRequest(error.config?.url)) {
      expireStoredSession()
    }
    return Promise.reject(error)
  },
)

export default apiClient
