import { useEffect, useState } from 'react'
import {
  ArrowRight,
  BriefcaseBusiness,
  Building2,
  ClipboardCheck,
  GraduationCap,
  Megaphone,
  UserRound,
  UsersRound,
} from 'lucide-react'
import { Link } from 'react-router-dom'
import { useAuth } from '../context/AuthContext.jsx'
import { DASHBOARD_CONFIG, getDashboardPath } from '../routes/dashboardConfig.js'
import { getApiErrorMessage } from '../services/authErrors.js'
import { getAdminDashboard } from '../services/workspace.js'

const cards = [
  { id: 'pending-approvals', route: 'approvals', title: 'Pending approvals', icon: ClipboardCheck, value: 'pendingApprovals' },
  { id: 'total-users', route: 'users', title: 'Total users', icon: UserRound, value: 'totalUsers' },
  { id: 'active-students', route: 'students', title: 'Active students', icon: GraduationCap, value: 'activeStudents' },
  { id: 'active-faculty', route: 'faculty', title: 'Active faculty', icon: UsersRound, value: 'activeFaculty' },
  { id: 'active-departments', route: 'departments', title: 'Active departments', icon: Building2, value: 'activeDepartments' },
  { id: 'active-opportunities', route: 'opportunities', title: 'Active opportunities', icon: BriefcaseBusiness, value: 'activeOpportunities' },
  { id: 'published-announcements', route: 'announcements', title: 'Published announcements', icon: Megaphone, value: 'publishedAnnouncements' },
]

export default function AdminDashboardPage() {
  const { user } = useAuth()
  const config = DASHBOARD_CONFIG.ADMIN
  const [refresh, setRefresh] = useState(0)
  const [state, setState] = useState({
    key: null,
    dashboard: null,
    error: '',
  })
  const loading = state.key !== refresh

  useEffect(() => {
    const controller = new AbortController()
    getAdminDashboard(controller.signal)
      .then((dashboard) => {
        if (controller.signal.aborted) return
        setState({ key: refresh, dashboard, error: '' })
      })
      .catch((error) => {
        if (controller.signal.aborted) return
        setState({
          key: refresh,
          dashboard: null,
          error: getApiErrorMessage(error, 'Admin dashboard statistics could not be loaded.'),
        })
      })
    return () => controller.abort()
  }, [refresh])

  return (
    <div className="dashboard-page student-dashboard-page">
      <header className="dashboard-page-heading">
        <div>
          <span className="dashboard-overline">ADMIN OVERVIEW</span>
          <h1>Welcome, {user.name}</h1>
          <p>Live campus counts and administrative workspace tools.</p>
        </div>
      </header>

      {state.error && (
        <p className="faculty-directory-error" role="alert">
          {state.error}{' '}
          <button
            className="faculty-directory-retry"
            onClick={() => setRefresh((value) => value + 1)}
            type="button"
          >
            Retry
          </button>
        </p>
      )}

      <section className="student-dashboard-metrics" aria-label="Admin dashboard statistics">
        {cards.map(({ id, route, title, icon: Icon, value }) => (
          <Link className="student-dashboard-metric" key={id} to={getDashboardPath('ADMIN', route)}>
            <span className="student-dashboard-metric__icon" aria-hidden="true">
              <Icon size={20} />
            </span>
            <span>
              <strong>{loading ? '…' : state.error ? '—' : state.dashboard?.[value] ?? 0}</strong>
              <span>{title}</span>
            </span>
          </Link>
        ))}
      </section>

      <section aria-labelledby="workspace-areas-heading" className="dashboard-area-section">
        <div className="dashboard-section-heading">
          <div>
            <span className="dashboard-overline">YOUR WORKSPACE</span>
            <h2 id="workspace-areas-heading">Workspace areas</h2>
          </div>
        </div>

        <div className="dashboard-area-grid">
          {config.sections.map(({ key, label, description, icon: Icon }) => (
            <Link
              className="dashboard-area-card"
              key={key}
              to={getDashboardPath('ADMIN', key)}
            >
              <span className="dashboard-area-card__icon" aria-hidden="true">
                <Icon size={20} strokeWidth={1.9} />
              </span>
              <span className="dashboard-area-card__content">
                <strong>{label}</strong>
                <span>{description}</span>
              </span>
              <ArrowRight aria-hidden="true" className="dashboard-area-card__arrow" size={17} />
            </Link>
          ))}
        </div>
      </section>
    </div>
  )
}
