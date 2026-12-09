import { useEffect, useState } from 'react'
import {
  AlertCircle,
  Check,
  ChevronLeft,
  ChevronRight,
  CircleUserRound,
  Eye,
  LoaderCircle,
  Pencil,
  Search,
  X,
} from 'lucide-react'
import { changeAdminUserStatus } from '../services/adminUsers.js'
import {
  getAdminStudent,
  listAdminStudents,
  listStudentAcademicPrograms,
  provisionStudentAcademicProfile,
  updateAdminStudent,
} from '../services/adminStudents.js'
import { listManagedDepartments } from '../services/departments.js'
import { getApiErrorMessage, getApiFieldErrors } from '../services/authErrors.js'

const ACCOUNT_STATUSES = ['PENDING', 'ACTIVE', 'REJECTED', 'SUSPENDED', 'DEACTIVATED']
const PAGE_SIZES = [10, 20, 50, 100]
const STATUS_ACTIONS = {
  PENDING: [
    { action: 'approval', label: 'Approve', targetStatus: 'ACTIVE', tone: 'success' },
    { action: 'rejection', label: 'Reject', targetStatus: 'REJECTED', tone: 'danger' },
  ],
  ACTIVE: [
    { action: 'suspension', label: 'Suspend', targetStatus: 'SUSPENDED', tone: 'warning' },
  ],
  SUSPENDED: [
    { action: 'reactivation', label: 'Reactivate', targetStatus: 'ACTIVE', tone: 'success' },
  ],
}

function displayValue(value) {
  return value === null || value === undefined || value === '' ? '—' : value
}

function statusClass(status) {
  return `admin-user-status admin-user-status--${String(status)
    .toLowerCase()
    .replace(/[^a-z0-9-]/g, '')}`
}

function AcademicProfileProvisionForm({ departments, onCancel, onSubmit }) {
  const [form, setForm] = useState({
    studentNumber: '',
    departmentId: '',
    programId: '',
    currentSemesterNumber: '',
    admissionYear: '',
  })
  const [programState, setProgramState] = useState({
    departmentId: '',
    programs: [],
    loading: false,
    error: '',
  })
  const [programRetry, setProgramRetry] = useState(0)
  const [isSaving, setIsSaving] = useState(false)
  const [error, setError] = useState('')
  const [fieldErrors, setFieldErrors] = useState({})

  useEffect(() => {
    if (!form.departmentId) {
      return undefined
    }

    const controller = new AbortController()
    listStudentAcademicPrograms(Number(form.departmentId), controller.signal)
      .then((programs) => {
        setProgramState({
          departmentId: form.departmentId,
          programs,
          loading: false,
          error: '',
        })
      })
      .catch((requestError) => {
        if (!controller.signal.aborted) {
          setProgramState({
            departmentId: form.departmentId,
            programs: [],
            loading: false,
            error: getApiErrorMessage(
              requestError,
              requestError instanceof Error
                ? requestError.message
                : 'Programs could not be loaded.',
            ),
          })
        }
      })
    return () => controller.abort()
  }, [form.departmentId, programRetry])

  function updateField(field, value) {
    setForm((current) => ({ ...current, [field]: value }))
    setError('')
    setFieldErrors({})
  }

  async function submit(event) {
    event.preventDefault()
    setError('')
    setFieldErrors({})
    setIsSaving(true)
    try {
      await onSubmit({
        studentNumber: form.studentNumber.trim(),
        departmentId: Number(form.departmentId),
        programId: Number(form.programId),
        currentSemesterNumber: Number(form.currentSemesterNumber),
        admissionYear: Number(form.admissionYear),
      })
    } catch (requestError) {
      setError(getApiErrorMessage(
        requestError,
        requestError instanceof Error
          ? requestError.message
          : 'The academic profile could not be provisioned.',
      ))
      setFieldErrors(getApiFieldErrors(requestError))
      setIsSaving(false)
    }
  }

  const programsAreCurrent = programState.departmentId === form.departmentId
  const programs = programsAreCurrent ? programState.programs : []
  const programLoading = Boolean(form.departmentId) &&
    (!programsAreCurrent || programState.loading)
  const activeDepartments = departments.filter((department) => department.active)

  return (
    <form className="admin-student-edit-form" onSubmit={submit}>
      <p className="admin-student-edit-form__wide workspace-muted">
        Enter the student’s official enrollment details from university records. These values must not be guessed.
      </p>
      {error && <div className="admin-user-alert admin-student-edit-form__wide" role="alert">{error}</div>}
      <label>
        Official student number
        <input
          aria-invalid={Boolean(fieldErrors.studentNumber)}
          autoComplete="off"
          maxLength={30}
          onChange={(event) => updateField('studentNumber', event.target.value)}
          required
          value={form.studentNumber}
        />
        {fieldErrors.studentNumber && <small>{fieldErrors.studentNumber}</small>}
      </label>
      <label>
        Department
        <select
          aria-invalid={Boolean(fieldErrors.departmentId)}
          onChange={(event) => {
            const departmentId = event.target.value
            setForm((current) => ({ ...current, departmentId, programId: '' }))
            setError('')
            setFieldErrors({})
          }}
          required
          value={form.departmentId}
        >
          <option value="">Select department</option>
          {activeDepartments.map((department) => (
            <option key={department.departmentId} value={department.departmentId}>
              {department.name} ({department.code})
            </option>
          ))}
        </select>
        {fieldErrors.departmentId && <small>{fieldErrors.departmentId}</small>}
      </label>
      <label>
        Program
        <select
          aria-invalid={Boolean(fieldErrors.programId)}
          disabled={!form.departmentId || programLoading || Boolean(programState.error)}
          onChange={(event) => updateField('programId', event.target.value)}
          required
          value={form.programId}
        >
          <option value="">
            {programLoading ? 'Loading programs...' : 'Select program'}
          </option>
          {programs.map((program) => (
            <option key={program.programId} value={program.programId}>
              {program.name} ({program.code})
            </option>
          ))}
        </select>
        {programState.error && programsAreCurrent && (
          <small>
            {programState.error}{' '}
            <button
              className="admin-user-alert__retry"
              onClick={() => setProgramRetry((current) => current + 1)}
              type="button"
            >
              Retry
            </button>
          </small>
        )}
        {!programLoading && !programState.error && form.departmentId && programs.length === 0 && (
          <small>No active programs are available for this department.</small>
        )}
        {fieldErrors.programId && <small>{fieldErrors.programId}</small>}
      </label>
      <label>
        Current semester
        <input
          aria-invalid={Boolean(fieldErrors.currentSemesterNumber)}
          max={20}
          min={1}
          onChange={(event) => updateField('currentSemesterNumber', event.target.value)}
          required
          step={1}
          type="number"
          value={form.currentSemesterNumber}
        />
        {fieldErrors.currentSemesterNumber && <small>{fieldErrors.currentSemesterNumber}</small>}
      </label>
      <label>
        Admission year
        <input
          aria-invalid={Boolean(fieldErrors.admissionYear)}
          max={2155}
          min={1901}
          onChange={(event) => updateField('admissionYear', event.target.value)}
          required
          step={1}
          type="number"
          value={form.admissionYear}
        />
        {fieldErrors.admissionYear && <small>{fieldErrors.admissionYear}</small>}
      </label>
      <div className="admin-user-dialog__actions admin-student-edit-form__wide">
        <button
          className="admin-user-button admin-user-button--secondary"
          disabled={isSaving}
          onClick={onCancel}
          type="button"
        >
          Cancel
        </button>
        <button
          className="admin-user-button admin-user-button--primary"
          disabled={isSaving || programLoading || Boolean(programState.error) || programs.length === 0}
          type="submit"
        >
          {isSaving ? <LoaderCircle aria-hidden="true" className="spinner" size={16} /> : null}
          Provision profile
        </button>
      </div>
    </form>
  )
}

function StudentDialog({ details, departments, onClose, onEdit, onSave, onProvision }) {
  const [form, setForm] = useState(() => {
    const profile = details?.data?.profile
    return profile ? {
      fullName: profile.fullName || '',
      phone: profile.phone || '',
      dateOfBirth: profile.dateOfBirth || '',
      address: profile.address || '',
    } : null
  })
  const [isSaving, setIsSaving] = useState(false)
  const [error, setError] = useState('')
  const [fieldErrors, setFieldErrors] = useState({})
  const [showProvisionForm, setShowProvisionForm] = useState(false)

  async function submit(event) {
    event.preventDefault()
    setError('')
    setFieldErrors({})
    setIsSaving(true)
    try {
      await onSave(form)
    } catch (requestError) {
      setError(getApiErrorMessage(
        requestError,
        requestError instanceof Error ? requestError.message : 'Student details could not be saved.',
      ))
      setFieldErrors(getApiFieldErrors(requestError))
      setIsSaving(false)
    }
  }

  const profile = details?.data?.profile

  return (
    <div
      className="admin-user-overlay"
      onMouseDown={(event) => {
        if (event.target === event.currentTarget && !isSaving) onClose()
      }}
    >
      <section
        aria-labelledby="admin-student-details-heading"
        aria-modal="true"
        className="admin-user-dialog admin-student-dialog"
        role="dialog"
      >
        <header className="admin-user-dialog__header">
          <div>
            <span className="dashboard-overline">STUDENT RECORD</span>
            <h2 id="admin-student-details-heading">
              {details?.editing ? 'Edit personal details' : 'Student details'}
            </h2>
          </div>
          <button
            aria-label="Close student details"
            className="admin-user-icon-button"
            disabled={isSaving}
            onClick={onClose}
            type="button"
          >
            <X aria-hidden="true" size={18} />
          </button>
        </header>

        {details?.loading ? (
          <div aria-live="polite" className="admin-user-dialog__loading">
            <LoaderCircle aria-hidden="true" className="spinner" size={22} />
            Loading student details...
          </div>
        ) : details?.error ? (
          <div className="admin-user-alert" role="alert">
            <AlertCircle aria-hidden="true" size={17} />
            {details.error}
          </div>
        ) : profile ? (
          details.editing ? (
            <form className="admin-student-edit-form" onSubmit={submit}>
              {error && <div className="admin-user-alert" role="alert">{error}</div>}
              <label>
                Full name
                <input
                  aria-invalid={Boolean(fieldErrors.fullName)}
                  maxLength={150}
                  onChange={(event) => setForm((value) => ({ ...value, fullName: event.target.value }))}
                  required
                  value={form?.fullName ?? ''}
                />
                {fieldErrors.fullName && <small>{fieldErrors.fullName}</small>}
              </label>
              <label>
                Phone
                <input
                  aria-invalid={Boolean(fieldErrors.phone)}
                  maxLength={20}
                  onChange={(event) => setForm((value) => ({ ...value, phone: event.target.value }))}
                  value={form?.phone ?? ''}
                />
                {fieldErrors.phone && <small>{fieldErrors.phone}</small>}
              </label>
              <label>
                Date of birth
                <input
                  aria-invalid={Boolean(fieldErrors.dateOfBirth)}
                  onChange={(event) => setForm((value) => ({ ...value, dateOfBirth: event.target.value }))}
                  type="date"
                  value={form?.dateOfBirth ?? ''}
                />
                {fieldErrors.dateOfBirth && <small>{fieldErrors.dateOfBirth}</small>}
              </label>
              <label className="admin-student-edit-form__wide">
                Address
                <textarea
                  aria-invalid={Boolean(fieldErrors.address)}
                  maxLength={500}
                  onChange={(event) => setForm((value) => ({ ...value, address: event.target.value }))}
                  rows={3}
                  value={form?.address ?? ''}
                />
                {fieldErrors.address && <small>{fieldErrors.address}</small>}
              </label>
              <div className="admin-user-dialog__actions admin-student-edit-form__wide">
                <button
                  className="admin-user-button admin-user-button--secondary"
                  disabled={isSaving}
                  onClick={onEdit}
                  type="button"
                >
                  Cancel
                </button>
                <button className="admin-user-button admin-user-button--primary" disabled={isSaving} type="submit">
                  {isSaving ? <LoaderCircle aria-hidden="true" className="spinner" size={16} /> : null}
                  Save changes
                </button>
              </div>
            </form>
          ) : (
            <>
              <div className="admin-user-details">
                <div className="admin-user-details__identity">
                  <span className="admin-user-details__avatar" aria-hidden="true">
                    <CircleUserRound size={25} />
                  </span>
                  <div>
                    <h3>{profile.fullName}</h3>
                    <p>{profile.email}</p>
                  </div>
                </div>
                <dl className="admin-user-details__grid">
                  <div><dt>Account status</dt><dd>{profile.accountStatus}</dd></div>
                  <div><dt>Phone</dt><dd>{displayValue(profile.phone)}</dd></div>
                  <div><dt>Date of birth</dt><dd>{displayValue(profile.dateOfBirth)}</dd></div>
                  <div><dt>Student number</dt><dd>{displayValue(profile.studentNumber)}</dd></div>
                  <div><dt>Department</dt><dd>{displayValue(profile.departmentName)}</dd></div>
                  <div><dt>Department code</dt><dd>{displayValue(profile.departmentCode)}</dd></div>
                  <div><dt>Program</dt><dd>{displayValue(profile.programName)}</dd></div>
                  <div><dt>Program code</dt><dd>{displayValue(profile.programCode)}</dd></div>
                  <div><dt>Program level</dt><dd>{displayValue(profile.programLevel)}</dd></div>
                  <div><dt>Current semester</dt><dd>{displayValue(profile.currentSemesterNumber)}</dd></div>
                  <div><dt>Section</dt><dd>{displayValue(profile.sectionName)}</dd></div>
                  <div><dt>Admission year</dt><dd>{displayValue(profile.admissionYear)}</dd></div>
                  <div><dt>Term</dt><dd>{displayValue(profile.termTypeName)}</dd></div>
                  <div><dt>Academic year</dt><dd>{displayValue(profile.academicYearLabel)}</dd></div>
                  <div className="admin-user-details__wide"><dt>Address</dt><dd>{displayValue(profile.address)}</dd></div>
                </dl>
              </div>
              {!profile.studentNumber && (
                <div className="admin-user-alert" role="status">
                  This registered account has no Academic Student Profile. The student dashboard,
                  opportunities, applications, and meeting requests require an administrator to
                  provision the official academic details below.
                </div>
              )}
              <div className="admin-user-dialog__actions">
                {!profile.studentNumber && !showProvisionForm && (
                  <button
                    className="admin-user-button admin-user-button--secondary"
                    onClick={() => setShowProvisionForm(true)}
                    type="button"
                  >
                    Provision Academic Profile
                  </button>
                )}
                <button className="admin-user-button admin-user-button--primary" onClick={onEdit} type="button">
                  <Pencil aria-hidden="true" size={15} />
                  Edit personal details
                </button>
              </div>
              {!profile.studentNumber && showProvisionForm && (
                <AcademicProfileProvisionForm
                  departments={departments}
                  onCancel={() => setShowProvisionForm(false)}
                  onSubmit={onProvision}
                />
              )}
            </>
          )
        ) : null}
      </section>
    </div>
  )
}

export default function AdminStudentManagementPage() {
  const [searchInput, setSearchInput] = useState('')
  const [filters, setFilters] = useState({
    search: '',
    accountStatus: '',
    departmentId: '',
    admissionYear: '',
  })
  const [departments, setDepartments] = useState([])
  const [departmentError, setDepartmentError] = useState('')
  const [page, setPage] = useState(0)
  const [size, setSize] = useState(20)
  const [refreshKey, setRefreshKey] = useState(0)
  const [listState, setListState] = useState({ key: null, pageData: null, error: '' })
  const [notice, setNotice] = useState('')
  const [details, setDetails] = useState(null)

  const requestKey = JSON.stringify([page, size, filters, refreshKey])
  const isLoading = listState.key !== requestKey
  const pageData = isLoading ? null : listState.pageData
  const loadError = isLoading ? '' : listState.error

  useEffect(() => {
    const controller = new AbortController()
    listManagedDepartments(controller.signal)
      .then(setDepartments)
      .catch((error) => {
        if (!controller.signal.aborted) {
          setDepartmentError(getApiErrorMessage(
            error,
            error instanceof Error ? error.message : 'Departments could not be loaded.',
          ))
        }
      })
    return () => controller.abort()
  }, [])

  useEffect(() => {
    const controller = new AbortController()
    listAdminStudents({
      page,
      size,
      search: filters.search || undefined,
      accountStatus: filters.accountStatus || undefined,
      departmentId: filters.departmentId || undefined,
      admissionYear: filters.admissionYear || undefined,
    }, controller.signal)
      .then((result) => {
        if (page > 0 && page >= result.totalPages) {
          setPage(Math.max(0, result.totalPages - 1))
          return
        }
        setListState({ key: requestKey, pageData: result, error: '' })
      })
      .catch((error) => {
        if (!controller.signal.aborted) {
          setListState({
            key: requestKey,
            pageData: null,
            error: getApiErrorMessage(
              error,
              error instanceof Error ? error.message : 'Students could not be loaded.',
            ),
          })
        }
      })
    return () => controller.abort()
  }, [filters, page, refreshKey, requestKey, size])

  function applySearch(event) {
    event.preventDefault()
    setPage(0)
    setFilters((current) => ({ ...current, search: searchInput.trim() }))
  }

  function changeFilter(field, value) {
    setPage(0)
    setNotice('')
    setFilters((current) => ({ ...current, [field]: value }))
  }

  async function openDetails(userId, editing = false) {
    setDetails({ loading: true, data: null, error: '', editing })
    try {
      const data = await getAdminStudent(userId)
      setDetails({ loading: false, data, error: '', editing })
    } catch (error) {
      setDetails({
        loading: false,
        data: null,
        error: getApiErrorMessage(
          error,
          error instanceof Error ? error.message : 'Student details could not be loaded.',
        ),
        editing,
      })
    }
  }

  async function saveDetails(form) {
    const saved = await updateAdminStudent(details.data.userId, {
      fullName: form.fullName,
      phone: form.phone || null,
      dateOfBirth: form.dateOfBirth || null,
      address: form.address || null,
    })
    setDetails({ loading: false, data: saved, error: '', editing: false })
    setNotice('Student personal details were updated.')
    setRefreshKey((current) => current + 1)
  }

  async function provisionAcademicProfile(form) {
    const saved = await provisionStudentAcademicProfile(details.data.userId, form)
    setDetails({ loading: false, data: saved, error: '', editing: false })
    setNotice('The student academic profile was provisioned from the supplied official details.')
    setRefreshKey((current) => current + 1)
  }

  async function updateStatus(student, action) {
    if (!window.confirm(`${action.label} ${student.fullName}'s account?`)) return
    try {
      const result = await changeAdminUserStatus(student.userId, action.action, '')
      setNotice(`${result.name}'s account status is now ${result.accountStatus}.`)
      setRefreshKey((current) => current + 1)
    } catch (error) {
      setNotice('')
      setListState({
        key: requestKey,
        pageData,
        error: getApiErrorMessage(
          error,
          error instanceof Error ? error.message : 'Account status could not be changed.',
        ),
      })
    }
  }

  const students = pageData?.students ?? []

  return (
    <div className="dashboard-page admin-user-page">
      <header className="dashboard-page-heading">
        <div>
          <span className="dashboard-overline">ADMIN WORKSPACE</span>
          <h1>Student management</h1>
          <p>Search registered student accounts, review their academic profiles, and manage account access.</p>
        </div>
      </header>

      {notice && (
        <div aria-live="polite" className="admin-user-notice" role="status">
          <Check aria-hidden="true" size={17} />
          <span>{notice}</span>
          <button aria-label="Dismiss message" onClick={() => setNotice('')} type="button">
            <X aria-hidden="true" size={16} />
          </button>
        </div>
      )}

      {loadError && (
        <div className="admin-user-alert" role="alert">
          <AlertCircle aria-hidden="true" size={17} />
          <span>{loadError}</span>
          <button
            className="admin-user-alert__retry"
            onClick={() => setRefreshKey((current) => current + 1)}
            type="button"
          >
            Retry
          </button>
        </div>
      )}

      {departmentError && (
        <div className="admin-user-alert" role="alert">
          <AlertCircle aria-hidden="true" size={17} />
          <span>Department filtering is unavailable: {departmentError}</span>
        </div>
      )}

      <section aria-label="Student search and filters" className="admin-user-toolbar">
        <form className="admin-user-search" onSubmit={applySearch}>
          <label className="visually-hidden" htmlFor="admin-student-search">Search students</label>
          <Search aria-hidden="true" size={17} />
          <input
            id="admin-student-search"
            maxLength={255}
            onChange={(event) => setSearchInput(event.target.value)}
            placeholder="Name, email, or student number"
            type="search"
            value={searchInput}
          />
          <button className="admin-user-button admin-user-button--primary" type="submit">Search</button>
        </form>
        <label className="admin-user-filter">
          <span>Department</span>
          <select onChange={(event) => changeFilter('departmentId', event.target.value)} value={filters.departmentId}>
            <option value="">All departments</option>
            {departments.map((department) => (
              <option key={department.departmentId} value={department.departmentId}>
                {department.name} ({department.code})
              </option>
            ))}
          </select>
        </label>
        <label className="admin-user-filter">
          <span>Admission year</span>
          <input
            max="2155"
            min="1901"
            onChange={(event) => changeFilter('admissionYear', event.target.value)}
            placeholder="Any"
            type="number"
            value={filters.admissionYear}
          />
        </label>
        <label className="admin-user-filter">
          <span>Status</span>
          <select onChange={(event) => changeFilter('accountStatus', event.target.value)} value={filters.accountStatus}>
            <option value="">All statuses</option>
            {ACCOUNT_STATUSES.map((status) => <option key={status} value={status}>{status}</option>)}
          </select>
        </label>
        <label className="admin-user-filter admin-user-filter--page-size">
          <span>Rows</span>
          <select
            onChange={(event) => {
              setPage(0)
              setSize(Number(event.target.value))
            }}
            value={size}
          >
            {PAGE_SIZES.map((pageSize) => <option key={pageSize} value={pageSize}>{pageSize}</option>)}
          </select>
        </label>
      </section>

      <section aria-label="Student accounts" className="admin-user-table-card">
        <div className="admin-user-table-card__heading">
          <div>
            <h2>Registered students</h2>
            {pageData && <p>{pageData.totalElements} {pageData.totalElements === 1 ? 'student' : 'students'}</p>}
          </div>
        </div>
        <div className="admin-user-table-scroll">
          <table className="admin-user-table">
            <thead>
              <tr>
                <th scope="col">Student</th>
                <th scope="col">Student number</th>
                <th scope="col">Department</th>
                <th scope="col">Admission year</th>
                <th scope="col">Account status</th>
                <th scope="col">Actions</th>
              </tr>
            </thead>
            <tbody>
              {isLoading ? (
                <tr><td className="admin-user-table__message" colSpan={6}>
                  <LoaderCircle aria-hidden="true" className="spinner" size={20} /> Loading students...
                </td></tr>
              ) : loadError ? (
                <tr><td className="admin-user-table__message" colSpan={6}>Student list is unavailable.</td></tr>
              ) : students.length === 0 ? (
                <tr><td className="admin-user-table__message admin-user-table__empty" colSpan={6}>
                  <CircleUserRound aria-hidden="true" size={25} />
                  <strong>No students found</strong>
                  <span>Try changing the search or filters.</span>
                </td></tr>
              ) : students.map((student) => (
                <tr key={student.userId}>
                  <td className="admin-user-table__name">
                    {displayValue(student.fullName)}
                    <small className="admin-student-email">{student.email}</small>
                  </td>
                  <td>{displayValue(student.studentNumber)}</td>
                  <td>{displayValue(student.departmentName)}</td>
                  <td>{displayValue(student.admissionYear)}</td>
                  <td><span className={statusClass(student.accountStatus)}>{student.accountStatus}</span></td>
                  <td>
                    <div className="admin-user-row-actions">
                      <button
                        aria-label={`View details for ${student.fullName}`}
                        className="admin-user-action admin-user-action--view"
                        onClick={() => openDetails(student.userId)}
                        type="button"
                      >
                        <Eye aria-hidden="true" size={15} /><span>View</span>
                      </button>
                      {(STATUS_ACTIONS[student.accountStatus] || []).map((action) => (
                        <button
                          className={`admin-user-action admin-user-action--${action.tone}`}
                          key={action.action}
                          onClick={() => updateStatus(student, action)}
                          type="button"
                        >
                          {action.label}
                        </button>
                      ))}
                    </div>
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
        {pageData && pageData.totalPages > 1 && (
          <div className="admin-user-pagination">
            <button
              className="admin-user-button admin-user-button--secondary"
              disabled={page === 0 || isLoading}
              onClick={() => setPage((value) => Math.max(0, value - 1))}
              type="button"
            >
              <ChevronLeft aria-hidden="true" size={16} /> Previous
            </button>
            <span>Page {page + 1} of {pageData.totalPages}</span>
            <button
              className="admin-user-button admin-user-button--secondary"
              disabled={page + 1 >= pageData.totalPages || isLoading}
              onClick={() => setPage((value) => value + 1)}
              type="button"
            >
              Next <ChevronRight aria-hidden="true" size={16} />
            </button>
          </div>
        )}
      </section>

      {details && (
        <StudentDialog
          details={details}
          departments={departments}
          key={`${details.data?.userId ?? 'loading'}:${details.editing}`}
          onClose={() => setDetails(null)}
          onEdit={() => setDetails((current) => ({ ...current, editing: !current.editing }))}
          onProvision={provisionAcademicProfile}
          onSave={saveDetails}
        />
      )}
    </div>
  )
}
