import { useEffect, useState } from 'react'
import {
  CalendarDays,
  Clock3,
  MapPin,
  Megaphone,
  MessagesSquare,
  UserRound,
} from 'lucide-react'
import { Link } from 'react-router-dom'
import AnnouncementPreview from '../components/AnnouncementPreview.jsx'
import { useAuth } from '../context/AuthContext.jsx'
import { getApiErrorMessage } from '../services/authErrors.js'
import { listMyAvailability } from '../services/facultyAvailability.js'
import { getMyFacultyProfile } from '../services/facultyProfiles.js'
import { getDashboardPath } from '../routes/dashboardConfig.js'
import { listMeetings } from '../services/workspace.js'

function localDateString(date) {
  const year = date.getFullYear()
  const month = String(date.getMonth() + 1).padStart(2, '0')
  const day = String(date.getDate()).padStart(2, '0')
  return `${year}-${month}-${day}`
}

function formatTime(value) {
  return typeof value === 'string' ? value.slice(0, 5) : ''
}

function DashboardCard({ icon: Icon, title, children, className = '' }) {
  return (
    <article className={`faculty-dashboard-card ${className}`}>
      <div className="faculty-dashboard-card__heading">
        <span className="faculty-dashboard-card__icon" aria-hidden="true">
          <Icon size={19} strokeWidth={1.9} />
        </span>
        <h2>{title}</h2>
      </div>
      {children}
    </article>
  )
}

export default function FacultyDashboardPage() {
  const { user } = useAuth()
  const [today] = useState(() => localDateString(new Date()))
  const [profileState, setProfileState] = useState({ status: 'loading', profile: null, error: '' })
  const [availabilityState, setAvailabilityState] = useState({
    status: 'loading',
    slots: [],
    error: '',
  })
  const [meetingsState, setMeetingsState] = useState({
    status: 'loading',
    meetings: [],
    error: '',
  })

  useEffect(() => {
    const controller = new AbortController()
    const now = new Date()
    const currentDate = localDateString(now)

    getMyFacultyProfile(controller.signal)
      .then((profile) => {
        setProfileState({ status: 'ready', profile, error: '' })
      })
      .catch((error) => {
        if (!controller.signal.aborted) {
          setProfileState({
            status: 'error',
            profile: null,
            error: error.response?.data?.code === 'FACULTY_PROFILE_NOT_FOUND'
              ? 'Your faculty profile has not been provisioned. Please contact an administrator.'
              : getApiErrorMessage(
                error,
                error instanceof Error ? error.message : 'Your profile could not be loaded.',
              ),
          })
        }
      })

    listMyAvailability({ from: currentDate, to: currentDate }, controller.signal)
      .then((slots) => {
        setAvailabilityState({ status: 'ready', slots, error: '' })
      })
      .catch((error) => {
        if (!controller.signal.aborted) {
          setAvailabilityState({
            status: 'error',
            slots: [],
            error: getApiErrorMessage(
              error,
              error instanceof Error ? error.message : "Today's availability could not be loaded.",
            ),
          })
        }
      })

    listMeetings('FACULTY', controller.signal)
      .then((meetings) => setMeetingsState({ status: 'ready', meetings, error: '' }))
      .catch((error) => {
        if (!controller.signal.aborted) {
          setMeetingsState({
            status: 'error',
            meetings: [],
            error: getApiErrorMessage(error, 'Meeting requests could not be loaded.'),
          })
        }
      })

    return () => controller.abort()
  }, [])

  const profile = profileState.profile
  const cabinLocation = profile
    ? [profile.cabinBuilding, profile.cabinFloor, profile.cabinRoom]
      .filter(Boolean)
      .join(' · ')
    : ''
  const pendingMeetings = meetingsState.meetings.filter((meeting) => meeting.status === 'PENDING')
  const upcomingMeetings = meetingsState.meetings.filter(
    (meeting) => meeting.status === 'APPROVED' && meeting.slotDate >= today,
  )

  return (
    <div className="dashboard-page faculty-dashboard-page">
      <header className="dashboard-page-heading">
        <div>
          <span className="dashboard-overline">FACULTY OVERVIEW</span>
          <h1>Welcome, {user.name}</h1>
          <p>Your faculty workspace at a glance.</p>
        </div>
      </header>

      <section aria-label="Faculty profile summary" className="faculty-dashboard-summary">
        <div className="faculty-dashboard-summary__identity">
          <span className="faculty-dashboard-summary__avatar" aria-hidden="true">
            <UserRound size={23} />
          </span>
          <div>
            <span className="dashboard-overline">YOUR PROFILE</span>
            <h2>{profile?.name || user.name}</h2>
            <p>{profile?.email || user.email}</p>
          </div>
        </div>
        <dl className="faculty-dashboard-summary__details">
          <div>
            <dt>Department</dt>
            <dd>{profileState.status === 'loading' ? 'Loading…' : profile?.departmentName || 'Not assigned'}</dd>
          </div>
          <div>
            <dt>Designation</dt>
            <dd>{profileState.status === 'loading' ? 'Loading…' : profile?.designation || 'Not provided'}</dd>
          </div>
          <div>
            <dt>Cabin</dt>
            <dd>{profileState.status === 'loading' ? 'Loading…' : cabinLocation || 'Not assigned'}</dd>
          </div>
        </dl>
        {profileState.status === 'error' && (
          <p className="faculty-dashboard-error" role="alert">{profileState.error}</p>
        )}
      </section>

      <section aria-label="Faculty dashboard activity" className="faculty-dashboard-grid">
        <DashboardCard icon={Clock3} title="Today's availability">
          {availabilityState.status === 'loading' && (
            <p className="faculty-dashboard-muted">Loading today's availability…</p>
          )}
          {availabilityState.status === 'error' && (
            <p className="faculty-dashboard-error" role="alert">{availabilityState.error}</p>
          )}
          {availabilityState.status === 'ready' && availabilityState.slots.length === 0 && (
            <p className="faculty-dashboard-muted">No availability is published for today.</p>
          )}
          {availabilityState.status === 'ready' && availabilityState.slots.length > 0 && (
            <ul className="faculty-dashboard-slots">
              {availabilityState.slots.map((slot) => (
                <li key={slot.slotId}>
                  <span>{formatTime(slot.startTime)}–{formatTime(slot.endTime)}</span>
                  <span>{slot.status === 'BOOKED' ? 'Booked' : slot.status === 'UNAVAILABLE' ? 'Unavailable' : 'Available'}</span>
                  {slot.locationNote && <small>{slot.locationNote}</small>}
                </li>
              ))}
            </ul>
          )}
        </DashboardCard>

        <DashboardCard icon={CalendarDays} title="Pending meeting requests">
          {meetingsState.status === 'loading' && <p className="faculty-dashboard-muted">Loading meeting requests…</p>}
          {meetingsState.status === 'error' && <p className="faculty-dashboard-error" role="alert">{meetingsState.error}</p>}
          {meetingsState.status === 'ready' && pendingMeetings.length === 0 && <p className="faculty-dashboard-muted">No pending meeting requests.</p>}
          {meetingsState.status === 'ready' && pendingMeetings.slice(0, 3).map((meeting) => (
            <p className="faculty-dashboard-muted" key={meeting.meetingId}>
              {meeting.studentName} · {meeting.purpose} · {meeting.slotDate} {formatTime(meeting.startTime)}
            </p>
          ))}
          <Link to={getDashboardPath('FACULTY', 'meetings')}>Review meeting requests</Link>
        </DashboardCard>

        <DashboardCard icon={MessagesSquare} title="Upcoming meetings">
          {meetingsState.status === 'loading' && <p className="faculty-dashboard-muted">Loading meetings…</p>}
          {meetingsState.status === 'error' && <p className="faculty-dashboard-error" role="alert">{meetingsState.error}</p>}
          {meetingsState.status === 'ready' && upcomingMeetings.length === 0 && <p className="faculty-dashboard-muted">No upcoming accepted meetings.</p>}
          {meetingsState.status === 'ready' && upcomingMeetings.slice(0, 3).map((meeting) => (
            <p className="faculty-dashboard-muted" key={meeting.meetingId}>
              {meeting.studentName} · {meeting.slotDate} {formatTime(meeting.startTime)}–{formatTime(meeting.endTime)}
            </p>
          ))}
          <Link to={getDashboardPath('FACULTY', 'meetings')}>View meetings</Link>
        </DashboardCard>

        <DashboardCard icon={Megaphone} title="Recent announcements">
          <AnnouncementPreview role="FACULTY" limit={3} />
        </DashboardCard>
      </section>

      <section aria-labelledby="faculty-dashboard-actions" className="faculty-dashboard-actions">
        <div>
          <span className="dashboard-overline">QUICK ACTIONS</span>
          <h2 id="faculty-dashboard-actions">Continue where you left off</h2>
        </div>
        <div className="faculty-dashboard-actions__links">
          <Link className="dashboard-area-card" to={getDashboardPath('FACULTY', 'profile')}>
            <UserRound aria-hidden="true" size={19} />
            <span>My Profile</span>
          </Link>
          <Link className="dashboard-area-card" to={getDashboardPath('FACULTY', 'availability')}>
            <CalendarDays aria-hidden="true" size={19} />
            <span>Manage Availability</span>
          </Link>
          <Link className="dashboard-area-card" to={getDashboardPath('FACULTY', 'meetings')}>
            <MessagesSquare aria-hidden="true" size={19} />
            <span>Meeting requests</span>
          </Link>
          <Link className="dashboard-area-card" to={getDashboardPath('FACULTY', 'announcements')}>
            <Megaphone aria-hidden="true" size={19} />
            <span>Announcements</span>
          </Link>
          {cabinLocation && (
            <div className="dashboard-area-card faculty-dashboard-cabin">
              <MapPin aria-hidden="true" size={19} />
              <span>{cabinLocation || 'Cabin location'}</span>
            </div>
          )}
          <span className="faculty-dashboard-feature-note">
            <MessagesSquare aria-hidden="true" size={17} />
            <span>Student-faculty messaging is not implemented. Meeting requests are available above.</span>
          </span>
        </div>
      </section>
    </div>
  )
}
