import { LayoutGrid } from 'lucide-react'
import { Link, NavLink, Outlet } from 'react-router-dom'
import BrandMark from '../components/BrandMark.jsx'
import { useAuth } from '../context/AuthContext.jsx'
import { ROLE_HOME_PATHS } from '../routes/roleRoutes.js'

export default function AppLayout() {
  const { isAuthenticated, user } = useAuth()

  return (
    <div className="app-shell">
      <a className="skip-link" href="#main-content">
        Skip to content
      </a>

      <aside className="sidebar">
        <BrandMark />

        <div className="sidebar-section-label">Workspace</div>
        <nav aria-label="Main navigation">
          <NavLink className="sidebar-link" end to="/">
            <LayoutGrid aria-hidden="true" size={18} />
            <span>Home</span>
          </NavLink>
        </nav>

        <div className="sidebar-footer">
          <span className="sidebar-footer__dot" aria-hidden="true" />
          <span>CampusConnect V2</span>
        </div>
      </aside>

      <div className="app-main">
        <header className="topbar">
          <div>
            <span className="topbar__eyebrow">UNIVERSITY PORTAL</span>
            <p className="topbar__title">Your campus, connected</p>
          </div>
          <div className="topbar-actions">
            <span className="topbar__status">
              <span aria-hidden="true" />
              Foundation
            </span>
            {isAuthenticated ? (
              <Link
                className="topbar-auth-link"
                to={ROLE_HOME_PATHS[user.role] || '/'}
              >
                My workspace
              </Link>
            ) : (
              <>
                <Link className="topbar-auth-link" to="/login">
                  Sign in
                </Link>
                <Link className="topbar-auth-link topbar-auth-link--primary" to="/register">
                  Create account
                </Link>
              </>
            )}
          </div>
        </header>

        <main className="main-content" id="main-content">
          <Outlet />
        </main>

        <footer className="app-footer">
          <span>CampusConnect</span>
          <span>Built for campus life</span>
        </footer>
      </div>
    </div>
  )
}
