import { Bell, LogOut, Settings2 } from 'lucide-react'
import { NavLink, Outlet, useNavigate } from 'react-router-dom'
import BrandMark from '../components/BrandMark.jsx'
import NotificationBell from '../components/NotificationBell.jsx'
import { useAuth } from '../context/AuthContext.jsx'
import { DASHBOARD_CONFIG, getDashboardPath } from '../routes/dashboardConfig.js'

export default function DashboardLayout({ role }) {
  const navigate = useNavigate()
  const { endSession, user } = useAuth()
  const config = DASHBOARD_CONFIG[role]

  function handleLogout() {
    endSession()
    navigate('/login', { replace: true })
  }

  return (
    <div className="dashboard-shell">
      <a className="skip-link" href="#dashboard-content">
        Skip to content
      </a>

      <aside className="dashboard-sidebar">
        <div className="dashboard-sidebar__brand">
          <BrandMark />
          <span className="dashboard-role-badge">{user.role}</span>
        </div>

        <span className="dashboard-sidebar__label">Workspace</span>
        <nav aria-label={`${config.label} navigation`} className="dashboard-nav">
          <NavLink
            className={({ isActive }) =>
              `dashboard-nav__link${isActive ? ' is-active' : ''}`
            }
            end
            to={getDashboardPath(role)}
          >
            <span className="dashboard-nav__icon" aria-hidden="true">
              <span className="dashboard-nav__overview-icon" />
            </span>
            <span>Overview</span>
          </NavLink>
          {config.sections.map(({ key, label, icon: Icon }) => (
            <NavLink
              className={({ isActive }) =>
                `dashboard-nav__link${isActive ? ' is-active' : ''}`
              }
              key={key}
              to={getDashboardPath(role, key)}
            >
              <Icon aria-hidden="true" size={18} strokeWidth={1.9} />
              <span>{label}</span>
            </NavLink>
          ))}
          <NavLink
            className={({ isActive }) =>
              `dashboard-nav__link${isActive ? ' is-active' : ''}`
            }
            to={`/${role.toLowerCase()}/notifications`}
          >
            <Bell aria-hidden="true" size={18} strokeWidth={1.9} />
            <span>Notifications</span>
          </NavLink>
          <NavLink
            className={({ isActive }) =>
              `dashboard-nav__link${isActive ? ' is-active' : ''}`
            }
            to={`/${role.toLowerCase()}/notification-preferences`}
          >
            <Settings2 aria-hidden="true" size={18} strokeWidth={1.9} />
            <span>Notification preferences</span>
          </NavLink>
          <button
            className="dashboard-nav__link dashboard-nav__logout"
            onClick={handleLogout}
            type="button"
          >
            <LogOut aria-hidden="true" size={18} strokeWidth={1.9} />
            <span>Logout</span>
          </button>
        </nav>

        <div className="dashboard-sidebar__footer">
          <span className="dashboard-sidebar__footer-mark" aria-hidden="true" />
          CampusConnect V2
        </div>
      </aside>

      <div className="dashboard-main">
        <header className="dashboard-topbar">
          <div className="dashboard-topbar__heading">
            <span className="dashboard-overline">{user.role} WORKSPACE</span>
            <p>CampusConnect university portal</p>
          </div>

          <div className="dashboard-topbar__actions">
            <NotificationBell role={role} />
            <div className="dashboard-user">
              <span className="dashboard-user__avatar" aria-hidden="true">
                {user.name.trim().charAt(0).toUpperCase()}
              </span>
              <div className="dashboard-user__identity">
                <span className="dashboard-user__name">{user.name}</span>
                <span className="dashboard-user__role">{user.role}</span>
              </div>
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
    </div>
  )
}
