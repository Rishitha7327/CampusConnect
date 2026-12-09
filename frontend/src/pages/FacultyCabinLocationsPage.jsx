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
      <header className="dashboard-page-heading">
        <div>
          <span className="dashboard-overline">STUDENT WORKSPACE</span>
          <h1>Faculty Cabin Locations</h1>
          <p>Find faculty cabins by name or department and view available location details.</p>
        </div>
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
                placeholder="Search faculty by name..."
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
              <div className="faculty-directory-results">
                <span>
                  {directory.totalElements} {directory.totalElements === 1 ? 'faculty member' : 'faculty members'}
                </span>
                {directory.totalPages > 0 && (
                  <span>Page {directory.page + 1} of {directory.totalPages}</span>
                )}
              </div>

              <section aria-label="Faculty cabin locations" className="cabin-directory-grid">
                {directory.faculty.map((faculty) => (
                  <article className="cabin-directory-card" key={faculty.facultyId}>
                    <div className="faculty-card__top">
                      <FacultyAvatar faculty={faculty} key={faculty.facultyId} />
                      <div className="faculty-card__identity">
                        <h2>{faculty.name}</h2>
                        <p>{faculty.designation}</p>
                      </div>
                    </div>
                    <div className="cabin-directory-card__details">
                      <span>
                        <Building2 aria-hidden="true" size={15} />
                        {faculty.departmentName}
                      </span>
                      {hasAssignedCabin(faculty) ? (
                        <>
                          <span>
                            <DoorOpen aria-hidden="true" size={15} />
                            Cabin {faculty.cabinRoom || 'Not listed'}
                          </span>
                          <span>
                            <MapPin aria-hidden="true" size={15} />
                            {[faculty.cabinBuilding, faculty.cabinFloor
                              ? `Floor ${faculty.cabinFloor}`
                              : null].filter(Boolean).join(', ')}
                          </span>
                        </>
                      ) : (
                        <span className="cabin-unassigned-badge">No cabin assigned</span>
                      )}
                    </div>
                    <button
                      className="faculty-card__action"
                      onClick={() => openFacultyLocation(faculty.facultyId)}
                      type="button"
                    >
                      View Location
                      <ArrowRight aria-hidden="true" size={16} />
                    </button>
                  </article>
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
