import { ArrowRight, LayoutDashboard } from 'lucide-react'
import { Link } from 'react-router-dom'
import { useAuth } from '../context/AuthContext.jsx'
import AnnouncementPreview from '../components/AnnouncementPreview.jsx'
import { DASHBOARD_CONFIG, getDashboardPath } from '../routes/dashboardConfig.js'

export default function DashboardOverviewPage({ role }) {
  const { user } = useAuth()
  const config = DASHBOARD_CONFIG[role]

  return (
    <div className="dashboard-page">
      <header className="dashboard-page-heading">
        <div>
          <span className="dashboard-overline">{user.role} OVERVIEW</span>
          <h1>Welcome, {user.name}</h1>
          <p>Choose a workspace area to continue.</p>
        </div>
      </header>

      <section aria-label="Dashboard data status" className="dashboard-status-card">
        <span className="dashboard-status-card__icon" aria-hidden="true">
          <LayoutDashboard size={21} />
        </span>
        <div>
          <h2>{role === 'STUDENT' ? 'Campus updates are ready' : 'Your workspace is ready'}</h2>
          <p>
            {role === 'STUDENT'
              ? 'Published announcements and available workspace areas are connected to CampusConnect.'
              : 'Live records and activity will appear here when the related services are connected.'}
          </p>
        </div>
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
              to={getDashboardPath(role, key)}
            >
              <span className="dashboard-area-card__icon" aria-hidden="true">
                <Icon size={20} strokeWidth={1.9} />
              </span>
              <span className="dashboard-area-card__content">
                <strong>{label}</strong>
                <span>{description}</span>
              </span>
              <ArrowRight
                aria-hidden="true"
                className="dashboard-area-card__arrow"
                size={17}
              />
            </Link>
          ))}
        </div>
      </section>

      {role === 'STUDENT' && (
        <section aria-labelledby="student-announcements-heading" className="dashboard-area-section">
          <div className="dashboard-section-heading">
            <div>
              <span className="dashboard-overline">CAMPUS UPDATES</span>
              <h2 id="student-announcements-heading">Recent announcements</h2>
            </div>
          </div>
          <div className="announcement-preview-card">
            <AnnouncementPreview role={role} />
          </div>
        </section>
      )}
    </div>
  )
}
