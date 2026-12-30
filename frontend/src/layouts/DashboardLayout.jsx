import { useEffect, useRef, useState } from 'react'
import { Bell, LogOut, Settings2, UserRound } from 'lucide-react'
import { NavLink, Outlet, useNavigate } from 'react-router-dom'
import BrandMark from '../components/BrandMark.jsx'
import FloatingCatAssistant from '../components/FloatingCatAssistant.jsx'
import NotificationBell from '../components/NotificationBell.jsx'
import { useAuth } from '../context/AuthContext.jsx'
import { DASHBOARD_CONFIG, getDashboardPath } from '../routes/dashboardConfig.js'

export default function DashboardLayout({ role }) {
  const navigate = useNavigate()
  const { endSession, user } = useAuth()
  const config = DASHBOARD_CONFIG[role]
  const [menuOpen, setMenuOpen] = useState(false)
  const menuRef = useRef(null)

  useEffect(() => {
    function handleClickOutside(event) {
      if (menuRef.current && !menuRef.current.contains(event.target)) {
        setMenuOpen(false)
      }
    }
    document.addEventListener('mousedown', handleClickOutside)
    return () => document.removeEventListener('mousedown', handleClickOutside)
  }, [])

  function handleLogout() {
    setMenuOpen(false)
    endSession()
    navigate('/login', { replace: true })
  }

  function handleProfile() {
    setMenuOpen(false)
    navigate(`/${role.toLowerCase()}/profile`)
  }

  return (
    <div className="dashboard-shell" style={{ display: 'flex', flexDirection: 'column', minHeight: '100vh', gridTemplateColumns: '1fr' }}>
      <a className="skip-link" href="#dashboard-content">
        Skip to content
      </a>

      <div className="dashboard-main" style={{ width: '100%', marginLeft: 0 }}>
        <header className="dashboard-topbar" style={{ justifyContent: 'space-between', padding: '0.75rem 1.5rem' }}>
          <div style={{ display: 'flex', alignItems: 'center', gap: '1rem' }}>
            <NavLink to={getDashboardPath(role)} style={{ textDecoration: 'none', display: 'inline-flex', alignItems: 'center', gap: '0.6rem' }}>
              <BrandMark />
              <span className="dashboard-role-badge">{user.role}</span>
            </NavLink>
          </div>

          <div className="dashboard-topbar__actions">
            <NotificationBell role={role} />
            <div ref={menuRef} style={{ position: 'relative' }}>
              <button
                type="button"
                className="dashboard-user"
                onClick={() => setMenuOpen((open) => !open)}
                aria-expanded={menuOpen}
                aria-haspopup="menu"
                style={{
                  background: 'transparent',
                  border: '1px solid transparent',
                  borderRadius: '0.75rem',
                  padding: '0.25rem 0.5rem',
                  cursor: 'pointer',
                }}
              >
                <span className="dashboard-user__avatar" aria-hidden="true">
                  {user.name.trim().charAt(0).toUpperCase()}
                </span>
                <div className="dashboard-user__identity" style={{ textAlign: 'left' }}>
                  <span className="dashboard-user__name">{user.name}</span>
                  <span className="dashboard-user__role">{user.role}</span>
                </div>
              </button>

              {menuOpen && (
                <div
                  role="menu"
                  style={{
                    position: 'absolute',
                    right: 0,
                    top: 'calc(100% + 0.45rem)',
                    minWidth: '180px',
                    background: '#ffffff',
                    border: '1px solid #e2e8f0',
                    borderRadius: '0.85rem',
                    boxShadow: '0 14px 32px rgba(15, 23, 42, 0.14)',
                    padding: '0.35rem',
                    display: 'grid',
                    gap: '0.2rem',
                    zIndex: 50,
                  }}
                >
                  {(role === 'STUDENT' || role === 'FACULTY') && (
                    <button
                      type="button"
                      role="menuitem"
                      onClick={handleProfile}
                      style={{
                        display: 'flex',
                        alignItems: 'center',
                        gap: '0.55rem',
                        width: '100%',
                        padding: '0.55rem 0.75rem',
                        border: 'none',
                        borderRadius: '0.6rem',
                        background: 'transparent',
                        color: '#0f172a',
                        fontSize: '0.88rem',
                        fontWeight: 500,
                        cursor: 'pointer',
                        textAlign: 'left',
                      }}
                    >
                      <UserRound size={16} />
                      Profile
                    </button>
                  )}
                  <button
                    type="button"
                    role="menuitem"
                    onClick={handleLogout}
                    style={{
                      display: 'flex',
                      alignItems: 'center',
                      gap: '0.55rem',
                      width: '100%',
                      padding: '0.55rem 0.75rem',
                      border: 'none',
                      borderRadius: '0.6rem',
                      background: 'transparent',
                      color: '#dc2626',
                      fontSize: '0.88rem',
                      fontWeight: 600,
                      cursor: 'pointer',
                      textAlign: 'left',
                    }}
                  >
                    <LogOut size={16} />
                    Logout
                  </button>
                </div>
              )}
            </div>
          </div>
        </header>

        <main className="dashboard-content" id="dashboard-content">
          <Outlet />
        </main>

        <footer className="dashboard-footer">
          <span>CampusConnect</span>
          <span>{config.label} workspace</span>
        </footer>
      </div>

      <FloatingCatAssistant />
    </div>
  )
}
