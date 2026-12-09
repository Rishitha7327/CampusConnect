import { useEffect, useState } from 'react'
import {
  AlertCircle,
  Building2,
  Check,
  CirclePlus,
  LoaderCircle,
  Pencil,
  Plus,
  X,
} from 'lucide-react'
import { Link } from 'react-router-dom'
import { getApiErrorMessage, getApiFieldErrors } from '../services/authErrors.js'
import {
  createDepartment,
  listManagedDepartments,
  setDepartmentActive,
  updateDepartment,
} from '../services/departments.js'

function DepartmentDialog({ department, onClose, onSave }) {
  const [draft, setDraft] = useState({
    code: department?.code ?? '',
    name: department?.name ?? '',
    description: department?.description ?? '',
  })
  const [error, setError] = useState('')
  const [fieldErrors, setFieldErrors] = useState({})
  const [isSaving, setIsSaving] = useState(false)

  function updateField(field, value) {
    setDraft((current) => ({ ...current, [field]: value }))
    setFieldErrors((current) => ({ ...current, [field]: '' }))
    setError('')
  }

  async function submit(event) {
    event.preventDefault()
    setError('')
    setFieldErrors({})
    setIsSaving(true)
    try {
      await onSave({
        code: draft.code.trim(),
        name: draft.name.trim(),
        description: draft.description.trim(),
      })
    } catch (requestError) {
      setError(getApiErrorMessage(
        requestError,
        requestError instanceof Error ? requestError.message : 'The department could not be saved.',
      ))
      setFieldErrors(getApiFieldErrors(requestError))
      setIsSaving(false)
    }
  }

  return (
    <div
      className="admin-user-overlay"
      onMouseDown={(event) => {
        if (event.target === event.currentTarget && !isSaving) onClose()
      }}
    >
      <section
        aria-labelledby="department-dialog-heading"
        aria-modal="true"
        className="admin-user-dialog"
        role="dialog"
      >
        <header className="admin-user-dialog__header">
          <div>
            <span className="dashboard-overline">DEPARTMENT MANAGEMENT</span>
            <h2 id="department-dialog-heading">
              {department ? 'Edit department' : 'Add department'}
            </h2>
          </div>
          <button
            aria-label="Close department form"
            className="admin-user-icon-button"
            disabled={isSaving}
            onClick={onClose}
            type="button"
          >
            <X aria-hidden="true" size={18} />
          </button>
        </header>

        <form className="faculty-profile-form" onSubmit={submit}>
          <p className="admin-user-dialog__copy faculty-profile-form__wide">
            Enter an approved campus department. New departments are active and immediately
            available in faculty provisioning.
          </p>
          {error && (
            <div className="admin-user-alert faculty-profile-form__wide" role="alert">
              <AlertCircle aria-hidden="true" size={17} />
              {error}
            </div>
          )}

          <label className="faculty-profile-input">
            Department code
            <input
              aria-invalid={Boolean(fieldErrors.code)}
              autoComplete="off"
              maxLength={20}
              onChange={(event) => updateField('code', event.target.value)}
              required
              value={draft.code}
            />
            {fieldErrors.code && <span role="alert">{fieldErrors.code}</span>}
          </label>

          <label className="faculty-profile-input">
            Department name
            <input
              aria-invalid={Boolean(fieldErrors.name)}
              maxLength={150}
              onChange={(event) => updateField('name', event.target.value)}
              required
              value={draft.name}
            />
            {fieldErrors.name && <span role="alert">{fieldErrors.name}</span>}
          </label>

          <label className="faculty-profile-input faculty-profile-form__wide">
            Description
            <textarea
              aria-invalid={Boolean(fieldErrors.description)}
              maxLength={500}
              onChange={(event) => updateField('description', event.target.value)}
              rows={3}
              value={draft.description}
            />
            {fieldErrors.description && <span role="alert">{fieldErrors.description}</span>}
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
              disabled={isSaving}
              type="submit"
            >
              {isSaving
                ? <LoaderCircle aria-hidden="true" className="spinner" size={15} />
                : department
                  ? <Pencil aria-hidden="true" size={15} />
                  : <Plus aria-hidden="true" size={15} />}
              {isSaving ? 'Saving...' : department ? 'Save department' : 'Create department'}
            </button>
          </div>
        </form>
      </section>
    </div>
  )
}

export default function AdminDepartmentManagementPage() {
  const [refreshKey, setRefreshKey] = useState(0)
  const [listState, setListState] = useState({
    key: null,
    status: 'loading',
    departments: [],
    error: '',
  })
  const [dialog, setDialog] = useState(null)
  const [notice, setNotice] = useState('')
  const [changingDepartmentId, setChangingDepartmentId] = useState(null)

  useEffect(() => {
    const controller = new AbortController()
    listManagedDepartments(controller.signal)
      .then((departments) => {
        setListState({
          key: refreshKey,
          status: 'ready',
          departments,
          error: '',
        })
      })
      .catch((error) => {
        if (!controller.signal.aborted) {
          setListState({
            key: refreshKey,
            status: 'error',
            departments: [],
            error: getApiErrorMessage(
              error,
              error instanceof Error ? error.message : 'Departments could not be loaded.',
            ),
          })
        }
      })
    return () => controller.abort()
  }, [refreshKey])

  const isLoading = listState.key !== refreshKey || listState.status === 'loading'
  const departments = isLoading || listState.status !== 'ready'
    ? []
    : listState.departments
  const loadError = listState.key === refreshKey && listState.status === 'error'
    ? listState.error
    : ''

  async function saveDepartment(draft) {
    const department = dialog.department
      ? await updateDepartment(dialog.department.departmentId, draft)
      : await createDepartment(draft)
    setDialog(null)
    setNotice(`${department.name} was ${dialog.department ? 'updated' : 'created'}.`)
    setRefreshKey((current) => current + 1)
  }

  async function toggleDepartment(department) {
    setChangingDepartmentId(department.departmentId)
    setNotice('')
    try {
      const updated = await setDepartmentActive(
        department.departmentId,
        !department.active,
      )
      setNotice(`${updated.name} was ${updated.active ? 'activated' : 'deactivated'}.`)
      setRefreshKey((current) => current + 1)
    } catch (error) {
      setListState((current) => ({
        ...current,
        key: refreshKey,
        status: 'error',
        error: getApiErrorMessage(
          error,
          error instanceof Error ? error.message : 'Department status could not be changed.',
        ),
      }))
    } finally {
      setChangingDepartmentId(null)
    }
  }

  return (
    <div className="dashboard-page admin-user-page">
      <header className="dashboard-page-heading">
        <div>
          <span className="dashboard-overline">ADMIN WORKSPACE</span>
          <h1>Department management</h1>
          <p>Maintain the approved departments available for faculty profiles.</p>
        </div>
        <button
          className="admin-user-button admin-user-button--primary"
          onClick={() => setDialog({ department: null })}
          type="button"
        >
          <CirclePlus aria-hidden="true" size={16} />
          Add department
        </button>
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

      <section aria-label="Department list" className="admin-user-table-card">
        <div className="admin-user-table-card__heading">
          <div>
            <h2>Departments</h2>
            {listState.key === refreshKey && listState.status === 'ready' && (
              <p>{departments.length} {departments.length === 1 ? 'department' : 'departments'}</p>
            )}
          </div>
        </div>

        <div className="admin-user-table-scroll">
          <table className="admin-user-table">
            <thead>
              <tr>
                <th scope="col">Department name</th>
                <th scope="col">Code</th>
                <th scope="col">Status</th>
                <th scope="col">Actions</th>
              </tr>
            </thead>
            <tbody>
              {isLoading ? (
                <tr>
                  <td className="admin-user-table__message" colSpan={4}>
                    <LoaderCircle aria-hidden="true" className="spinner" size={20} />
                    Loading departments...
                  </td>
                </tr>
              ) : loadError ? (
                <tr>
                  <td className="admin-user-table__message" colSpan={4}>
                    Department list is unavailable.
                  </td>
                </tr>
              ) : departments.length === 0 ? (
                <tr>
                  <td className="admin-user-table__message admin-user-table__empty" colSpan={4}>
                    <Building2 aria-hidden="true" size={25} />
                    <strong>No departments are configured</strong>
                    <span>Add only an approved campus department; no sample data is preloaded.</span>
                  </td>
                </tr>
              ) : departments.map((department) => (
                <tr key={department.departmentId}>
                  <td className="admin-user-table__name">{department.name}</td>
                  <td>{department.code}</td>
                  <td>
                    <span className={`admin-user-status ${department.active
                      ? 'admin-user-status--active'
                      : 'admin-user-status--deactivated'}`}
                    >
                      {department.active ? 'Active' : 'Inactive'}
                    </span>
                  </td>
                  <td>
                    <div className="admin-user-row-actions">
                      <button
                        className="admin-user-action"
                        onClick={() => setDialog({ department })}
                        type="button"
                      >
                        <Pencil aria-hidden="true" size={14} />
                        Edit
                      </button>
                      <button
                        className="admin-user-action"
                        disabled={changingDepartmentId === department.departmentId}
                        onClick={() => toggleDepartment(department)}
                        type="button"
                      >
                        {changingDepartmentId === department.departmentId
                          ? 'Saving...'
                          : department.active ? 'Deactivate' : 'Activate'}
                      </button>
                    </div>
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
        {departments.length === 0 && !isLoading && !loadError && (
          <p className="admin-user-dialog__copy">
            Once an active department is added, it will appear in the faculty provisioning dropdown.
            {' '}
            <Link to="/admin/faculty">Return to faculty management</Link>.
          </p>
        )}
      </section>

      {dialog && (
        <DepartmentDialog
          department={dialog.department}
          onClose={() => setDialog(null)}
          onSave={saveDepartment}
        />
      )}
    </div>
  )
}
