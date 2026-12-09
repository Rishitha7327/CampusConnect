import { Navigate } from 'react-router-dom'
import { useAuth } from '../context/AuthContext.jsx'
import { ROLE_HOME_PATHS } from './roleRoutes.js'

export function GuestOnly({ children }) {
  const { isAuthenticated, user } = useAuth()
  if (isAuthenticated) {
    return <Navigate replace to={ROLE_HOME_PATHS[user.role] || '/'} />
  }
  return children
}

export function RequireRole({ children, role }) {
  const { isAuthenticated, user } = useAuth()
  if (!isAuthenticated) {
    return <Navigate replace to="/login" />
  }
  if (user.role !== role) {
    return <Navigate replace to={ROLE_HOME_PATHS[user.role] || '/'} />
  }
  return children
}
