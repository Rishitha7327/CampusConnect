import { useEffect, useState } from 'react'
import {
  AlertCircle,
  ArrowLeft,
  ArrowRight,
  Building2,
  CalendarDays,
  ChevronLeft,
  ChevronRight,
  DoorOpen,
  LoaderCircle,
  MapPin,
  Search,
  SlidersHorizontal,
  UserRound,
  X,
} from 'lucide-react'
import { Link } from 'react-router-dom'
import FacultyAvatar from '../components/FacultyAvatar.jsx'
import { getApiErrorMessage } from '../services/authErrors.js'
import { getFacultyProfile, listFaculty } from '../services/facultyDirectory.js'

const PAGE_SIZE = 12

function locationParts(faculty) {
  return {
    building: faculty.cabinBuilding,
    floor: faculty.cabinFloor,
    room: faculty.cabinRoom,
    description: faculty.cabinDescription,
  }
}

function hasAssignedCabin(faculty) {
  return faculty.cabinAssigned === true
}

function CabinLocationDetails({ faculty, onBack }) {
  const cabin = locationParts(faculty)

  return (
    <div className="faculty-directory-detail">
      <div className="cabin-detail-navigation">
        <button className="faculty-back-button" onClick={onBack} type="button">
          <ArrowLeft aria-hidden="true" size={17} />
          Back to cabin locations
        </button>
        <Link className="faculty-back-button" to="/student/faculty">
          <UserRound aria-hidden="true" size={15} />
          Faculty Directory
        </Link>
      </div>

      <section aria-label="Faculty profile summary" className="faculty-detail-header">
        <FacultyAvatar faculty={faculty} large key={faculty.facultyId} />
        <div className="faculty-detail-header__identity">
          <span className="faculty-directory-kicker">FACULTY PROFILE</span>
          <h2>{faculty.name}</h2>
          <p>{faculty.designation}</p>
        </div>
        <Link
          className="faculty-contact-button"
          to={`/student/availability?facultyId=${encodeURIComponent(faculty.facultyId)}`}
        >
          <CalendarDays aria-hidden="true" size={16} />
          View availability
        </Link>
      </section>

      <section aria-labelledby="cabin-location-heading" className="faculty-detail-card">
        <div className="faculty-detail-card__heading">
          <div>
            <span className="faculty-directory-kicker">CAMPUS LOCATION</span>
            <h2 id="cabin-location-heading">Cabin location</h2>
          </div>
          <MapPin aria-hidden="true" className="faculty-detail-heading-icon" size={20} />
        </div>

        {hasAssignedCabin(faculty) ? (
          <>
            <dl className="faculty-detail-facts cabin-location-facts">
              <div>
                <dt>Department</dt>
                <dd>{faculty.departmentName || 'Not listed'}</dd>
              </div>
              <div>
                <dt>Building</dt>
                <dd>{cabin.building || 'Not listed'}</dd>
              </div>
              <div>
                <dt>Cabin / room number</dt>
                <dd><DoorOpen aria-hidden="true" size={15} />{cabin.room || 'Not listed'}</dd>
              </div>
              {cabin.floor && (
                <div>
                  <dt>Floor</dt>
                  <dd>{cabin.floor}</dd>
                </div>
              )}
              {cabin.description && (
                <div className="faculty-detail-fact--wide">
                  <dt>Directions / landmarks</dt>
                  <dd>{cabin.description}</dd>
                </div>
              )}
            </dl>
          </>
        ) : (
          <div className="cabin-unassigned-state">
            <Building2 aria-hidden="true" size={25} />
            <strong>No cabin is currently assigned</strong>
            <span>A cabin location has not been listed for this faculty member.</span>
          </div>
        )}
      </section>
    </div>
  )
}

export default function FacultyCabinLocationsPage() {
  const [search, setSearch] = useState('')
  const [departmentId, setDepartmentId] = useState('')
  const [cabinFilter, setCabinFilter] = useState('all')
  const [page, setPage] = useState(0)
  const [refreshKey, setRefreshKey] = useState(0)
  const [listState, setListState] = useState({ key: null, directory: null, error: '' })
  const [selectedFacultyId, setSelectedFacultyId] = useState(null)
  const [detailRefreshKey, setDetailRefreshKey] = useState(0)
  const [detailState, setDetailState] = useState({ key: null, faculty: null, error: '' })
  const requestKey = JSON.stringify([page, search, departmentId, cabinFilter, refreshKey])
  const isLoading = listState.key !== requestKey
  const directory = isLoading ? null : listState.directory
  const loadError = isLoading ? '' : listState.error
  const detailRequestKey = `${selectedFacultyId}:${detailRefreshKey}`
  const isDetailLoading = selectedFacultyId !== null && detailState.key !== detailRequestKey
  const detailError = isDetailLoading ? '' : detailState.error
  const selectedFaculty = isDetailLoading ? null : detailState.faculty
  const hasCabin = cabinFilter === 'assigned' ? true : cabinFilter === 'unassigned' ? false : null

  useEffect(() => {
    const controller = new AbortController()
    listFaculty(
      { page, size: PAGE_SIZE, search, departmentId, hasCabin },
      controller.signal,
    )
      .then((result) => {
        if (page > 0 && page >= result.totalPages) {
          setPage(Math.max(0, result.totalPages - 1))
          return
        }
        setListState({ key: requestKey, directory: result, error: '' })
      })
      .catch((error) => {
        if (!controller.signal.aborted) {
          setListState({
            key: requestKey,
            directory: null,
            error: getApiErrorMessage(
              error,
              error instanceof Error ? error.message : 'Cabin locations could not be loaded.',
            ),
          })
        }
      })
    return () => controller.abort()
  }, [departmentId, hasCabin, page, refreshKey, requestKey, search])

  useEffect(() => {
    if (selectedFacultyId === null) {
      return undefined
    }
    const controller = new AbortController()
    getFacultyProfile(selectedFacultyId, controller.signal)
      .then((faculty) => {
        setDetailState({ key: detailRequestKey, faculty, error: '' })
      })
      .catch((error) => {
        if (!controller.signal.aborted) {
          setDetailState({
            key: detailRequestKey,
            faculty: null,
            error: getApiErrorMessage(
              error,
              error instanceof Error ? error.message : 'The cabin location could not be loaded.',
            ),
          })
        }
      })
    return () => controller.abort()
  }, [detailRefreshKey, detailRequestKey, selectedFacultyId])

  function clearFilters() {
    setSearch('')
    setDepartmentId('')
    setCabinFilter('all')
    setPage(0)
    setRefreshKey((current) => current + 1)
  }

  function openFacultyLocation(facultyId) {
    setDetailState({ key: null, faculty: null, error: '' })
    setDetailRefreshKey((current) => current + 1)
    setSelectedFacultyId(facultyId)
  }

  const hasFilters = Boolean(search.trim() || departmentId || cabinFilter !== 'all')

  return (
    <div className="dashboard-page faculty-directory-page cabin-location-page">
      <header
        style={{
          background: 'linear-gradient(120deg, #eff6ff 0%, #e0ecff 65%, #f8fafc 100%)',
          border: '1px solid #dbeafe',
          borderRadius: '1.15rem',
          padding: '1.85rem 2.1rem',
          display: 'flex',
          flexWrap: 'wrap',
          alignItems: 'center',
          justifyContent: 'space-between',
          gap: '1.5rem',
          position: 'relative',
          overflow: 'hidden',
        }}
      >
        <div style={{ display: 'grid', gap: '0.45rem', position: 'relative', zIndex: 1 }}>
          <span
            style={{
              display: 'inline-flex',
              alignItems: 'center',
              gap: '0.35rem',
              fontSize: '0.74rem',
              fontWeight: 700,
              letterSpacing: '0.07em',
              textTransform: 'uppercase',
              color: '#1d4ed8',
            }}
          >
            <MapPin aria-hidden="true" size={14} />
            Campus Navigation
          </span>
          <h1 style={{ margin: 0, fontSize: 'clamp(1.7rem, 3vw, 2.25rem)', color: '#0f172a', letterSpacing: '-0.02em' }}>
            Faculty Cabin Locations
          </h1>
          <p style={{ margin: 0, color: '#475569', maxWidth: '460px', fontSize: '0.94rem' }}>
            Find faculty offices, check room numbers, and get directions across campus.
          </p>
        </div>
        <svg
          aria-hidden="true"
          viewBox="0 0 260 120"
          style={{ width: '240px', maxWidth: '100%', height: 'auto', opacity: 0.9, flexShrink: 0 }}
        >
          <rect x="10" y="18" width="54" height="36" rx="8" fill="#dbeafe" stroke="#bfdbfe" />
          <rect x="86" y="10" width="44" height="46" rx="8" fill="#dbeafe" stroke="#bfdbfe" />
          <rect x="166" y="14" width="68" height="42" rx="8" fill="#dbeafe" stroke="#bfdbfe" />
          <rect x="26" y="72" width="48" height="32" rx="8" fill="#dbeafe" stroke="#bfdbfe" />
          <rect x="98" y="68" width="58" height="36" rx="8" fill="#dbeafe" stroke="#bfdbfe" />
          <rect x="186" y="70" width="54" height="34" rx="8" fill="#dbeafe" stroke="#bfdbfe" />
          <path d="M50 88 H94 V50 H176 V34 H206" fill="none" stroke="#60a5fa" strokeWidth="2.5" strokeDasharray="5 5" />
          <circle cx="50" cy="88" r="5" fill="#ffffff" stroke="#1d4ed8" strokeWidth="2.5" />
          <circle cx="206" cy="34" r="10" fill="#2563eb" />
          <circle cx="206" cy="34" r="4" fill="#ffffff" />
        </svg>
      </header>

      {selectedFacultyId !== null ? (
        isDetailLoading ? (
          <section aria-live="polite" className="faculty-directory-state">
            <LoaderCircle aria-hidden="true" className="spinner" size={22} />
            Loading cabin location...
          </section>
        ) : detailError ? (
          <section className="faculty-directory-state faculty-directory-state--error" role="alert">
            <button
              className="faculty-back-button"
              onClick={() => setSelectedFacultyId(null)}
              type="button"
            >
              <ArrowLeft aria-hidden="true" size={17} />
              Back to cabin locations
            </button>
            <AlertCircle aria-hidden="true" size={23} />
            <h2>Location unavailable</h2>
            <p>{detailError}</p>
            <button
              className="faculty-button faculty-button--primary"
              onClick={() => setDetailRefreshKey((current) => current + 1)}
              type="button"
            >
              Retry
            </button>
          </section>
        ) : selectedFaculty ? (
          <CabinLocationDetails
            faculty={selectedFaculty}
            onBack={() => setSelectedFacultyId(null)}
          />
        ) : null
      ) : (
        <>
          <section aria-label="Cabin directory filters" className="faculty-directory-toolbar">
            <label className="faculty-directory-search">
              <Search aria-hidden="true" size={17} />
              <span className="visually-hidden">Search faculty by name</span>
              <input
                autoComplete="off"
                onChange={(event) => {
                  setSearch(event.target.value)
                  setPage(0)
                }}
                placeholder="Search by name, department, or room..."
                type="search"
                value={search}
              />
            </label>
            <label className="faculty-directory-filter">
              <SlidersHorizontal aria-hidden="true" size={16} />
              <span className="visually-hidden">Filter by department</span>
              <select
                onChange={(event) => {
                  setDepartmentId(event.target.value)
                  setPage(0)
                }}
                value={departmentId}
              >
                <option value="">All departments</option>
                {(directory?.departments ?? []).map((department) => (
                  <option key={department.departmentId} value={department.departmentId}>
                    {department.departmentName}
                  </option>
                ))}
              </select>
            </label>
            <label className="faculty-directory-filter cabin-directory-filter">
              <Building2 aria-hidden="true" size={16} />
              <span className="visually-hidden">Filter by cabin assignment</span>
              <select
                onChange={(event) => {
                  setCabinFilter(event.target.value)
                  setPage(0)
                }}
                value={cabinFilter}
              >
                <option value="all">All faculty</option>
                <option value="assigned">Cabin assigned</option>
                <option value="unassigned">No cabin assigned</option>
              </select>
            </label>
            <button
              className="faculty-button faculty-button--secondary"
              disabled={!hasFilters}
              onClick={clearFilters}
              type="button"
            >
              <X aria-hidden="true" size={15} />
              Clear filters
            </button>
          </section>

          {loadError && (
            <div className="faculty-directory-error" role="alert">
              <AlertCircle aria-hidden="true" size={17} />
              <span>{loadError}</span>
              <button
                className="faculty-directory-retry"
                onClick={() => setRefreshKey((current) => current + 1)}
                type="button"
              >
                Retry
              </button>
            </div>
          )}

          {isLoading ? (
            <section aria-live="polite" className="faculty-directory-state">
              <LoaderCircle aria-hidden="true" className="spinner" size={22} />
              Loading cabin locations...
            </section>
          ) : !loadError && directory?.faculty.length === 0 ? (
            <section className="faculty-directory-state faculty-directory-empty">
              <span className="faculty-directory-empty__icon">
                <MapPin aria-hidden="true" size={25} />
              </span>
              <h2>{hasFilters ? 'No matching faculty locations' : 'No faculty listed yet'}</h2>
              <p>
                {hasFilters
                  ? 'Try another name, department, or cabin filter.'
                  : 'There are no active faculty profiles available in the directory.'}
              </p>
              {hasFilters && (
                <button
                  className="faculty-button faculty-button--primary"
                  onClick={clearFilters}
                  type="button"
                >
                  Clear filters
                </button>
              )}
            </section>
          ) : !loadError && directory && (
            <>
              <div className="faculty-directory-results" style={{ alignItems: 'center', marginTop: '0.35rem' }}>
                <strong style={{ fontSize: '1.05rem', color: '#0f172a' }}>
                  Explore cabin locations
                </strong>
                <span style={{ fontSize: '0.84rem', color: '#64748b' }}>
                  Showing {directory.faculty.length === 0 ? 0 : directory.page * PAGE_SIZE + 1}–{directory.page * PAGE_SIZE + directory.faculty.length} of {directory.totalElements} faculty
                </span>
              </div>

              <section aria-label="Faculty cabin locations" className="cabin-grid">
                {directory.faculty.map((faculty) => (
                  <button
                    key={faculty.facultyId}
                    type="button"
                    onClick={() => openFacultyLocation(faculty.facultyId)}
                    className="cabin-card"
                    style={{
                      textAlign: 'left',
                      width: '100%',
                      cursor: 'pointer',
                      display: 'grid',
                      gap: '0.7rem',
                    }}
                  >
                    <div style={{ display: 'flex', alignItems: 'center', justifyContent: 'space-between', gap: '0.75rem' }}>
                      <div style={{ display: 'flex', alignItems: 'center', gap: '0.75rem', minWidth: 0 }}>
                        <FacultyAvatar faculty={faculty} key={faculty.facultyId} />
                        <div style={{ minWidth: 0 }}>
                          <div style={{ fontWeight: 700, fontSize: '0.98rem', color: '#1e3a8a', whiteSpace: 'nowrap', overflow: 'hidden', textOverflow: 'ellipsis' }}>
                            {faculty.name}
                          </div>
                          <div style={{ fontSize: '0.82rem', color: '#64748b' }}>
                            {faculty.designation}
                          </div>
                        </div>
                      </div>
                      <ChevronRight aria-hidden="true" size={18} color="#2563eb" style={{ flexShrink: 0 }} />
                    </div>

                    <div
                      className="cabin-card__location"
                      style={{
                        display: 'flex',
                        alignItems: 'center',
                        gap: '0.65rem',
                        marginTop: 0,
                      }}
                    >
                      <MapPin aria-hidden="true" size={17} color="#1d4ed8" style={{ flexShrink: 0 }} />
                      {hasAssignedCabin(faculty) ? (
                        <div>
                          <div style={{ fontWeight: 700, fontSize: '0.86rem', color: '#1e40af' }}>
                            {faculty.cabinBuilding || 'Campus Block'}
                          </div>
                          <div style={{ fontSize: '0.78rem', color: '#475569' }}>
                            {[
                              faculty.cabinFloor ? `Floor ${faculty.cabinFloor}` : null,
                              faculty.cabinRoom ? `Room ${faculty.cabinRoom}` : null,
                            ].filter(Boolean).join(' · ') || 'Room details pending'}
                          </div>
                        </div>
                      ) : (
                        <div>
                          <div style={{ fontWeight: 600, fontSize: '0.84rem', color: '#475569' }}>
                            No cabin assigned
                          </div>
                          <div style={{ fontSize: '0.76rem', color: '#64748b' }}>
                            {faculty.departmentName}
                          </div>
                        </div>
                      )}
                    </div>
                  </button>
                ))}
              </section>

              <footer className="faculty-directory-pagination">
                <button
                  aria-label="Previous page"
                  className="faculty-page-button"
                  disabled={directory.page <= 0}
                  onClick={() => setPage((current) => Math.max(0, current - 1))}
                  type="button"
                >
                  <ChevronLeft aria-hidden="true" size={17} />
                  Previous
                </button>
                <button
                  aria-label="Next page"
                  className="faculty-page-button"
                  disabled={directory.page + 1 >= directory.totalPages}
                  onClick={() => setPage((current) => current + 1)}
                  type="button"
                >
                  Next
                  <ChevronRight aria-hidden="true" size={17} />
                </button>
              </footer>
            </>
          )}
        </>
      )}
    </div>
  )
}
