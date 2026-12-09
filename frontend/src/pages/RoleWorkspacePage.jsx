import { Link } from 'react-router-dom'
import { useAuth } from '../context/AuthContext.jsx'

export default function RoleWorkspacePage() {
  const { user } = useAuth()

  return (
    <section className="role-placeholder">
      <span className="role-placeholder__eyebrow">{user.role} WORKSPACE</span>
      <h1>Welcome, {user.name}.</h1>
      <p>
        Your role-specific workspace is ready for the next development phase.
        Dashboard features are not included yet.
      </p>
      <Link className="button button--primary" to="/">
        Return home
      </Link>
    </section>
  )
}
