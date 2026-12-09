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
  Plus,
  Search,
  X,
} from 'lucide-react'
import { Link } from 'react-router-dom'
import { getApiErrorMessage, getApiFieldErrors } from '../services/authErrors.js'
import {
  createFacultyProfile,
  getAdminFacultyProfile,
  listFacultyDepartments,
  listFacultyProfilesNeedingProvisioning,
  listProvisionedFacultyProfiles,
  setFacultyProfileActive,
  updateFacultyProfile,
} from '../services/facultyProfiles.js'

const PAGE_SIZES = [10, 20, 50]

function formatDate(value) {
  if (!value) {
    return '—'
  }
  const date = new Date(`${value}T00:00:00`)
  return Number.isNaN(date.getTime())
    ? '—'
    : new Intl.DateTimeFormat(undefined, { dateStyle: 'medium' }).format(date)
}

function emptyDraft(user) {
  return {
    facultyNumber: '',
    departmentId: '',
    designation: '',
    qualification: '',
    researchInterests: '',
    biography: '',
    professionalExperience: '',
    joinedOn: '',
    listedInDirectory: true,
    phone: user?.phone ?? '',
    cabinBuilding: '',
    cabinFloor: '',
    cabinRoom: '',
    cabinDescription: '',
  }
}

function profileDraft(profile) {
  return {
    facultyNumber: profile.facultyNumber,
    departmentId: String(profile.departmentId),
    designation: profile.designation,
    qualification: profile.qualification ?? '',
    researchInterests: profile.researchInterests ?? '',
    biography: profile.biography ?? '',
    professionalExperience: profile.professionalExperience ?? '',
    joinedOn: profile.joinedOn ?? '',
    listedInDirectory: profile.listedInDirectory,
    phone: profile.phone ?? '',
    cabinBuilding: profile.cabinBuilding ?? '',
    cabinFloor: profile.cabinFloor ?? '',
    cabinRoom: profile.cabinRoom ?? '',
    cabinDescription: profile.cabinDescription ?? '',
  }
}

function FacultyProfileDialog({
  dialog,
  departments,
  departmentsError,
  departmentsLoading,
  onClose,
  onSave,
}) {
  const [draft, setDraft] = useState(() => (
    dialog.profile ? profileDraft(dialog.profile) : emptyDraft(dialog.user)
  ))
  const [error, setError] = useState('')
  const [fieldErrors, setFieldErrors] = useState({})
  const [isSaving, setIsSaving] = useState(false)
  const readOnly = dialog.mode === 'view'

  useEffect(() => {
    function handleEscape(event) {
      if (event.key === 'Escape' && !isSaving) {
        onClose()
      }
    }
    window.addEventListener('keydown', handleEscape)
    return () => window.removeEventListener('keydown', handleEscape)
  }, [isSaving, onClose])

  function updateField(field, value) {
    setDraft((current) => ({ ...current, [field]: value }))
    setFieldErrors((current) => ({ ...current, [field]: '' }))
  }

  async function submit(event) {
    event.preventDefault()
    setError('')
    setFieldErrors({})
    setIsSaving(true)
    try {
      await onSave({
        ...draft,
        departmentId: Number(draft.departmentId),
        listedInDirectory: Boolean(draft.listedInDirectory),
      })
    } catch (requestError) {
      setError(getApiErrorMessage(
        requestError,
        requestError instanceof Error
          ? requestError.message
          : 'The faculty profile could not be saved.',
      ))
      setFieldErrors(getApiFieldErrors(requestError))
      setIsSaving(false)
    }
  }

  const profile = dialog.profile

  return (
    <div
      className="admin-user-overlay"
      onMouseDown={(event) => {
        if (event.target === event.currentTarget && !isSaving) {
          onClose()
        }
      }}
    >
      <section
        aria-labelledby="faculty-profile-dialog-heading"
        aria-modal="true"
        className="admin-user-dialog faculty-profile-dialog"
        role="dialog"
      >
        <header className="admin-user-dialog__header">
          <div>
            <span className="dashboard-overline">
              {dialog.mode === 'create' ? 'PROFILE PROVISIONING' : 'FACULTY PROFILE'}
            </span>
            <h2 id="faculty-profile-dialog-heading">
              {dialog.mode === 'create'
                ? 'Complete faculty profile'
                : dialog.mode === 'edit'
                  ? 'Edit faculty profile'
                  : 'Faculty profile'}
            </h2>
          </div>
          <button
            aria-label="Close faculty profile"
            className="admin-user-icon-button"
            disabled={isSaving}
            onClick={onClose}
            type="button"
          >
            <X aria-hidden="true" size={18} />
          </button>
        </header>

        {dialog.loading ? (
          <div aria-live="polite" className="admin-user-dialog__loading">
            <LoaderCircle aria-hidden="true" className="spinner" size={22} />
            Loading faculty profile...
          </div>
        ) : dialog.error ? (
          <div className="admin-user-alert" role="alert">
            <AlertCircle aria-hidden="true" size={17} />
            {dialog.error}
          </div>
        ) : readOnly && profile ? (
          <div className="faculty-profile-dialog__content">
            <p className="admin-user-dialog__copy">
              {profile.name} · {profile.email}
            </p>
            <dl className="admin-user-details__grid">
              <div><dt>Faculty number</dt><dd>{profile.facultyNumber}</dd></div>
              <div><dt>Office phone</dt><dd>{profile.phone || 'Not provided'}</dd></div>
              <div>
                <dt>Department</dt>
                <dd>{profile.departmentName} ({profile.departmentCode})</dd>
              </div>
              <div><dt>Designation</dt><dd>{profile.designation}</dd></div>
              <div><dt>Qualification</dt><dd>{profile.qualification || 'Not provided'}</dd></div>
              <div><dt>Joined</dt><dd>{formatDate(profile.joinedOn)}</dd></div>
              <div><dt>Profile status</dt><dd>{profile.active ? 'Active' : 'Inactive'}</dd></div>
              <div>
                <dt>Directory listing</dt>
                <dd>{profile.listedInDirectory ? 'Listed' : 'Not listed'}</dd>
              </div>
              <div className="admin-user-details__wide">
                <dt>Cabin location</dt>
                <dd>
                  {[profile.cabinBuilding, profile.cabinFloor, profile.cabinRoom]
                    .filter(Boolean)
                    .join(' · ') || 'Not assigned'}
                </dd>
              </div>
              {profile.cabinDescription && (
                <div className="admin-user-details__wide">
                  <dt>Cabin directions</dt><dd>{profile.cabinDescription}</dd>
                </div>
              )}
              <div className="admin-user-details__wide">
                <dt>Research interests</dt>
                <dd>{profile.researchInterests || 'Not provided'}</dd>
              </div>
              <div className="admin-user-details__wide">
                <dt>Biography</dt>
                <dd>{profile.biography || 'Not provided'}</dd>
              </div>
              <div className="admin-user-details__wide">
                <dt>Professional experience</dt>
                <dd>{profile.professionalExperience || 'Not provided'}</dd>
              </div>
            </dl>
            <div className="admin-user-dialog__actions">
              <button
                className="admin-user-button admin-user-button--secondary"
                onClick={onClose}
                type="button"
              >
                Close
              </button>
            </div>
          </div>
        ) : (
          <form className="faculty-profile-form" onSubmit={submit}>
            <p className="admin-user-dialog__copy">
              Provisioning for <strong>{dialog.user.name}</strong> ({dialog.user.email}).
              This updates the existing account; it does not create a user.
            </p>
            {error && (
              <div className="admin-user-alert faculty-profile-form__wide" role="alert">
                <AlertCircle aria-hidden="true" size={17} />
                {error}
              </div>
            )}
            {departmentsError && (
              <div className="admin-user-alert faculty-profile-form__wide" role="alert">
                <AlertCircle aria-hidden="true" size={17} />
                {departmentsError}
              </div>
            )}
            {!departmentsError && !departments.length && !departmentsLoading && (
              <div className="admin-user-alert faculty-profile-form__wide" role="alert">
                No active departments are available. Add or activate one in{' '}
                <Link to="/admin/departments">Department Management</Link>, then reopen this form.
              </div>
            )}

            <label className="faculty-profile-input faculty-profile-form__wide">
              Office phone
              <input
                aria-invalid={Boolean(fieldErrors.phone)}
                autoComplete="tel"
                maxLength={20}
                onChange={(event) => updateField('phone', event.target.value)}
                type="tel"
                value={draft.phone}
              />
              {fieldErrors.phone && <span role="alert">{fieldErrors.phone}</span>}
              <small>This updates the contact number on the linked login account.</small>
            </label>

            <label className="faculty-profile-input">
              Faculty number
              <input
                aria-invalid={Boolean(fieldErrors.facultyNumber)}
                autoComplete="off"
                maxLength={30}
                onChange={(event) => updateField('facultyNumber', event.target.value)}
                required
                value={draft.facultyNumber}
              />
              {fieldErrors.facultyNumber && <span role="alert">{fieldErrors.facultyNumber}</span>}
            </label>

            <label className="faculty-profile-input">
              Department
              <select
                aria-invalid={Boolean(fieldErrors.departmentId)}
                onChange={(event) => updateField('departmentId', event.target.value)}
                required
                value={draft.departmentId}
              >
                <option value="">Select department</option>
                {departments.map((department) => (
                  <option key={department.departmentId} value={department.departmentId}>
                    {department.name} ({department.code})
                  </option>
                ))}
              </select>
              {fieldErrors.departmentId && <span role="alert">{fieldErrors.departmentId}</span>}
            </label>

            <label className="faculty-profile-input">
              Designation
              <input
                aria-invalid={Boolean(fieldErrors.designation)}
                maxLength={100}
                onChange={(event) => updateField('designation', event.target.value)}
                required
                value={draft.designation}
              />
              {fieldErrors.designation && <span role="alert">{fieldErrors.designation}</span>}
            </label>

            <label className="faculty-profile-input">
              Office building
              <input
                aria-invalid={Boolean(fieldErrors.cabinBuilding)}
                maxLength={100}
                onChange={(event) => updateField('cabinBuilding', event.target.value)}
                value={draft.cabinBuilding}
              />
              {fieldErrors.cabinBuilding && <span role="alert">{fieldErrors.cabinBuilding}</span>}
            </label>

            <label className="faculty-profile-input">
              Cabin / room
              <input
                aria-invalid={Boolean(fieldErrors.cabinRoom)}
                maxLength={30}
                onChange={(event) => updateField('cabinRoom', event.target.value)}
                value={draft.cabinRoom}
              />
              {fieldErrors.cabinRoom && <span role="alert">{fieldErrors.cabinRoom}</span>}
            </label>

            <label className="faculty-profile-input">
              Floor
              <input
                aria-invalid={Boolean(fieldErrors.cabinFloor)}
                maxLength={10}
                onChange={(event) => updateField('cabinFloor', event.target.value)}
                value={draft.cabinFloor}
              />
              {fieldErrors.cabinFloor && <span role="alert">{fieldErrors.cabinFloor}</span>}
            </label>

            <label className="faculty-profile-input faculty-profile-form__wide">
              Cabin directions / landmarks
              <input
                aria-invalid={Boolean(fieldErrors.cabinDescription)}
                maxLength={255}
                onChange={(event) => updateField('cabinDescription', event.target.value)}
                value={draft.cabinDescription}
              />
              {fieldErrors.cabinDescription && (
                <span role="alert">{fieldErrors.cabinDescription}</span>
              )}
            </label>

            <label className="faculty-profile-input">
              Qualification
              <input
                aria-invalid={Boolean(fieldErrors.qualification)}
                maxLength={255}
                onChange={(event) => updateField('qualification', event.target.value)}
                value={draft.qualification}
              />
              {fieldErrors.qualification && <span role="alert">{fieldErrors.qualification}</span>}
            </label>

            <label className="faculty-profile-input faculty-profile-form__wide">
              Research interests
              <input
                aria-invalid={Boolean(fieldErrors.researchInterests)}
                maxLength={500}
                onChange={(event) => updateField('researchInterests', event.target.value)}
                value={draft.researchInterests}
              />
              {fieldErrors.researchInterests && (
                <span role="alert">{fieldErrors.researchInterests}</span>
              )}
            </label>

            <label className="faculty-profile-input faculty-profile-form__wide">
              Biography
              <textarea
                aria-invalid={Boolean(fieldErrors.biography)}
                maxLength={16000}
                onChange={(event) => updateField('biography', event.target.value)}
                rows={4}
                value={draft.biography}
              />
              {fieldErrors.biography && <span role="alert">{fieldErrors.biography}</span>}
            </label>

            <label className="faculty-profile-input faculty-profile-form__wide">
              Professional experience
              <textarea
                aria-invalid={Boolean(fieldErrors.professionalExperience)}
                maxLength={16000}
                onChange={(event) => updateField('professionalExperience', event.target.value)}
                rows={4}
                value={draft.professionalExperience}
              />
              {fieldErrors.professionalExperience && (
                <span role="alert">{fieldErrors.professionalExperience}</span>
              )}
            </label>

            <label className="faculty-profile-input">
              Joined on
              <input
                aria-invalid={Boolean(fieldErrors.joinedOn)}
                onChange={(event) => updateField('joinedOn', event.target.value)}
                type="date"
                value={draft.joinedOn}
              />
              {fieldErrors.joinedOn && <span role="alert">{fieldErrors.joinedOn}</span>}
            </label>

            <label className="faculty-profile-checkbox">
              <input
                checked={draft.listedInDirectory}
                onChange={(event) => updateField('listedInDirectory', event.target.checked)}
                type="checkbox"
              />
              List this faculty profile in the student directory
            </label>

            <div className="admin-user-dialog__actions faculty-profile-form__wide">
              <button
                className="admin-user-button admin-user-button--secondary"
                disabled={isSaving}
                onClick={onClose}
                type="button"
              >
                Cancel
              </button>
              <button
                className="admin-user-button admin-user-button--primary"
                disabled={isSaving || departments.length === 0 || Boolean(departmentsError)}
                type="submit"
              >
                {isSaving ? (
                  <>
                    <LoaderCircle aria-hidden="true" className="spinner" size={16} />
                    Saving...
                  </>
                ) : dialog.mode === 'create' ? (
                  'Create faculty profile'
                ) : (
                  'Save changes'
                )}
              </button>
            </div>
          </form>
        )}
      </section>
    </div>
  )
}

export default function AdminFacultyManagementPage() {
  const [tab, setTab] = useState('pending')
  const [search, setSearch] = useState('')
  const [page, setPage] = useState(0)
  const [size, setSize] = useState(20)
  const [refreshKey, setRefreshKey] = useState(0)
  const [listState, setListState] = useState({ key: '', data: null, error: '' })
  const [departmentState, setDepartmentState] = useState({
    departments: [],
    error: '',
    loading: true,
  })
  const [departmentRefreshKey, setDepartmentRefreshKey] = useState(0)
  const [notice, setNotice] = useState('')
  const [dialog, setDialog] = useState(null)
  const [statusChangingUserId, setStatusChangingUserId] = useState(null)
  const requestKey = `${tab}:${page}:${size}:${search.trim()}:${refreshKey}`
  const isLoading = listState.key !== requestKey
  const pageData = isLoading ? null : listState.data
  const loadError = isLoading ? '' : listState.error
  const rows = tab === 'pending'
    ? pageData?.candidates ?? []
    : pageData?.profiles ?? []

  useEffect(() => {
    const controller = new AbortController()
    const load = tab === 'pending'
      ? listFacultyProfilesNeedingProvisioning(
        { page, size, search: search.trim() },
        controller.signal,
      )
      : listProvisionedFacultyProfiles(
        { page, size, search: search.trim() },
        controller.signal,
      )

    load
      .then((result) => {
        if (page > 0 && page >= result.totalPages) {
          setPage(Math.max(0, result.totalPages - 1))
          return
        }
        setListState({ key: requestKey, data: result, error: '' })
      })
      .catch((error) => {
        if (!controller.signal.aborted) {
          setListState({
            key: requestKey,
            data: null,
            error: getApiErrorMessage(
              error,
              error instanceof Error ? error.message : 'Faculty profiles could not be loaded.',
            ),
          })
        }
      })

    return () => controller.abort()
  }, [page, refreshKey, requestKey, search, size, tab])

  useEffect(() => {
    const controller = new AbortController()
    listFacultyDepartments(controller.signal)
      .then((departments) => {
        setDepartmentState({ departments, error: '', loading: false })
      })
      .catch((error) => {
        if (!controller.signal.aborted) {
          setDepartmentState({
            departments: [],
            error: getApiErrorMessage(
              error,
              error instanceof Error ? error.message : 'Departments could not be loaded.',
            ),
            loading: false,
          })
        }
      })
    return () => controller.abort()
  }, [departmentRefreshKey])

  function changeTab(nextTab) {
    setTab(nextTab)
    setPage(0)
    setNotice('')
  }

  async function openProfile(mode, user) {
    if (mode === 'create') {
      setDialog({ mode, user, profile: null, loading: false, error: '' })
      return
    }
    setDialog({ mode, user, profile: null, loading: true, error: '' })
    try {
      const profile = await getAdminFacultyProfile(user.userId)
      setDialog({ mode, user, profile, loading: false, error: '' })
    } catch (error) {
      setDialog({
        mode,
        user,
        profile: null,
        loading: false,
        error: getApiErrorMessage(
          error,
          error instanceof Error ? error.message : 'The faculty profile could not be loaded.',
        ),
      })
    }
  }

  async function saveProfile(draft) {
    const userId = dialog.user.userId
    const result = dialog.mode === 'create'
      ? await createFacultyProfile(userId, draft)
      : await updateFacultyProfile(userId, draft)
    setDialog(null)
    setPage(0)
    setRefreshKey((current) => current + 1)
    setNotice(dialog.mode === 'create'
      ? `${result.name}'s faculty profile was created.`
      : `${result.name}'s faculty profile was updated.`)
  }

  async function changeProfileStatus(profile) {
    setStatusChangingUserId(profile.userId)
    setNotice('')
    try {
      await setFacultyProfileActive(profile.userId, !profile.active)
      setNotice(`${profile.name}'s faculty profile was ${profile.active ? 'deactivated' : 'activated'}.`)
      setRefreshKey((current) => current + 1)
    } catch (error) {
      setListState((current) => ({
        ...current,
        error: getApiErrorMessage(
          error,
          error instanceof Error ? error.message : 'The faculty profile status could not be changed.',
        ),
      }))
    } finally {
      setStatusChangingUserId(null)
    }
  }

  function retryList() {
    setRefreshKey((current) => current + 1)
  }

  return (
    <div className="dashboard-page admin-user-page admin-faculty-page">
      <header className="dashboard-page-heading">
        <div>
          <span className="dashboard-overline">ADMIN WORKSPACE</span>
          <h1>Faculty management</h1>
          <p>Complete faculty profiles for approved accounts and maintain their directory details.</p>
        </div>
      </header>

      {notice && (
        <div aria-live="polite" className="admin-user-notice" role="status">
          <Check aria-hidden="true" size={17} />
          <span>{notice}</span>
          <button aria-label="Dismiss success message" onClick={() => setNotice('')} type="button">
            <X aria-hidden="true" size={16} />
          </button>
        </div>
      )}

      <div aria-label="Faculty profile status" className="faculty-profile-tabs" role="tablist">
        <button
          aria-selected={tab === 'pending'}
          className={tab === 'pending' ? 'faculty-profile-tab faculty-profile-tab--active' : 'faculty-profile-tab'}
          onClick={() => changeTab('pending')}
          role="tab"
          type="button"
        >
          Needs profile
        </button>
        <button
          aria-selected={tab === 'provisioned'}
          className={tab === 'provisioned' ? 'faculty-profile-tab faculty-profile-tab--active' : 'faculty-profile-tab'}
          onClick={() => changeTab('provisioned')}
          role="tab"
          type="button"
        >
          Provisioned profiles
        </button>
      </div>

      {loadError && (
        <div className="admin-user-alert" role="alert">
          <AlertCircle aria-hidden="true" size={17} />
          <span>{loadError}</span>
          <button className="admin-user-alert__retry" onClick={retryList} type="button">
            Retry
          </button>
        </div>
      )}

      {departmentState.error && (
        <div className="admin-user-alert" role="alert">
          <AlertCircle aria-hidden="true" size={17} />
          <span>{departmentState.error}</span>
          <button
            className="admin-user-alert__retry"
            onClick={() => {
              setDepartmentState((current) => ({ ...current, loading: true, error: '' }))
              setDepartmentRefreshKey((current) => current + 1)
            }}
            type="button"
          >
            Retry departments
          </button>
        </div>
      )}

      <section aria-label="Faculty profile list" className="admin-user-table-card">
        <div className="admin-user-table-card__heading">
          <div>
            <h2>{tab === 'pending' ? 'Approved accounts needing a profile' : 'Provisioned faculty profiles'}</h2>
            {pageData && (
              <p>{pageData.totalElements} {pageData.totalElements === 1 ? 'faculty account' : 'faculty accounts'}</p>
            )}
          </div>
          <label className="admin-user-search">
            <Search aria-hidden="true" size={16} />
            <span className="visually-hidden">Search by name, email or employee ID</span>
            <input
              autoComplete="off"
              onChange={(event) => {
                setPage(0)
                setSearch(event.target.value)
              }}
              placeholder="Name, email or employee ID"
              type="search"
              value={search}
            />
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
              {PAGE_SIZES.map((pageSize) => (
                <option key={pageSize} value={pageSize}>{pageSize}</option>
              ))}
            </select>
          </label>
        </div>

        <div className="admin-user-table-scroll">
          <table className="admin-user-table">
            <thead>
              <tr>
                <th scope="col">Faculty account</th>
                <th scope="col">Contact</th>
                {tab === 'provisioned' && (
                  <>
                    <th scope="col">Employee ID</th>
                    <th scope="col">Department</th>
                    <th scope="col">Designation</th>
                    <th scope="col">Profile status</th>
                    <th scope="col">Directory</th>
                  </>
                )}
                <th scope="col">Actions</th>
              </tr>
            </thead>
            <tbody>
              {isLoading ? (
                <tr>
                  <td className="admin-user-table__message" colSpan={tab === 'pending' ? 3 : 8}>
                    <LoaderCircle aria-hidden="true" className="spinner" size={20} />
                    Loading faculty profiles...
                  </td>
                </tr>
              ) : loadError ? (
                <tr>
                  <td className="admin-user-table__message" colSpan={tab === 'pending' ? 3 : 8}>
                    Faculty list is unavailable.
                  </td>
                </tr>
              ) : rows.length === 0 ? (
                <tr>
                  <td
                    className="admin-user-table__message admin-user-table__empty"
                    colSpan={tab === 'pending' ? 3 : 8}
                  >
                    <CircleUserRound aria-hidden="true" size={25} />
                    <strong>
                      {tab === 'pending'
                        ? 'All active faculty accounts have profiles'
                        : 'No faculty profiles are provisioned yet'}
                    </strong>
                    <span>
                      {tab === 'pending'
                        ? 'Approved faculty accounts without a profile will appear here.'
                        : 'Completed faculty profiles will appear here.'}
                    </span>
                  </td>
                </tr>
              ) : rows.map((row) => (
                <tr key={row.userId}>
                  <td className="admin-user-table__name">{row.name}</td>
                  <td>
                    <span>{row.email}</span>
                    <br />
                    <span>{row.phone || 'No phone on account'}</span>
                  </td>
                  {tab === 'provisioned' && (
                    <>
                      <td>{row.facultyNumber}</td>
                      <td>{row.departmentName} ({row.departmentCode})</td>
                      <td>{row.designation}</td>
                      <td>{row.active ? 'Active' : 'Inactive'}</td>
                      <td>{row.listedInDirectory ? 'Listed' : 'Not listed'}</td>
                    </>
                  )}
                  <td>
                    <div className="admin-user-row-actions">
                      {tab === 'pending' ? (
                        <button
                          className="admin-user-action admin-user-action--success"
                          disabled={departmentState.loading || Boolean(departmentState.error)}
                          onClick={() => openProfile('create', row)}
                          type="button"
                        >
                          <Plus aria-hidden="true" size={14} />
                          Complete profile
                        </button>
                      ) : (
                        <>
                          <button
                            className="admin-user-action admin-user-action--view"
                            onClick={() => openProfile('view', row)}
                            type="button"
                          >
                            <Eye aria-hidden="true" size={14} />
                            View
                          </button>
                          <button
                            className="admin-user-action"
                            disabled={departmentState.loading || Boolean(departmentState.error)}
                            onClick={() => openProfile('edit', row)}
                            type="button"
                          >
                            <Pencil aria-hidden="true" size={14} />
                            Edit
                          </button>
                          <button
                            className="admin-user-action"
                            disabled={statusChangingUserId === row.userId}
                            onClick={() => changeProfileStatus(row)}
                            type="button"
                          >
                            {statusChangingUserId === row.userId
                              ? 'Saving...'
                              : row.active ? 'Deactivate' : 'Activate'}
                          </button>
                        </>
                      )}
                    </div>
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>

        <div aria-label="Faculty profile pagination" className="admin-user-pagination">
          <span>
            Page {pageData ? pageData.page + 1 : page + 1} of {pageData?.totalPages ?? 0}
          </span>
          <div>
            <button
              aria-label="Previous page"
              className="admin-user-page-button"
              disabled={isLoading || page <= 0}
              onClick={() => setPage((current) => Math.max(0, current - 1))}
              type="button"
            >
              <ChevronLeft aria-hidden="true" size={15} />
              Previous
            </button>
            <button
              aria-label="Next page"
              className="admin-user-page-button"
              disabled={isLoading || !pageData || page + 1 >= pageData.totalPages}
              onClick={() => setPage((current) => current + 1)}
              type="button"
            >
              Next
              <ChevronRight aria-hidden="true" size={15} />
            </button>
          </div>
        </div>
      </section>

      {dialog && (
        <FacultyProfileDialog
          key={`${dialog.mode}-${dialog.user.userId}-${dialog.loading ? 'loading' : 'ready'}`}
          departments={departmentState.departments}
          departmentsError={departmentState.error}
          departmentsLoading={departmentState.loading}
          dialog={dialog}
          onClose={() => setDialog(null)}
          onSave={saveProfile}
        />
      )}
    </div>
  )
}
