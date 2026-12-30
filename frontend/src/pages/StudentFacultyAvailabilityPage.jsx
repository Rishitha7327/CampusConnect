import { useEffect, useState } from 'react'
import {
  AlertCircle,
  ArrowRight,
  CalendarDays,
  ChevronLeft,
  ChevronRight,
  Clock3,
  LoaderCircle,
  MapPin,
  Search,
} from 'lucide-react'
import { Link, useSearchParams } from 'react-router-dom'
import { getApiErrorMessage } from '../services/authErrors.js'
import { listFacultyAvailability } from '../services/facultyAvailability.js'
import { getFacultyProfile, listFaculty } from '../services/facultyDirectory.js'
import { requestMeeting } from '../services/workspace.js'

const FACULTY_PAGE_SIZE = 50

function localDateString(date) {
  const year = date.getFullYear()
  const month = String(date.getMonth() + 1).padStart(2, '0')
  const day = String(date.getDate()).padStart(2, '0')
  return `${year}-${month}-${day}`
}

function formatTime(value) {
  return typeof value === 'string' ? value.slice(0, 5) : ''
}

function statusLabel(status) {
  if (status === 'BOOKED') return 'Booked'
  if (status === 'UNAVAILABLE') return 'Unavailable'
  return 'Available'
}

export default function StudentFacultyAvailabilityPage() {
  const [searchParams, setSearchParams] = useSearchParams()
  const facultyId = searchParams.get('facultyId') ?? ''
  const [facultySearch, setFacultySearch] = useState('')
  const [facultyPage, setFacultyPage] = useState(0)
  const [directoryRefreshKey, setDirectoryRefreshKey] = useState(0)
  const [directoryState, setDirectoryState] = useState({
    key: null,
    directory: null,
    error: '',
  })
  const [date, setDate] = useState(() => localDateString(new Date()))
  const [refreshKey, setRefreshKey] = useState(0)
  const [availabilityState, setAvailabilityState] = useState({
    key: null,
    slots: null,
    error: '',
  })
  const [profileState, setProfileState] = useState({ key: null, profile: null, error: '' })
  const [requestSlotId, setRequestSlotId] = useState(null)
  const [meetingPurpose, setMeetingPurpose] = useState('')
  const [meetingDetails, setMeetingDetails] = useState('')
  const [meetingAction, setMeetingAction] = useState({ busy: false, error: '', success: '' })
  const directoryKey = JSON.stringify([facultySearch, facultyPage, directoryRefreshKey])
  const isDirectoryLoading = directoryState.key !== directoryKey
  const directory = isDirectoryLoading ? null : directoryState.directory
  const directoryError = isDirectoryLoading ? '' : directoryState.error
  const validFacultyId = /^[1-9]\d*$/.test(facultyId)
  const availabilityKey = `${facultyId}:${date}:${refreshKey}`
  const isAvailabilityLoading = validFacultyId && Boolean(date) && availabilityState.key !== availabilityKey
  const availability = isAvailabilityLoading ? null : availabilityState.slots
  const availabilityError = isAvailabilityLoading ? '' : availabilityState.error
  const isProfileLoading = validFacultyId && profileState.key !== facultyId
  const profileError = isProfileLoading ? '' : profileState.error
  const profile = isProfileLoading ? null : profileState.profile
  const [today] = useState(() => localDateString(new Date()))
  const isPastDate = Boolean(date && date < today)

  useEffect(() => {
    const controller = new AbortController()
    listFaculty(
      {
        page: facultyPage,
        size: FACULTY_PAGE_SIZE,
        search: facultySearch,
        departmentId: '',
        hasCabin: null,
      },
      controller.signal,
    )
      .then((result) => {
        if (facultyPage > 0 && facultyPage >= result.totalPages) {
          setFacultyPage(Math.max(0, result.totalPages - 1))
          return
        }
        setDirectoryState({ key: directoryKey, directory: result, error: '' })
      })
      .catch((error) => {
        if (!controller.signal.aborted) {
          setDirectoryState({
            key: directoryKey,
            directory: null,
            error: getApiErrorMessage(
              error,
              error instanceof Error ? error.message : 'The faculty list could not be loaded.',
            ),
          })
        }
      })
    return () => controller.abort()
  }, [directoryKey, directoryRefreshKey, facultyPage, facultySearch])

  useEffect(() => {
    if (!validFacultyId || !date || date < today) {
      return undefined
    }
    const controller = new AbortController()
    listFacultyAvailability(facultyId, date, controller.signal)
      .then((slots) => setAvailabilityState({ key: availabilityKey, slots, error: '' }))
      .catch((error) => {
        if (!controller.signal.aborted) {
          setAvailabilityState({
            key: availabilityKey,
            slots: null,
            error: getApiErrorMessage(
              error,
              error instanceof Error ? error.message : 'Availability could not be loaded.',
            ),
          })
        }
      })
    return () => controller.abort()
  }, [availabilityKey, date, facultyId, today, validFacultyId])

  useEffect(() => {
    if (!validFacultyId) {
      return undefined
    }
    const controller = new AbortController()
    getFacultyProfile(facultyId, controller.signal)
      .then((result) => setProfileState({ key: facultyId, profile: result, error: '' }))
      .catch((error) => {
        if (!controller.signal.aborted) {
          setProfileState({
            key: facultyId,
            profile: null,
            error: getApiErrorMessage(
              error,
              error instanceof Error ? error.message : 'The faculty profile could not be loaded.',
            ),
          })
        }
      })
    return () => controller.abort()
  }, [facultyId, validFacultyId])

  function selectFaculty(value) {
    const nextParams = new URLSearchParams(searchParams)
    if (value) {
      nextParams.set('facultyId', value)
    } else {
      nextParams.delete('facultyId')
    }
    setSearchParams(nextParams)
    setAvailabilityState({ key: null, slots: null, error: '' })
    setProfileState({ key: null, profile: null, error: '' })
  }

  async function submitMeetingRequest(event) {
    event.preventDefault()
    if (!requestSlotId || !meetingPurpose.trim() || isPastDate) return
    setMeetingAction({ busy: true, error: '', success: '' })
    try {
      await requestMeeting({
        slotId: requestSlotId,
        purpose: meetingPurpose.trim(),
        details: meetingDetails.trim(),
      })
      setMeetingAction({ busy: false, error: '', success: 'Your meeting request was sent.' })
      setRequestSlotId(null)
      setMeetingPurpose('')
      setMeetingDetails('')
      setRefreshKey((value) => value + 1)
    } catch (error) {
      setMeetingAction({
        busy: false,
        error: getApiErrorMessage(error, 'The meeting request could not be sent.'),
        success: '',
      })
    }
  }

  const selectedIsOnPage = directory?.faculty.some(
    (faculty) => String(faculty.facultyId) === facultyId,
  )

  return (
    <div className="dashboard-page availability-page student-availability-page">
      <header className="dashboard-page-heading">
        <div>
          <span className="dashboard-overline">STUDENT WORKSPACE</span>
          <h1>Faculty Availability</h1>
          <p>Choose a faculty member and date to view published availability.</p>
        </div>
      </header>

      <section aria-label="Select faculty and date" className="availability-selection-card">
        <label className="availability-selection-card__search">
          <span>Find a faculty member</span>
          <span className="faculty-directory-search">
            <Search aria-hidden="true" size={17} />
            <input
              autoComplete="off"
              onChange={(event) => {
                setFacultySearch(event.target.value)
                setFacultyPage(0)
              }}
              placeholder="Search by faculty name..."
              type="search"
              value={facultySearch}
            />
          </span>
        </label>

        <label>
          <span>Faculty member</span>
          <select
            disabled={isDirectoryLoading || Boolean(directoryError)}
            onChange={(event) => selectFaculty(event.target.value)}
            value={facultyId}
          >
            <option value="">Select faculty</option>
            {facultyId && !selectedIsOnPage && (
              <option value={facultyId}>
                {profile?.name || 'Selected faculty'}
              </option>
            )}
            {(directory?.faculty ?? []).map((faculty) => (
              <option key={faculty.facultyId} value={faculty.facultyId}>
                {faculty.name}{faculty.departmentName ? ` — ${faculty.departmentName}` : ''}
              </option>
            ))}
          </select>
          {!isDirectoryLoading && !directoryError && directory?.faculty.length === 0 && (
            <small className="availability-selection-card__empty">
              No active faculty matched this search.
            </small>
          )}
        </label>

        <label>
          <span>Availability date</span>
          <input
            onChange={(event) => setDate(event.target.value)}
            type="date"
            min={today}
            value={date}
          />
        </label>

        {(directory?.faculty ?? []).length > 0 && (
          <div style={{ gridColumn: '1 / -1', display: 'grid', gap: '0.45rem', paddingTop: '0.25rem' }}>
            <span style={{ fontSize: '0.78rem', fontWeight: 600, color: '#475569' }}>
              Quick picks
            </span>
            <div style={{ display: 'flex', flexWrap: 'wrap', gap: '0.45rem' }}>
              {(directory?.faculty ?? []).slice(0, 6).map((faculty) => {
                const active = String(faculty.facultyId) === facultyId
                return (
                  <button
                    key={faculty.facultyId}
                    type="button"
                    onClick={() => selectFaculty(String(faculty.facultyId))}
                    style={{
                      padding: '0.35rem 0.85rem',
                      borderRadius: '999px',
                      border: active ? '1px solid #6d28d9' : '1px solid #ddd6fe',
                      background: active ? '#6d28d9' : '#f5f3ff',
                      color: active ? '#ffffff' : '#5b21b6',
                      fontSize: '0.82rem',
                      fontWeight: 600,
                      cursor: 'pointer',
                    }}
                  >
                    {faculty.name}
                  </button>
                )
              })}
            </div>
          </div>
        )}

        {directory?.totalPages > 1 && (
          <div className="availability-directory-pagination">
            <button
              className="faculty-page-button"
              disabled={facultyPage <= 0 || isDirectoryLoading}
              onClick={() => setFacultyPage((current) => Math.max(0, current - 1))}
              type="button"
            >
              Previous faculty
            </button>
            <span>Page {directory.page + 1} of {directory.totalPages}</span>
            <button
              className="faculty-page-button"
              disabled={facultyPage + 1 >= directory.totalPages || isDirectoryLoading}
              onClick={() => setFacultyPage((current) => current + 1)}
              type="button"
            >
              More faculty
            </button>
          </div>
        )}
      </section>

      {/* Horizontal 7-day week strip */}
      <section
        aria-label="Week calendar strip"
        style={{
          background: '#ffffff',
          border: '1px solid #e9e5ff',
          borderRadius: '1rem',
          padding: '1rem 1.25rem',
          marginBottom: '1rem',
          boxShadow: '0 6px 20px rgba(91, 33, 182, 0.06)',
        }}
      >
        {(() => {
          const anchor = date ? new Date(`${date}T00:00:00`) : new Date()
          const dayOfWeek = (anchor.getDay() + 6) % 7
          const monday = new Date(anchor)
          monday.setDate(anchor.getDate() - dayOfWeek)
          const monthTitle = new Intl.DateTimeFormat(undefined, { month: 'long', year: 'numeric' }).format(anchor)
          const days = Array.from({ length: 7 }, (_, i) => {
            const d = new Date(monday)
            d.setDate(monday.getDate() + i)
            return d
          })
          const shiftWeek = (offsetDays) => {
            const next = new Date(anchor)
            next.setDate(anchor.getDate() + offsetDays)
            const nextKey = localDateString(next)
            setDate(nextKey < today ? today : nextKey)
          }
          return (
            <>
              <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: '0.85rem' }}>
                <strong style={{ fontSize: '0.96rem', color: '#0f172a' }}>{monthTitle}</strong>
                <div style={{ display: 'flex', gap: '0.35rem' }}>
                  <button
                    type="button"
                    aria-label="Previous week"
                    onClick={() => shiftWeek(-7)}
                    style={{ border: '1px solid #e2e8f0', background: '#fff', borderRadius: '0.5rem', padding: '0.3rem 0.45rem', cursor: 'pointer', display: 'grid', placeItems: 'center' }}
                  >
                    <ChevronLeft size={15} />
                  </button>
                  <button
                    type="button"
                    aria-label="Next week"
                    onClick={() => shiftWeek(7)}
                    style={{ border: '1px solid #e2e8f0', background: '#fff', borderRadius: '0.5rem', padding: '0.3rem 0.45rem', cursor: 'pointer', display: 'grid', placeItems: 'center' }}
                  >
                    <ChevronRight size={15} />
                  </button>
                </div>
              </div>
              <div style={{ display: 'grid', gridTemplateColumns: 'repeat(7, minmax(0, 1fr))', gap: '0.45rem' }}>
                {days.map((d) => {
                  const key = localDateString(d)
                  const active = key === date
                  const disabled = key < today
                  const weekday = new Intl.DateTimeFormat(undefined, { weekday: 'short' }).format(d)
                  return (
                    <button
                      key={key}
                      type="button"
                      disabled={disabled}
                      onClick={() => setDate(key)}
                      style={{
                        padding: '0.6rem 0.35rem',
                        borderRadius: '0.75rem',
                        border: active ? '1px solid #6d28d9' : '1px solid transparent',
                        background: active ? '#6d28d9' : disabled ? '#f8fafc' : '#f5f3ff',
                        color: active ? '#ffffff' : disabled ? '#94a3b8' : '#1e293b',
                        cursor: disabled ? 'not-allowed' : 'pointer',
                        display: 'grid',
                        justifyItems: 'center',
                        gap: '0.15rem',
                      }}
                    >
                      <span style={{ fontSize: '0.74rem', fontWeight: 500, opacity: active ? 0.9 : 0.75 }}>{weekday}</span>
                      <span style={{ fontSize: '1rem', fontWeight: 700 }}>{d.getDate()}</span>
                    </button>
                  )
                })}
              </div>
            </>
          )
        })()}
      </section>

      {directoryError && (
        <div className="faculty-directory-error" role="alert">
          <AlertCircle aria-hidden="true" size={17} />
          <span>{directoryError}</span>
          <button
            className="faculty-directory-retry"
            onClick={() => setDirectoryRefreshKey((current) => current + 1)}
            type="button"
          >
            Retry
          </button>
        </div>
      )}

      {validFacultyId && profile && (
        <section className="availability-selected-faculty">
          <div>
            <span className="faculty-directory-kicker">SELECTED FACULTY</span>
            <h2>{profile.name}</h2>
            <p>{[profile.designation, profile.departmentName].filter(Boolean).join(' · ')}</p>
          </div>
          <Link className="faculty-back-button" to="/student/faculty">
            Faculty Directory
            <ArrowRight aria-hidden="true" size={15} />
          </Link>
        </section>
      )}

      {validFacultyId && profileError && (
        <div className="faculty-directory-error" role="alert">
          <AlertCircle aria-hidden="true" size={17} />
          <span>{profileError}</span>
        </div>
      )}

      {!facultyId ? (
        <section className="faculty-directory-state faculty-directory-empty">
          <span className="faculty-directory-empty__icon">
            <CalendarDays aria-hidden="true" size={25} />
          </span>
          <h2>Select a faculty member</h2>
          <p>Search and select a faculty member to view their availability for a date.</p>
        </section>
      ) : !validFacultyId ? (
        <section className="faculty-directory-state faculty-directory-state--error" role="alert">
          <AlertCircle aria-hidden="true" size={22} />
          <h2>Invalid faculty selection</h2>
          <p>Select a faculty member from the list to view availability.</p>
        </section>
      ) : !date ? (
        <section className="faculty-directory-state faculty-directory-empty">
          <span className="faculty-directory-empty__icon">
            <CalendarDays aria-hidden="true" size={25} />
          </span>
          <h2>Select a date</h2>
          <p>Choose a date to view the faculty member's published availability.</p>
        </section>
      ) : isPastDate ? (
        <section className="faculty-directory-state faculty-directory-state--error" role="alert">
          <AlertCircle aria-hidden="true" size={22} />
          <h2>Choose a current or future date</h2>
          <p>Availability and meeting requests cannot be viewed for past dates.</p>
        </section>
      ) : isAvailabilityLoading || isProfileLoading ? (
        <section aria-live="polite" className="faculty-directory-state">
          <LoaderCircle aria-hidden="true" className="spinner" size={22} />
          Loading faculty availability...
        </section>
      ) : availabilityError ? (
        <section className="faculty-directory-state faculty-directory-state--error" role="alert">
          <AlertCircle aria-hidden="true" size={23} />
          <h2>Availability unavailable</h2>
          <p>{availabilityError}</p>
          <button
            className="faculty-button faculty-button--primary"
            onClick={() => setRefreshKey((current) => current + 1)}
            type="button"
          >
            Retry
          </button>
        </section>
      ) : availability?.length === 0 ? (
        <section className="faculty-directory-state faculty-directory-empty">
          <span className="faculty-directory-empty__icon">
            <CalendarDays aria-hidden="true" size={25} />
          </span>
          <h2>No availability published</h2>
          <p>This faculty member has no availability slots for the selected date.</p>
        </section>
      ) : availability && (
        <section aria-label="Faculty availability slots" className="student-availability-slots">
          {meetingAction.success && <p className="workspace-success" role="status">{meetingAction.success}</p>}
          {meetingAction.error && <p className="faculty-directory-error" role="alert">{meetingAction.error}</p>}
          {availability.map((slot) => (
            <article className="student-availability-slot" key={slot.slotId}>
              <div className="student-availability-slot__time">
                <Clock3 aria-hidden="true" size={17} />
                <strong>{formatTime(slot.startTime)} – {formatTime(slot.endTime)}</strong>
              </div>
              {slot.locationNote && (
                <span className="student-availability-slot__location">
                  <MapPin aria-hidden="true" size={14} />
                  {slot.locationNote}
                </span>
              )}
              <span className={`availability-status availability-status--${slot.status.toLowerCase()}`}>
                {statusLabel(slot.status)}
              </span>
              {slot.status === 'AVAILABLE' && (
                requestSlotId === slot.slotId ? (
                  <form className="workspace-form availability-request-form" onSubmit={submitMeetingRequest}>
                    <label>Meeting purpose<input maxLength={255} onChange={(event) => setMeetingPurpose(event.target.value)} required value={meetingPurpose} /></label>
                    <label>Details (optional)<textarea maxLength={5000} onChange={(event) => setMeetingDetails(event.target.value)} value={meetingDetails} /></label>
                    <div className="workspace-form__actions">
                      <button className="faculty-button faculty-button--primary" disabled={meetingAction.busy} type="submit">{meetingAction.busy ? 'Sending…' : 'Send request'}</button>
                      <button className="faculty-button faculty-button--secondary" onClick={() => setRequestSlotId(null)} type="button">Cancel</button>
                    </div>
                  </form>
                ) : (
                  <button className="faculty-button faculty-button--primary" onClick={() => {
                    setRequestSlotId(slot.slotId)
                    setMeetingAction({ busy: false, error: '', success: '' })
                  }} type="button">Request meeting</button>
                )
              )}
            </article>
          ))}
          <p className="student-availability-note">Requests are confirmed only after the faculty member accepts them.</p>
        </section>
      )}
    </div>
  )
}
