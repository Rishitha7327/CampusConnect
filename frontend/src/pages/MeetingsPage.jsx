import { useCallback, useEffect, useMemo, useState } from 'react'
import {
  AlertCircle,
  CalendarDays,
  CalendarRange,
  Check,
  CheckCircle2,
  Clock3,
  List,
  LoaderCircle,
  MapPin,
} from 'lucide-react'
import AppointmentCalendar from '../components/AppointmentCalendar.jsx'
import { useAuth } from '../context/AuthContext.jsx'
import { getApiErrorMessage } from '../services/authErrors.js'
import {
  acceptMeeting,
  cancelMeeting,
  listMeetings,
  rejectMeeting,
  rescheduleMeeting,
} from '../services/workspace.js'

function formatDate(value) {
  return new Intl.DateTimeFormat(undefined, { dateStyle: 'medium' }).format(new Date(`${value}T00:00:00`))
}

function formatMonthDay(value) {
  const d = new Date(`${value}T00:00:00`)
  return {
    month: new Intl.DateTimeFormat(undefined, { month: 'short' }).format(d).toUpperCase(),
    day: d.getDate(),
  }
}

function formatTime(value) {
  return value.slice(0, 5)
}

const STATUS_STYLE = {
  APPROVED: { label: 'Approved', bg: '#dcfce7', color: '#15803d' },
  PENDING: { label: 'Pending', bg: '#fef3c7', color: '#b45309' },
  REJECTED: { label: 'Rejected', bg: '#fee2e2', color: '#b91c1c' },
  CANCELLED: { label: 'Cancelled', bg: '#f1f5f9', color: '#475569' },
  COMPLETED: { label: 'Completed', bg: '#dbeafe', color: '#1d4ed8' },
}

export default function MeetingsPage() {
  const { user } = useAuth()
  const [refresh, setRefresh] = useState(0)
  const [state, setState] = useState({ key: null, meetings: [], error: '' })
  const [viewMode, setViewMode] = useState('calendar')
  const [selectedDate, setSelectedDate] = useState('')
  const [busy, setBusy] = useState(false)
  const [modalError, setModalError] = useState('')
  const [actionModal, setActionModal] = useState(null) // { type: 'reschedule'|'cancel'|'accept'|'reject', meeting }
  const [outcome, setOutcome] = useState(null) // { title, message, extra }
  const [note, setNote] = useState('')
  const [newSlotId, setNewSlotId] = useState('')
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

  const counts = useMemo(() => {
    const total = state.meetings.length
    const approved = state.meetings.filter((m) => m.status === 'APPROVED').length
    const pending = state.meetings.filter((m) => m.status === 'PENDING').length
    return { total, approved, pending, other: total - approved - pending }
  }, [state.meetings])

  function openModal(type, meeting) {
    setModalError('')
    setNote('')
    setNewSlotId('')
    setActionModal({ type, meeting })
  }

  async function confirmAction(event) {
    event.preventDefault()
    if (!actionModal) return
    const { type, meeting } = actionModal
    setModalError('')
    setBusy(true)
    try {
      if (type === 'accept') {
        await acceptMeeting(meeting.meetingId)
        setOutcome({
          title: 'Request approved',
          message: 'The student will be notified and reminders will be scheduled.',
        })
      } else if (type === 'reject') {
        await rejectMeeting(meeting.meetingId, note.trim())
        setOutcome({
          title: 'Request rejected',
          message: 'The student will be notified that the request was declined.',
        })
      } else if (type === 'cancel') {
        await cancelMeeting(meeting.meetingId, user.role, note.trim())
        setOutcome({
          title: 'Meeting cancelled',
          message: 'The reserved slot is released and reminders have been stopped.',
        })
      } else if (type === 'reschedule') {
        const parsed = Number(newSlotId)
        if (!Number.isInteger(parsed) || parsed <= 0) {
          setModalError('Please enter a valid positive availability slot ID.')
          setBusy(false)
          return
        }
        await rescheduleMeeting(meeting.meetingId, user.role, {
          newSlotId: parsed,
          reason: note.trim(),
        })
        setOutcome({
          title: 'Meeting rescheduled',
          message: 'The other participant will be notified. Reminders follow the new booking.',
          extra: `Slot #${parsed}`,
        })
      }
      setActionModal(null)
      setRefresh((v) => v + 1)
    } catch (error) {
      setModalError(getApiErrorMessage(error, 'Could not complete this meeting action.'))
    } finally {
      setBusy(false)
    }
  }

  const visibleMeetings = selectedDate
    ? state.meetings.filter((m) => m.slotDate === selectedDate)
    : state.meetings

  const pad2 = (n) => String(n).padStart(2, '0')

  return (
    <div className="dashboard-page" style={{ display: 'grid', gap: '1.15rem' }}>
      {/* Lavender Hero Header */}
      <header
        style={{
          background: 'linear-gradient(125deg, #f5f3ff 0%, #ede9fe 65%, #e9d5ff 100%)',
          border: '1px solid #ddd6fe',
          borderRadius: '1.25rem',
          padding: '2rem 2.25rem',
          display: 'flex',
          flexWrap: 'wrap',
          justifyContent: 'space-between',
          alignItems: 'flex-end',
          gap: '1rem',
        }}
      >
        <div style={{ display: 'grid', gap: '0.5rem' }}>
          <span
            style={{
              justifySelf: 'start',
              background: '#ffffff',
              color: '#5b21b6',
              border: '1px solid #ddd6fe',
              borderRadius: '999px',
              padding: '0.25rem 0.8rem',
              fontSize: '0.78rem',
              fontWeight: 600,
            }}
          >
            ✦ My academic schedule
          </span>
          <h1 style={{ margin: 0, fontSize: 'clamp(1.85rem, 3.2vw, 2.5rem)', lineHeight: 1.08, color: '#0f172a', letterSpacing: '-0.02em' }}>
            Faculty <span style={{ color: '#6d28d9' }}>Appointments</span>
          </h1>
          <p style={{ margin: 0, color: '#475569', fontSize: '0.94rem', maxWidth: '460px' }}>
            {isFaculty
              ? 'Review, reschedule, or manage student meeting requests.'
              : 'Track and manage your meetings with faculty.'}
          </p>
        </div>

        <div style={{ display: 'inline-flex', background: '#ffffff', border: '1px solid #e2e8f0', borderRadius: '0.7rem', padding: '0.2rem', gap: '0.2rem' }}>
          <button
            type="button"
            onClick={() => { setViewMode('list'); setSelectedDate('') }}
            style={{
              display: 'inline-flex',
              alignItems: 'center',
              gap: '0.35rem',
              padding: '0.42rem 0.85rem',
              borderRadius: '0.5rem',
              border: 'none',
              background: viewMode === 'list' ? '#ede9fe' : 'transparent',
              color: viewMode === 'list' ? '#5b21b6' : '#475569',
              fontWeight: 600,
              fontSize: '0.84rem',
              cursor: 'pointer',
            }}
          >
            <List size={15} /> List
          </button>
          <button
            type="button"
            onClick={() => setViewMode('calendar')}
            style={{
              display: 'inline-flex',
              alignItems: 'center',
              gap: '0.35rem',
              padding: '0.42rem 0.85rem',
              borderRadius: '0.5rem',
              border: 'none',
              background: viewMode === 'calendar' ? '#ede9fe' : 'transparent',
              color: viewMode === 'calendar' ? '#5b21b6' : '#475569',
              fontWeight: 600,
              fontSize: '0.84rem',
              cursor: 'pointer',
            }}
          >
            <CalendarRange size={15} /> Calendar
          </button>
        </div>
      </header>

      {/* 4 KPI Stat Cards */}
      <section style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(170px, 1fr))', gap: '0.85rem' }}>
        {[
          { label: 'Total', value: pad2(counts.total), bg: '#ede9fe', color: '#6d28d9' },
          { label: 'Approved', value: pad2(counts.approved), bg: '#dcfce7', color: '#15803d' },
          { label: 'Pending', value: pad2(counts.pending), bg: '#fef3c7', color: '#b45309' },
          { label: 'Other', value: pad2(counts.other), bg: '#f1f5f9', color: '#475569' },
        ].map((stat) => (
          <div
            key={stat.label}
            style={{
              background: '#ffffff',
              border: '1px solid #e2e8f0',
              borderRadius: '0.9rem',
              padding: '0.85rem 1rem',
              display: 'flex',
              alignItems: 'center',
              gap: '0.75rem',
            }}
          >
            <span style={{ width: '2.1rem', height: '2.1rem', borderRadius: '0.6rem', background: stat.bg, color: stat.color, display: 'grid', placeItems: 'center', fontWeight: 800 }}>
              ●
            </span>
            <div>
              <div style={{ fontSize: '0.74rem', color: '#64748b' }}>{stat.label}</div>
              <div style={{ fontSize: '1.35rem', fontWeight: 800, color: '#0f172a' }}>{stat.value}</div>
            </div>
          </div>
        ))}
      </section>

      {state.error && (
        <p className="faculty-directory-error" role="alert">
          <AlertCircle size={17} /> {state.error}
          <button className="faculty-directory-retry" onClick={() => setRefresh((v) => v + 1)} type="button">Retry</button>
        </p>
      )}

      {isLoading ? (
        <div className="faculty-directory-state"><LoaderCircle className="spinner" size={22} /> Loading appointments...</div>
      ) : (
        <>
          {viewMode === 'calendar' && (
            <div style={{ display: 'grid', gridTemplateColumns: 'minmax(0, 1fr) 280px', gap: '1rem', alignItems: 'start' }}>
              <AppointmentCalendar
                meetings={state.meetings}
                selectedDate={selectedDate}
                onSelectDate={setSelectedDate}
              />
              <aside style={{ background: '#ffffff', border: '1px solid #e2e8f0', borderRadius: '1rem', padding: '1rem', display: 'grid', gap: '0.75rem' }}>
                <div>
                  <div style={{ fontSize: '0.7rem', fontWeight: 700, color: '#6d28d9', letterSpacing: '0.05em' }}>
                    ON YOUR SCHEDULE
                  </div>
                  <h2 style={{ margin: '0.1rem 0 0', fontSize: '1.05rem', color: '#0f172a' }}>Month overview</h2>
                  <p style={{ margin: '0.1rem 0 0', fontSize: '0.78rem', color: '#64748b' }}>
                    {state.meetings.length} appointments scheduled
                  </p>
                </div>
                {state.meetings.slice(0, 4).map((m) => {
                  const s = STATUS_STYLE[m.status] ?? STATUS_STYLE.CANCELLED
                  return (
                    <div key={m.meetingId} style={{ background: '#f8fafc', border: '1px solid #e2e8f0', borderRadius: '0.75rem', padding: '0.65rem 0.75rem', display: 'grid', gap: '0.2rem' }}>
                      <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', gap: '0.4rem' }}>
                        <span style={{ fontSize: '0.7rem', color: '#64748b' }}>
                          {formatDate(m.slotDate)} · {formatTime(m.startTime)}
                        </span>
                        <span style={{ fontSize: '0.66rem', fontWeight: 700, padding: '0.1rem 0.45rem', borderRadius: '999px', background: s.bg, color: s.color }}>
                          {s.label}
                        </span>
                      </div>
                      <strong style={{ fontSize: '0.84rem', color: '#0f172a' }}>{m.purpose}</strong>
                      <span style={{ fontSize: '0.74rem', color: '#64748b' }}>
                        {isFaculty ? m.studentName : m.facultyName}
                      </span>
                    </div>
                  )
                })}
                <div style={{ fontSize: '0.76rem', color: '#5b21b6', background: '#f5f3ff', borderRadius: '0.6rem', padding: '0.5rem 0.65rem', display: 'flex', alignItems: 'center', gap: '0.35rem' }}>
                  <CalendarDays size={13} /> Select a date to view its agenda.
                </div>
              </aside>
            </div>
          )}

          <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center' }}>
            <h2 style={{ margin: 0, fontSize: '1.15rem', color: '#0f172a' }}>
              {selectedDate ? `Appointments on ${formatDate(selectedDate)}` : 'Upcoming Appointments'}
            </h2>
            <span style={{ fontSize: '0.76rem', fontWeight: 700, padding: '0.2rem 0.6rem', borderRadius: '999px', background: '#ede9fe', color: '#5b21b6' }}>
              {visibleMeetings.length} {visibleMeetings.length === 1 ? 'meeting' : 'meetings'}
            </span>
          </div>

          {visibleMeetings.length === 0 ? (
            <div className="faculty-directory-state faculty-directory-empty">
              <CalendarDays size={26} />
              <h3>No meeting requests</h3>
              <p>New meeting requests and their status will appear here.</p>
            </div>
          ) : (
            <section style={{ display: 'grid', gap: '0.8rem' }}>
              {visibleMeetings.map((meeting) => {
                const md = formatMonthDay(meeting.slotDate)
                const s = STATUS_STYLE[meeting.status] ?? STATUS_STYLE.CANCELLED
                const canStudentModify = !isFaculty && (meeting.status === 'PENDING' || meeting.status === 'APPROVED')
                const canFacultyModifyApproved = isFaculty && meeting.status === 'APPROVED'
                return (
                  <article
                    key={meeting.meetingId}
                    style={{
                      background: '#ffffff',
                      border: '1px solid #e2e8f0',
                      borderRadius: '0.95rem',
                      padding: '1rem 1.2rem',
                      display: 'grid',
                      gap: '0.6rem',
                    }}
                  >
                    <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'flex-start', gap: '0.75rem' }}>
                      <div style={{ display: 'flex', gap: '0.85rem', alignItems: 'flex-start' }}>
                        <div style={{ width: '3rem', height: '3.2rem', borderRadius: '0.7rem', background: '#ede9fe', color: '#5b21b6', display: 'grid', placeItems: 'center', alignContent: 'center', flexShrink: 0 }}>
                          <span style={{ fontSize: '0.62rem', fontWeight: 700 }}>{md.month}</span>
                          <span style={{ fontSize: '1.1rem', fontWeight: 800, lineHeight: 1 }}>{md.day}</span>
                        </div>
                        <div>
                          <h3 style={{ margin: 0, fontSize: '1rem', color: '#0f172a' }}>{meeting.purpose}</h3>
                          <div style={{ fontSize: '0.82rem', color: '#64748b' }}>
                            {isFaculty ? meeting.studentName : meeting.facultyName}
                          </div>
                        </div>
                      </div>
                      <span style={{ fontSize: '0.74rem', fontWeight: 700, padding: '0.2rem 0.65rem', borderRadius: '999px', background: s.bg, color: s.color }}>
                        {s.label}
                      </span>
                    </div>

                    <div style={{ display: 'flex', flexWrap: 'wrap', gap: '0.9rem', fontSize: '0.8rem', color: '#475569' }}>
                      <span style={{ display: 'inline-flex', alignItems: 'center', gap: '0.3rem' }}>
                        <Clock3 size={13} /> {formatTime(meeting.startTime)} – {formatTime(meeting.endTime)}
                      </span>
                      {meeting.locationNote && (
                        <span style={{ display: 'inline-flex', alignItems: 'center', gap: '0.3rem' }}>
                          <MapPin size={13} /> {meeting.locationNote}
                        </span>
                      )}
                    </div>

                    {meeting.details && <p style={{ margin: 0, fontSize: '0.86rem', color: '#334155' }}>{meeting.details}</p>}

                    <div style={{ display: 'flex', flexWrap: 'wrap', justifyContent: 'space-between', alignItems: 'center', gap: '0.6rem', paddingTop: '0.55rem', borderTop: '1px solid #f1f5f9' }}>
                      <span style={{ fontSize: '0.78rem', color: '#64748b' }}>
                        ● {meeting.responseNote || (meeting.status === 'PENDING' ? 'Awaiting faculty response.' : 'Updated on CampusConnect.')}
                      </span>

                      <div style={{ display: 'flex', gap: '0.45rem', flexWrap: 'wrap' }}>
                        {isFaculty && meeting.status === 'PENDING' && (
                          <>
                            <button type="button" onClick={() => openModal('accept', meeting)} style={{ padding: '0.35rem 0.8rem', borderRadius: '0.5rem', border: 'none', background: '#6d28d9', color: '#fff', fontWeight: 600, fontSize: '0.8rem', cursor: 'pointer' }}>
                              Accept
                            </button>
                            <button type="button" onClick={() => openModal('reject', meeting)} style={{ padding: '0.35rem 0.8rem', borderRadius: '0.5rem', border: '1px solid #fecaca', background: '#fff', color: '#be123c', fontWeight: 600, fontSize: '0.8rem', cursor: 'pointer' }}>
                              Reject
                            </button>
                          </>
                        )}
                        {(canStudentModify || canFacultyModifyApproved) && (
                          <>
                            <button type="button" onClick={() => openModal('reschedule', meeting)} style={{ padding: '0.35rem 0.8rem', borderRadius: '0.5rem', border: '1px solid #ddd6fe', background: '#f5f3ff', color: '#5b21b6', fontWeight: 600, fontSize: '0.8rem', cursor: 'pointer' }}>
                              Reschedule
                            </button>
                            <button type="button" onClick={() => openModal('cancel', meeting)} style={{ padding: '0.35rem 0.8rem', borderRadius: '0.5rem', border: '1px solid #fecaca', background: '#fff', color: '#be123c', fontWeight: 600, fontSize: '0.8rem', cursor: 'pointer' }}>
                              Cancel
                            </button>
                          </>
                        )}
                      </div>
                    </div>
                  </article>
                )
              })}
            </section>
          )}
        </>
      )}

      {/* Action Modal (Flows 3-5) */}
      {actionModal && (
        <div role="dialog" aria-modal="true" style={{ position: 'fixed', inset: 0, background: 'rgba(15, 23, 42, 0.48)', display: 'grid', placeItems: 'center', padding: '1rem', zIndex: 100 }}>
          <form onSubmit={confirmAction} style={{ width: '100%', maxWidth: '440px', background: '#ffffff', borderRadius: '1rem', padding: '1.4rem', display: 'grid', gap: '0.85rem', boxShadow: '0 24px 60px rgba(15, 23, 42, 0.28)' }}>
            <span style={{ fontSize: '0.7rem', fontWeight: 700, letterSpacing: '0.06em', color: '#6d28d9' }}>
              APPOINTMENT ACTION
            </span>
            <h2 style={{ margin: 0, fontSize: '1.3rem', color: '#0f172a' }}>
              {actionModal.type === 'reschedule' && 'Reschedule meeting'}
              {actionModal.type === 'cancel' && 'Cancel meeting'}
              {actionModal.type === 'accept' && 'Accept request'}
              {actionModal.type === 'reject' && 'Reject request'}
            </h2>
            <p style={{ margin: 0, fontSize: '0.84rem', color: '#64748b' }}>
              {actionModal.type === 'reschedule' && 'Choose another open slot. Availability is checked before the change is saved.'}
              {actionModal.type === 'cancel' && 'This releases the reserved slot and stops reminders for this meeting. The other participant will be notified.'}
              {actionModal.type === 'accept' && 'Approve this request and notify the student that the appointment is confirmed.'}
              {actionModal.type === 'reject' && 'Decline this request and notify the student. Include a reason if you want to share more context.'}
            </p>
            <div style={{ background: '#f8fafc', border: '1px solid #e2e8f0', borderRadius: '0.65rem', padding: '0.65rem 0.85rem' }}>
              <strong style={{ display: 'block', fontSize: '0.88rem', color: '#0f172a' }}>{actionModal.meeting.purpose}</strong>
              <span style={{ fontSize: '0.78rem', color: '#64748b' }}>
                {formatDate(actionModal.meeting.slotDate)} · {formatTime(actionModal.meeting.startTime)} – {formatTime(actionModal.meeting.endTime)}
              </span>
            </div>

            {actionModal.type === 'reschedule' && (
              <label style={{ display: 'grid', gap: '0.3rem', fontSize: '0.82rem', fontWeight: 600 }}>
                Open slot ID
                <input
                  type="number"
                  min="1"
                  required
                  value={newSlotId}
                  onChange={(e) => setNewSlotId(e.target.value)}
                  placeholder="Enter open availability slot ID"
                  style={{ border: '1px solid #cbd5e1', borderRadius: '0.6rem', padding: '0.55rem 0.75rem' }}
                />
              </label>
            )}

            {actionModal.type !== 'accept' && (
              <label style={{ display: 'grid', gap: '0.3rem', fontSize: '0.82rem', fontWeight: 600 }}>
                Reason (optional)
                <textarea
                  rows={3}
                  maxLength={500}
                  value={note}
                  onChange={(e) => setNote(e.target.value)}
                  placeholder="Add a note for the other participant"
                  style={{ border: '1px solid #cbd5e1', borderRadius: '0.6rem', padding: '0.55rem 0.75rem' }}
                />
              </label>
            )}

            {modalError && <p style={{ margin: 0, fontSize: '0.8rem', color: '#dc2626' }}>{modalError}</p>}

            <div style={{ display: 'flex', justifyContent: 'flex-end', gap: '0.5rem', marginTop: '0.25rem' }}>
              <button type="button" onClick={() => setActionModal(null)} style={{ padding: '0.55rem 1rem', borderRadius: '0.6rem', border: '1px solid #cbd5e1', background: '#fff', fontWeight: 600, cursor: 'pointer' }}>
                {actionModal.type === 'cancel' ? 'Keep meeting' : 'Go back'}
              </button>
              <button
                type="submit"
                disabled={busy}
                style={{
                  padding: '0.55rem 1rem',
                  borderRadius: '0.6rem',
                  border: 'none',
                  background: actionModal.type === 'cancel' || actionModal.type === 'reject' ? '#be123c' : '#6d28d9',
                  color: '#fff',
                  fontWeight: 700,
                  cursor: 'pointer',
                }}
              >
                {busy ? 'Saving...' : actionModal.type === 'reschedule' ? 'Confirm new time' : actionModal.type === 'cancel' ? 'Cancel meeting' : actionModal.type === 'accept' ? 'Accept request' : 'Reject request'}
              </button>
            </div>
          </form>
        </div>
      )}

      {/* Outcome Modal */}
      {outcome && (
        <div role="dialog" aria-modal="true" style={{ position: 'fixed', inset: 0, background: 'rgba(15, 23, 42, 0.48)', display: 'grid', placeItems: 'center', padding: '1rem', zIndex: 100 }}>
          <div style={{ width: '100%', maxWidth: '380px', background: '#ffffff', borderRadius: '1rem', padding: '1.5rem', display: 'grid', gap: '0.65rem', boxShadow: '0 24px 60px rgba(15, 23, 42, 0.28)' }}>
            <span style={{ width: '2.2rem', height: '2.2rem', borderRadius: '0.6rem', background: '#dcfce7', color: '#15803d', display: 'grid', placeItems: 'center' }}>
              {outcome.title.includes('cancelled') ? <Check size={18} /> : <CheckCircle2 size={18} />}
            </span>
            <h2 style={{ margin: 0, fontSize: '1.25rem', color: '#0f172a' }}>{outcome.title}</h2>
            <p style={{ margin: 0, fontSize: '0.86rem', color: '#64748b' }}>{outcome.message}</p>
            {outcome.extra && <strong style={{ fontSize: '0.82rem', color: '#5b21b6' }}>{outcome.extra}</strong>}
            <div>
              <button type="button" onClick={() => setOutcome(null)} style={{ padding: '0.5rem 1.15rem', borderRadius: '0.6rem', border: 'none', background: '#ede9fe', color: '#5b21b6', fontWeight: 700, cursor: 'pointer' }}>
                Done
              </button>
            </div>
          </div>
        </div>
      )}
    </div>
  )
}
