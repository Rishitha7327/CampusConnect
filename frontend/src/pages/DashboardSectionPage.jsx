import { CircleDashed } from 'lucide-react'
import { useAuth } from '../context/AuthContext.jsx'
import { getDashboardSection } from '../routes/dashboardConfig.js'

export default function DashboardSectionPage({ role, sectionKey }) {
  const { user } = useAuth()
  const section = getDashboardSection(role, sectionKey)

  if (!section) {
    return null
  }

  const Icon = section.icon

  return (
    <div className="dashboard-page">
      <header className="dashboard-page-heading">
        <div>
          <span className="dashboard-overline">{user.role} WORKSPACE</span>
          <h1>{section.title}</h1>
          <p>{section.description}</p>
        </div>
      </header>

      <section
        aria-labelledby="dashboard-empty-heading"
        className="dashboard-empty-state"
      >
        <span className="dashboard-empty-state__icon" aria-hidden="true">
          <Icon size={24} strokeWidth={1.8} />
        </span>
        <span className="dashboard-empty-state__status">
          <CircleDashed aria-hidden="true" size={14} />
          Not connected
        </span>
        <h2 id="dashboard-empty-heading">{section.emptyTitle}</h2>
        <p>
          This area is ready for its feature implementation. No records are
          available to display yet.
        </p>
      </section>
    </div>
  )
}
