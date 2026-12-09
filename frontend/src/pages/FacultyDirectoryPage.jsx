import { useEffect, useState } from 'react'
import {
  AlertCircle,
  ArrowLeft,
  ArrowRight,
  BookOpen,
  Building2,
  CalendarDays,
  ChevronLeft,
  ChevronRight,
  GraduationCap,
  LoaderCircle,
  Mail,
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

function cabinLocation(faculty) {
  return [
    faculty.cabinBuilding,
    faculty.cabinFloor ? `Floor ${faculty.cabinFloor}` : null,
    faculty.cabinRoom ? `Room ${faculty.cabinRoom}` : null,
  ].filter(Boolean).join(', ')
}

function FacultyDetails({ faculty, onBack }) {
  return (
    <div className="faculty-directory-detail">
      <button className="faculty-back-button" onClick={onBack} type="button">
        <ArrowLeft aria-hidden="true" size={17} />
        Back to directory
      </button>

      <section aria-label="Faculty profile" className="faculty-detail-header">
        <FacultyAvatar faculty={faculty} large key={faculty.facultyId} />
        <div className="faculty-detail-header__identity">
          <span className="faculty-directory-kicker">FACULTY PROFILE</span>
          <h2>{faculty.name}</h2>
          <p>{faculty.designation}</p>
        </div>
        {faculty.email && (
          <a className="faculty-contact-button" href={`mailto:${faculty.email}`}>
            <Mail aria-hidden="true" size={16} />
            Email
          </a>
        )}
        <Link
          className="faculty-contact-button"
          to={`/student/availability?facultyId=${encodeURIComponent(faculty.facultyId)}`}
        >
          <CalendarDays aria-hidden="true" size={16} />
          View availability
        </Link>
      </section>

      <section aria-labelledby="faculty-details-heading" className="faculty-detail-card">
        <div className="faculty-detail-card__heading">
          <div>
            <span className="faculty-directory-kicker">ACADEMIC INFORMATION</span>
            <h2 id="faculty-details-heading">Professional details</h2>
          </div>
        </div>
        <dl className="faculty-detail-facts">
          {faculty.email && (
            <div>
              <dt>Email address</dt>
              <dd><a href={`mailto:${faculty.email}`}>{faculty.email}</a></dd>
            </div>
          )}
          <div>
            <dt>Department</dt>
            <dd>{faculty.departmentName || 'Not listed'}</dd>
          </div>
          <div>
            <dt>Qualification</dt>
            <dd>{faculty.qualification || 'Not listed'}</dd>
          </div>
          {cabinLocation(faculty) && (
            <div className="faculty-detail-fact--wide">
              <dt>Cabin location</dt>
              <dd><MapPin aria-hidden="true" size={15} />{cabinLocation(faculty)}</dd>
            </div>
          )}
          {faculty.cabinAssigned && (
            <div className="faculty-detail-fact--wide">
              <dt>Campus directions</dt>
              <dd>
                <Link to="/student/cabins">
                  Open faculty cabin locations
                </Link>
              </dd>
            </div>
          )}
        </dl>
      </section>

      <div className="faculty-detail-sections">
        <section aria-labelledby="faculty-research-heading" className="faculty-detail-card">
          <div className="faculty-detail-card__heading">
            <div>
              <span className="faculty-directory-kicker">AREAS OF EXPERTISE</span>
              <h2 id="faculty-research-heading">Research interests</h2>
            </div>
            <BookOpen aria-hidden="true" className="faculty-detail-heading-icon" size={19} />
          </div>
          <p className="faculty-detail-copy">
            {faculty.researchInterests || 'No research interests are listed.'}
          </p>
        </section>

        <section aria-labelledby="faculty-biography-heading" className="faculty-detail-card">
          <div className="faculty-detail-card__heading">
            <div>
              <span className="faculty-directory-kicker">ABOUT</span>
              <h2 id="faculty-biography-heading">Biography</h2>
            </div>
            <GraduationCap aria-hidden="true" className="faculty-detail-heading-icon" size={20} />
          </div>
          <p className="faculty-detail-copy">
            {faculty.biography || 'No biography is available.'}
          </p>
        </section>

        <section aria-labelledby="faculty-experience-heading" className="faculty-detail-card">
          <div className="faculty-detail-card__heading">
            <div>
              <span className="faculty-directory-kicker">CAREER</span>
              <h2 id="faculty-experience-heading">Professional experience</h2>
            </div>
            <GraduationCap aria-hidden="true" className="faculty-detail-heading-icon" size={20} />
          </div>
          <p className="faculty-detail-copy">
            {faculty.professionalExperience || 'No professional experience is listed.'}
          </p>
        </section>
      </div>
    </div>
  )
}

export default function FacultyDirectoryPage() {
  const [search, setSearch] = useState('')
  const [departmentId, setDepartmentId] = useState('')
  const [designation, setDesignation] = useState('')
  const [page, setPage] = useState(0)
  const [refreshKey, setRefreshKey] = useState(0)
  const [listState, setListState] = useState({
    key: null,
    directory: null,
    error: '',
  })
  const [selectedFacultyId, setSelectedFacultyId] = useState(null)
  const [detailRefreshKey, setDetailRefreshKey] = useState(0)
  const [detailState, setDetailState] = useState({
    key: null,
    faculty: null,
    error: '',
  })
  const requestKey = JSON.stringify([page, search, departmentId, designation, refreshKey])
  const isLoading = listState.key !== requestKey
  const directory = isLoading ? null : listState.directory
  const loadError = isLoading ? '' : listState.error
  const detailRequestKey = `${selectedFacultyId}:${detailRefreshKey}`
  const isDetailLoading = selectedFacultyId !== null && detailState.key !== detailRequestKey
  const detailError = isDetailLoading ? '' : detailState.error
  const selectedFaculty = isDetailLoading ? null : detailState.faculty

  useEffect(() => {
    const controller = new AbortController()
    listFaculty(
      { page, size: PAGE_SIZE, search, departmentId, designation },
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
              error instanceof Error ? error.message : 'The faculty directory could not be loaded.',
            ),
          })
        }
      })
    return () => controller.abort()
  }, [departmentId, designation, page, refreshKey, requestKey, search])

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
              error instanceof Error ? error.message : 'The faculty profile could not be loaded.',
            ),
          })
        }
      })
    return () => controller.abort()
  }, [detailRefreshKey, detailRequestKey, selectedFacultyId])

  function clearFilters() {
    setSearch('')
    setDepartmentId('')
    setDesignation('')
    setPage(0)
    setRefreshKey((current) => current + 1)
  }

  function openFacultyProfile(facultyId) {
    setDetailState({ key: null, faculty: null, error: '' })
    setDetailRefreshKey((current) => current + 1)
    setSelectedFacultyId(facultyId)
  }

  const hasFilters = Boolean(search.trim() || departmentId || designation)

  return (
    <div className="dashboard-page faculty-directory-page">
      <header className="dashboard-page-heading">
        <div>
          <span className="dashboard-overline">STUDENT WORKSPACE</span>
          <h1>Faculty Directory</h1>
          <p>Find faculty members by name or department and explore their profiles.</p>
        </div>
      </header>

      {selectedFacultyId !== null ? (
        isDetailLoading ? (
          <section aria-live="polite" className="faculty-directory-state">
            <LoaderCircle aria-hidden="true" className="spinner" size={22} />
            Loading faculty profile...
          </section>
        ) : detailError ? (
          <section className="faculty-directory-state faculty-directory-state--error" role="alert">
            <button className="faculty-back-button" onClick={() => setSelectedFacultyId(null)} type="button">
              <ArrowLeft aria-hidden="true" size={17} />
              Back to directory
            </button>
            <AlertCircle aria-hidden="true" size={23} />
            <h2>Profile unavailable</h2>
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
          <FacultyDetails
            faculty={selectedFaculty}
            onBack={() => setSelectedFacultyId(null)}
          />
        ) : null
      ) : (
        <>
          <section aria-label="Faculty directory filters" className="faculty-directory-toolbar">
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
            <label className="faculty-directory-filter">
              <GraduationCap aria-hidden="true" size={16} />
              <span className="visually-hidden">Filter by designation</span>
              <select
                onChange={(event) => {
                  setDesignation(event.target.value)
                  setPage(0)
                }}
                value={designation}
              >
                <option value="">All designations</option>
                {(directory?.designations ?? []).map((option) => (
                  <option key={option} value={option}>{option}</option>
                ))}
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
              Loading faculty directory...
            </section>
          ) : !loadError && directory?.faculty.length === 0 ? (
            <section className="faculty-directory-state faculty-directory-empty">
              <span className="faculty-directory-empty__icon">
                <UserRound aria-hidden="true" size={25} />
              </span>
              <h2>{hasFilters ? 'No matching faculty' : 'No faculty listed yet'}</h2>
              <p>
                {hasFilters
                  ? 'Try another name or department, or clear the selected filters.'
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

              <section aria-label="Faculty members" className="faculty-directory-grid">
                {directory.faculty.map((faculty) => (
                  <article className="faculty-card" key={faculty.facultyId}>
                    <div className="faculty-card__top">
                      <FacultyAvatar faculty={faculty} key={faculty.facultyId} />
                      <div className="faculty-card__identity">
                        <h2>{faculty.name}</h2>
                        <p>{faculty.designation}</p>
                      </div>
                    </div>
                    <div className="faculty-card__meta">
                      {faculty.email && (
                        <span><Mail aria-hidden="true" size={15} />{faculty.email}</span>
                      )}
                      {faculty.facultyNumber && (
                        <span><UserRound aria-hidden="true" size={15} />Employee no. {faculty.facultyNumber}</span>
                      )}
                      <span>
                        <Building2 aria-hidden="true" size={15} />
                        {faculty.departmentName}
                      </span>
                      <span>
                        <GraduationCap aria-hidden="true" size={15} />
                        {faculty.qualification || 'Qualification not listed'}
                      </span>
                    </div>
                    <button
                      className="faculty-card__action"
                      onClick={() => openFacultyProfile(faculty.facultyId)}
                      type="button"
                    >
                      View profile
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
