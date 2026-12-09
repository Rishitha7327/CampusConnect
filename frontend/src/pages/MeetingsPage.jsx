import { useCallback, useEffect, useState } from 'react'
import { AlertCircle, CalendarDays, Check, Clock3, LoaderCircle, X } from 'lucide-react'
import { useAuth } from '../context/AuthContext.jsx'
import { getApiErrorMessage } from '../services/authErrors.js'
import { acceptMeeting, cancelMeeting, listMeetings, rejectMeeting } from '../services/workspace.js'

function formatDate(value) {
  return new Intl.DateTimeFormat(undefined, { dateStyle: 'medium' }).format(new Date(`${value}T00:00:00`))
}

function formatTime(value) {
  return value.slice(0, 5)
}

export default function MeetingsPage() {
  const { user } = useAuth()
  const [refresh, setRefresh] = useState(0)
  const [state, setState] = useState({ key: null, meetings: [], error: '' })
  const [action, setAction] = useState({ busyId: null, error: '' })
  const isFaculty = user.role === 'FACULTY'
  const isLoading = state.key !== refresh

  const loadMeetings = useCallback((signal) => listMeetings(user.role, signal), [user.role])
  useEffect(() => {
    const controller = new AbortController()
    loadMeetings(controller.signal)
      .then((meetings) => setState({ key: refresh, meetings, error: '' }))
      .catch((error) => {
        if (!controller.signal.aborted) {
          setState({ key: refresh, meetings: [], error: getApiErrorMessage(error, 'Meeting requests could not be loaded.') })
        }
      })
    return () => controller.abort()
  }, [loadMeetings, refresh])

  async function decide(meetingId, approved) {
    setAction({ busyId: meetingId, error: '' })
    try {
      if (approved) await acceptMeeting(meetingId)
      else await rejectMeeting(meetingId)
      setAction({ busyId: null, error: '' })
      setRefresh((value) => value + 1)
    } catch (error) {
      setAction({ busyId: null, error: getApiErrorMessage(error, 'The meeting request could not be updated.') })
    }
  }

  async function cancel(meetingId) {
    setAction({ busyId: meetingId, error: '' })
    try {
      await cancelMeeting(meetingId)
      setAction({ busyId: null, error: '' })
      setRefresh((value) => value + 1)
    } catch (error) {
      setAction({ busyId: null, error: getApiErrorMessage(error, 'The meeting request could not be cancelled.') })
    }
  }

  const title = isFaculty ? 'Incoming Meeting Requests' : 'My Meetings'
  return (
    <div className="dashboard-page">
      <header className="dashboard-page-heading">
        <div><span className="dashboard-overline">{user.role} WORKSPACE</span><h1>{title}</h1><p>{isFaculty ? 'Review and respond to students requesting your published time slots.' : 'Track the meeting requests you have sent to faculty.'}</p></div>
      </header>
      {state.error && <p className="faculty-directory-error" role="alert"><AlertCircle size={17} />{state.error}<button className="faculty-directory-retry" onClick={() => setRefresh((value) => value + 1)} type="button">Retry</button></p>}
      {action.error && <p className="faculty-directory-error" role="alert"><AlertCircle size={17} />{action.error}</p>}
      {isLoading ? (
        <div className="faculty-directory-state" aria-live="polite"><LoaderCircle className="spinner" size={22} />Loading meetings...</div>
      ) : state.error ? null : state.meetings.length === 0 ? (
        <div className="faculty-directory-state faculty-directory-empty"><CalendarDays size={26} /><h2>No meeting requests</h2><p>New meeting requests and their status will appear here.</p></div>
      ) : (
        <section className="workspace-list" aria-label={title}>
          {state.meetings.map((meeting) => (
            <article className="workspace-card" key={meeting.meetingId}>
              <header><div><span className="dashboard-overline">{formatDate(meeting.slotDate)} · {formatTime(meeting.startTime)}–{formatTime(meeting.endTime)}</span><h2>{meeting.purpose}</h2></div><span className={`workspace-card__status workspace-card__status--${meeting.status.toLowerCase()}`}>{meeting.status.replaceAll('_', ' ')}</span></header>
              <p className="workspace-card__subheading">{isFaculty ? `Student: ${meeting.studentName}` : `Faculty: ${meeting.facultyName}`}</p>
              {meeting.locationNote && <p>{meeting.locationNote}</p>}
              {meeting.details && <p>{meeting.details}</p>}
              {meeting.responseNote && <p><strong>Response:</strong> {meeting.responseNote}</p>}
              {isFaculty && meeting.status === 'PENDING' && (
                <div className="workspace-form__actions">
                  <button className="faculty-button faculty-button--primary" disabled={action.busyId === meeting.meetingId} onClick={() => decide(meeting.meetingId, true)} type="button"><Check size={16} />Accept</button>
                  <button className="faculty-button faculty-button--secondary" disabled={action.busyId === meeting.meetingId} onClick={() => decide(meeting.meetingId, false)} type="button"><X size={16} />Reject</button>
                </div>
              )}
              {!isFaculty && meeting.status === 'PENDING' && (
                <button
                  className="faculty-button faculty-button--secondary"
                  disabled={action.busyId === meeting.meetingId}
                  onClick={() => cancel(meeting.meetingId)}
                  type="button"
                >
                  {action.busyId === meeting.meetingId ? 'Cancelling…' : 'Cancel request'}
                </button>
              )}
              {!isFaculty && <p className="workspace-muted"><Clock3 size={15} /> Requested {new Intl.DateTimeFormat(undefined, { dateStyle: 'medium', timeStyle: 'short' }).format(new Date(meeting.requestedAt))}</p>}
            </article>
          ))}
        </section>
      )}
      <p className="workspace-muted">
        Meeting requests are supported: students can request published slots and cancel pending
        requests, while faculty can accept or reject them. Direct student-faculty messaging is not
        implemented.
      </p>
    </div>
  )
}
