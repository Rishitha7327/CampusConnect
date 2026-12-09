import { useEffect, useState } from 'react'
import {
  ArrowRight,
  BriefcaseBusiness,
  CalendarDays,
  ClipboardCheck,
  MessagesSquare,
  UserRound,
  UsersRound,
} from 'lucide-react'
import { Link } from 'react-router-dom'
import AnnouncementPreview from '../components/AnnouncementPreview.jsx'
import { useAuth } from '../context/AuthContext.jsx'
import { getApiErrorMessage } from '../services/authErrors.js'
import { getStudentProfile } from '../services/studentProfile.js'
import { getDashboardPath } from '../routes/dashboardConfig.js'
import { getStudentDashboard } from '../services/workspace.js'

const cards = [
  { id: 'faculty', route: 'faculty', title: 'Active faculty', icon: UsersRound, value: 'activeFacultyCount' },
  { id: 'upcoming-meetings', route: 'communication', title: 'Upcoming meetings', icon: CalendarDays, value: 'upcomingMeetingCount' },
  { id: 'pending-requests', route: 'communication', title: 'Pending requests', icon: MessagesSquare, value: 'pendingMeetingCount' },
  { id: 'opportunities', route: 'opportunities', title: 'Open opportunities', icon: BriefcaseBusiness, value: 'availableOpportunityCount' },
  { id: 'applications', route: 'applications', title: 'My applications', icon: ClipboardCheck, value: 'applicationCount' },
]

export default function StudentDashboardPage() {
  const { user } = useAuth()
  const [refresh, setRefresh] = useState(0)
  const [state, setState] = useState({
    key: null,
    profile: null,
    dashboard: null,
    profileError: '',
    dashboardError: '',
  })
  const loading = state.key !== refresh

  useEffect(() => {
    const controller = new AbortController()
    Promise.allSettled([
      getStudentProfile(controller.signal),
      getStudentDashboard(controller.signal),
    ])
      .then(([profileResult, dashboardResult]) => {
        if (controller.signal.aborted) return
        setState({
          key: refresh,
          profile: profileResult.status === 'fulfilled' ? profileResult.value : null,
          dashboard: dashboardResult.status === 'fulfilled' ? dashboardResult.value : null,
          profileError: profileResult.status === 'rejected'
            ? getApiErrorMessage(profileResult.reason, 'Your student profile could not be loaded.')
            : '',
          dashboardError: dashboardResult.status === 'rejected'
            ? getApiErrorMessage(dashboardResult.reason, 'Your student dashboard activity could not be loaded.')
            : '',
        })
      })
    return () => controller.abort()
  }, [refresh])

  const profile = state.profile
  const dashboard = state.dashboard
  return (
    <div className="dashboard-page student-dashboard-page">
      <header className="dashboard-page-heading">
        <div>
          <span className="dashboard-overline">STUDENT OVERVIEW</span>
          <h1>Welcome, {profile?.fullName || user.name}</h1>
          <p>Your current academic profile and campus activity.</p>
        </div>
      </header>
      {(state.profileError || state.dashboardError) && (
        <p className="faculty-directory-error" role="alert">
          {state.profileError && <>Profile: {state.profileError} </>}
          {state.dashboardError && <>Dashboard: {state.dashboardError} </>}
          <button className="faculty-directory-retry" onClick={() => setRefresh((value) => value + 1)} type="button">Retry</button>
        </p>
      )}
      {profile && !profile.studentNumber && (
        <div className="workspace-card" role="status">
          <h2>Academic profile setup required</h2>
          <p>
            Your account profile and campus-wide information are available, but department-specific
            opportunities and student actions require an administrator to provision your academic
            profile. In Student Management, an administrator can enter your official student
            number, department, program, semester, and admission year.
          </p>
        </div>
      )}
      <section className="student-dashboard-profile" aria-label="Student profile summary">
        <div className="student-dashboard-profile__identity">
          <span className="faculty-dashboard-summary__avatar" aria-hidden="true"><UserRound size={23} /></span>
          <div><span className="dashboard-overline">MY PROFILE</span><h2>{profile?.fullName || user.name}</h2><p>{profile?.email || user.email}</p></div>
        </div>
        <div className="student-dashboard-profile__details">
          <span>{profile?.programName || 'Program not assigned'}</span>
          <span>{profile?.departmentName || 'Department not assigned'}</span>
          <span>{profile?.studentNumber || 'Student number not assigned'}</span>
        </div>
        <div className="student-dashboard-completion">
          <div><span>Profile completion</span><strong>{loading ? '…' : state.profileError ? '—' : `${profile?.profileCompletionPercentage ?? 0}%`}</strong></div>
          <progress max="100" value={loading || state.profileError ? 0 : profile?.profileCompletionPercentage ?? 0} />
          <Link to={getDashboardPath('STUDENT', 'profile')}>Update profile <ArrowRight size={15} /></Link>
        </div>
      </section>
      <section className="student-dashboard-metrics" aria-label="Student dashboard statistics">
        {cards.map(({ id, route, title, icon: Icon, value }) => (
          <Link className="student-dashboard-metric" key={id} to={getDashboardPath('STUDENT', route)}>
            <span className="student-dashboard-metric__icon"><Icon size={20} /></span>
            <span><strong>{loading ? '…' : state.dashboardError ? '—' : dashboard?.[value] ?? 0}</strong><span>{title}</span></span>
            <ArrowRight size={16} />
          </Link>
        ))}
      </section>
      {!loading && dashboard?.applicationsByStatus && (
        <section className="workspace-card student-dashboard-app-status">
          <h2>Application status summary</h2>
          {Object.keys(dashboard.applicationsByStatus).length === 0
            ? <p className="workspace-muted">You have not submitted any applications.</p>
            : <ul>{Object.entries(dashboard.applicationsByStatus).map(([status, count]) => <li key={status}><span>{status.replaceAll('_', ' ')}</span><strong>{count}</strong></li>)}</ul>}
        </section>
      )}
      <section className="dashboard-area-section">
        <div className="dashboard-section-heading"><div><span className="dashboard-overline">CAMPUS UPDATES</span><h2>Latest announcements</h2></div></div>
        <div className="announcement-preview-card"><AnnouncementPreview role="STUDENT" /></div>
      </section>
      <section className="dashboard-area-section">
        <div className="dashboard-section-heading"><div><span className="dashboard-overline">QUICK LINKS</span><h2>Your workspace</h2></div></div>
        <div className="dashboard-area-grid">
          {['faculty', 'cabins', 'availability', 'opportunities', 'applications', 'communication', 'announcements'].map((key) => (
            <Link className="dashboard-area-card" key={key} to={getDashboardPath('STUDENT', key)}>
              <span className="dashboard-area-card__content"><strong>{key === 'communication' ? 'Meeting requests' : key[0].toUpperCase() + key.slice(1)}</strong><span>Open your {key === 'communication' ? 'meeting requests' : key} workspace.</span></span><ArrowRight className="dashboard-area-card__arrow" size={17} />
            </Link>
          ))}
        </div>
      </section>
    </div>
  )
}
