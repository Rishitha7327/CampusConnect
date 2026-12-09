import { useEffect, useState } from 'react'
import {
  AlertCircle,
  Archive,
  Check,
  ChevronLeft,
  ChevronRight,
  CirclePlus,
  LoaderCircle,
  Megaphone,
  Pencil,
  Search,
  Send,
  X,
} from 'lucide-react'
import {
  archiveAnnouncement,
  createAnnouncement,
  listAdminAnnouncements,
  publishAnnouncement,
  updateAnnouncement,
} from '../services/announcements.js'
import { listManagedDepartments } from '../services/departments.js'
import { getApiErrorMessage } from '../services/authErrors.js'

const STATUSES = ['DRAFT', 'PUBLISHED', 'ARCHIVED']
const PRIORITIES = ['LOW', 'NORMAL', 'HIGH', 'URGENT']
const PAGE_SIZES = [10, 20, 50]

function dateTimeInput(value) {
  if (!value) return ''
  const parsed = new Date(value.endsWith('Z') ? value : `${value}Z`)
  if (Number.isNaN(parsed.getTime())) return ''
  return new Date(parsed.getTime() - parsed.getTimezoneOffset() * 60000)
    .toISOString()
    .slice(0, 16)
}

function dateTimeRequest(value) {
  if (!value) return null
  const parsed = new Date(value)
  return Number.isNaN(parsed.getTime()) ? null : parsed.toISOString().slice(0, 19)
}

function formatDate(value) {
  if (!value) return '—'
  const date = new Date(value.endsWith('Z') ? value : `${value}Z`)
  return Number.isNaN(date.getTime())
    ? '—'
    : new Intl.DateTimeFormat(undefined, { dateStyle: 'medium', timeStyle: 'short' }).format(date)
}

function emptyForm() {
  return {
    title: '',
    body: '',
    priority: 'NORMAL',
    pinned: false,
    publishAt: '',
    expiresAt: '',
    targetRoles: [],
    targetDepartmentIds: [],
  }
}

function AnnouncementEditor({ initial, departments, onClose, onSave }) {
  const [form, setForm] = useState(initial || emptyForm())
  const [error, setError] = useState('')
  const [isSaving, setIsSaving] = useState(false)

  function update(field, value) {
    setForm((current) => ({ ...current, [field]: value }))
  }

  function toggleRole(role) {
    setForm((current) => ({
      ...current,
      targetRoles: current.targetRoles.includes(role)
        ? current.targetRoles.filter((item) => item !== role)
        : [...current.targetRoles, role],
    }))
  }

  function toggleDepartment(departmentId) {
    setForm((current) => ({
      ...current,
      targetDepartmentIds: current.targetDepartmentIds.includes(departmentId)
        ? current.targetDepartmentIds.filter((item) => item !== departmentId)
        : [...current.targetDepartmentIds, departmentId],
    }))
  }

  async function submit(event) {
    event.preventDefault()
    setError('')
    setIsSaving(true)
    try {
      await onSave({
        title: form.title.trim(),
        body: form.body.trim(),
        priority: form.priority,
        pinned: form.pinned,
        publishAt: dateTimeRequest(form.publishAt),
        expiresAt: dateTimeRequest(form.expiresAt),
        targetRoles: form.targetRoles,
        targetDepartmentIds: form.targetDepartmentIds,
      })
    } catch (requestError) {
      setError(getApiErrorMessage(
        requestError,
        requestError instanceof Error ? requestError.message : 'Announcement could not be saved.',
      ))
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
        aria-labelledby="announcement-editor-heading"
        aria-modal="true"
        className="admin-user-dialog announcement-editor"
        role="dialog"
      >
        <header className="admin-user-dialog__header">
          <div>
            <span className="dashboard-overline">ANNOUNCEMENT</span>
            <h2 id="announcement-editor-heading">
              {initial ? 'Edit announcement' : 'Create announcement'}
            </h2>
          </div>
          <button
            aria-label="Close announcement editor"
            className="admin-user-icon-button"
            disabled={isSaving}
            onClick={onClose}
            type="button"
          >
            <X aria-hidden="true" size={18} />
          </button>
        </header>
        {error && <div className="admin-user-alert" role="alert"><AlertCircle size={17} />{error}</div>}
        <form className="announcement-editor__form" onSubmit={submit}>
          <label className="announcement-editor__wide">
            Title
            <input
              maxLength={200}
              onChange={(event) => update('title', event.target.value)}
              required
              value={form.title}
            />
          </label>
          <label>
            Priority
            <select onChange={(event) => update('priority', event.target.value)} value={form.priority}>
              {PRIORITIES.map((priority) => <option key={priority} value={priority}>{priority}</option>)}
            </select>
          </label>
          <label className="announcement-editor__check">
            <input
              checked={form.pinned}
              onChange={(event) => update('pinned', event.target.checked)}
              type="checkbox"
            />
            Pin to the top of the feed
          </label>
          <label className="announcement-editor__wide">
            Description
            <textarea
              maxLength={60000}
              onChange={(event) => update('body', event.target.value)}
              required
              rows={7}
              value={form.body}
            />
          </label>
          <label>
            Publish date (optional)
            <input
              onChange={(event) => update('publishAt', event.target.value)}
              type="datetime-local"
              value={form.publishAt}
            />
          </label>
          <label>
            Expiry date (optional)
            <input
              onChange={(event) => update('expiresAt', event.target.value)}
              type="datetime-local"
              value={form.expiresAt}
            />
          </label>
          <fieldset className="announcement-editor__wide">
            <legend>Audience</legend>
            <p className="announcement-editor__hint">
              Leave both selections empty to show this announcement to everyone.
            </p>
            <div className="announcement-editor__choices">
              {['STUDENT', 'FACULTY'].map((role) => (
                <label key={role}>
                  <input
                    checked={form.targetRoles.includes(role)}
                    onChange={() => toggleRole(role)}
                    type="checkbox"
                  />
                  {role === 'STUDENT' ? 'Students' : 'Faculty'}
                </label>
              ))}
            </div>
            {departments.length > 0 && (
              <div className="announcement-editor__departments">
                <span>Departments</span>
                <div className="announcement-editor__choices">
                  {departments.map((department) => (
                    <label key={department.departmentId}>
                      <input
                        checked={form.targetDepartmentIds.includes(department.departmentId)}
                        onChange={() => toggleDepartment(department.departmentId)}
                        type="checkbox"
                      />
                      {department.name}
                    </label>
                  ))}
                </div>
              </div>
            )}
          </fieldset>
          <div className="admin-user-dialog__actions announcement-editor__wide">
            <button
              className="admin-user-button admin-user-button--secondary"
              disabled={isSaving}
              onClick={onClose}
              type="button"
            >
              Cancel
            </button>
            <button className="admin-user-button admin-user-button--primary" disabled={isSaving} type="submit">
              {isSaving ? <LoaderCircle aria-hidden="true" className="spinner" size={16} /> : null}
              {initial ? 'Save changes' : 'Save draft'}
            </button>
          </div>
        </form>
      </section>
    </div>
  )
}

export default function AdminAnnouncementsPage() {
  const [searchInput, setSearchInput] = useState('')
  const [filters, setFilters] = useState({ search: '', status: '' })
  const [page, setPage] = useState(0)
  const [size, setSize] = useState(20)
  const [refreshKey, setRefreshKey] = useState(0)
  const [listState, setListState] = useState({ key: null, pageData: null, error: '' })
  const [departments, setDepartments] = useState([])
  const [departmentError, setDepartmentError] = useState('')
  const [notice, setNotice] = useState('')
  const [editor, setEditor] = useState(null)
  const [actionError, setActionError] = useState('')
  const requestKey = JSON.stringify([page, size, filters, refreshKey])
  const isLoading = listState.key !== requestKey
  const pageData = isLoading ? null : listState.pageData
  const loadError = isLoading ? '' : listState.error

  useEffect(() => {
    const controller = new AbortController()
    listManagedDepartments(controller.signal)
      .then((items) => setDepartments(items.filter((department) => department.active)))
      .catch((error) => {
        if (!controller.signal.aborted) {
          setDepartmentError(getApiErrorMessage(
            error,
            error instanceof Error ? error.message : 'Department targeting is unavailable.',
          ))
        }
      })
    return () => controller.abort()
  }, [])

  useEffect(() => {
    const controller = new AbortController()
    listAdminAnnouncements({
      page,
      size,
      search: filters.search || undefined,
      status: filters.status || undefined,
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
              error instanceof Error ? error.message : 'Announcements could not be loaded.',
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

  async function saveAnnouncement(values) {
    if (editor.announcement) {
      await updateAnnouncement(editor.announcement.announcementId, values)
      setNotice('Announcement changes were saved.')
    } else {
      await createAnnouncement(values)
      setNotice('Announcement draft was created.')
    }
    setEditor(null)
    setRefreshKey((current) => current + 1)
  }

  async function runAction(announcement, action) {
    if (action === 'archive'
      && !window.confirm(`Archive "${announcement.title}"? It will no longer appear in user feeds.`)) {
      return
    }
    setActionError('')
    try {
      if (action === 'publish') {
        await publishAnnouncement(announcement.announcementId)
        setNotice('Announcement was published.')
      } else {
        await archiveAnnouncement(announcement.announcementId)
        setNotice('Announcement was archived.')
      }
      setRefreshKey((current) => current + 1)
    } catch (error) {
      setActionError(getApiErrorMessage(
        error,
        error instanceof Error ? error.message : 'Announcement status could not be changed.',
      ))
    }
  }

  const announcements = pageData?.announcements ?? []

  return (
    <div className="dashboard-page admin-user-page">
      <header className="dashboard-page-heading">
        <div>
          <span className="dashboard-overline">ADMIN WORKSPACE</span>
          <h1>Announcements</h1>
          <p>Create, schedule, target, publish, and archive announcements for the campus community.</p>
        </div>
        <button
          className="admin-user-button admin-user-button--primary"
          onClick={() => setEditor({ announcement: null, values: emptyForm() })}
          type="button"
        >
          <CirclePlus aria-hidden="true" size={17} /> New announcement
        </button>
      </header>

      {notice && (
        <div aria-live="polite" className="admin-user-notice" role="status">
          <Check aria-hidden="true" size={17} />
          <span>{notice}</span>
          <button aria-label="Dismiss message" onClick={() => setNotice('')} type="button"><X size={16} /></button>
        </div>
      )}
      {(loadError || actionError || departmentError) && (
        <div className="admin-user-alert" role="alert">
          <AlertCircle aria-hidden="true" size={17} />
          <span>{loadError || actionError || `Department targeting is unavailable: ${departmentError}`}</span>
          {loadError && (
            <button className="admin-user-alert__retry" onClick={() => setRefreshKey((value) => value + 1)} type="button">
              Retry
            </button>
          )}
        </div>
      )}

      <section aria-label="Announcement search and filters" className="admin-user-toolbar">
        <form className="admin-user-search" onSubmit={applySearch}>
          <label className="visually-hidden" htmlFor="announcement-search">Search announcements</label>
          <Search aria-hidden="true" size={17} />
          <input
            id="announcement-search"
            maxLength={255}
            onChange={(event) => setSearchInput(event.target.value)}
            placeholder="Search title or description"
            type="search"
            value={searchInput}
          />
          <button className="admin-user-button admin-user-button--primary" type="submit">Search</button>
        </form>
        <label className="admin-user-filter">
          <span>Status</span>
          <select
            onChange={(event) => {
              setPage(0)
              setFilters((current) => ({ ...current, status: event.target.value }))
            }}
            value={filters.status}
          >
            <option value="">All statuses</option>
            {STATUSES.map((status) => <option key={status} value={status}>{status}</option>)}
          </select>
        </label>
        <label className="admin-user-filter admin-user-filter--page-size">
          <span>Rows</span>
          <select onChange={(event) => { setPage(0); setSize(Number(event.target.value)) }} value={size}>
            {PAGE_SIZES.map((pageSize) => <option key={pageSize} value={pageSize}>{pageSize}</option>)}
          </select>
        </label>
      </section>

      <section aria-label="Announcement records" className="admin-user-table-card">
        <div className="admin-user-table-card__heading">
          <div>
            <h2>Announcement records</h2>
            {pageData && <p>{pageData.totalElements} total</p>}
          </div>
        </div>
        <div className="admin-user-table-scroll">
          <table className="admin-user-table">
            <thead>
              <tr>
                <th scope="col">Announcement</th>
                <th scope="col">Priority</th>
                <th scope="col">Audience</th>
                <th scope="col">Publish date</th>
                <th scope="col">Expiry</th>
                <th scope="col">Status</th>
                <th scope="col">Actions</th>
              </tr>
            </thead>
            <tbody>
              {isLoading ? (
                <tr><td className="admin-user-table__message" colSpan={7}>
                  <LoaderCircle aria-hidden="true" className="spinner" size={20} /> Loading announcements...
                </td></tr>
              ) : loadError ? (
                <tr><td className="admin-user-table__message" colSpan={7}>Announcement list is unavailable.</td></tr>
              ) : announcements.length === 0 ? (
                <tr><td className="admin-user-table__message admin-user-table__empty" colSpan={7}>
                  <Megaphone aria-hidden="true" size={25} />
                  <strong>No announcements found</strong>
                  <span>Create a draft or change the search and filters.</span>
                </td></tr>
              ) : announcements.map((announcement) => (
                <tr key={announcement.announcementId}>
                  <td className="admin-user-table__name">
                    {announcement.pinned && <span className="announcement-pin">Pinned · </span>}
                    {announcement.title}
                    <small className="admin-student-email">{announcement.body}</small>
                  </td>
                  <td>{announcement.priority}</td>
                  <td>
                    {announcement.targetRoles.length === 0 && announcement.targetDepartmentIds.length === 0
                      ? 'Everyone'
                      : [
                        ...announcement.targetRoles,
                        ...announcement.targetDepartmentIds.map((id) => `Dept ${id}`),
                      ].join(', ')}
                  </td>
                  <td>{formatDate(announcement.publishAt || announcement.publishedAt)}</td>
                  <td>{formatDate(announcement.expiresAt)}</td>
                  <td><span className={`admin-user-status admin-user-status--${announcement.status.toLowerCase()}`}>{announcement.status}</span></td>
                  <td>
                    <div className="admin-user-row-actions">
                      <button
                        className="admin-user-action admin-user-action--view"
                        onClick={() => setEditor({
                          announcement,
                          values: {
                            title: announcement.title,
                            body: announcement.body,
                            priority: announcement.priority,
                            pinned: announcement.pinned,
                            publishAt: dateTimeInput(announcement.publishAt),
                            expiresAt: dateTimeInput(announcement.expiresAt),
                            targetRoles: announcement.targetRoles,
                            targetDepartmentIds: announcement.targetDepartmentIds,
                          },
                        })}
                        type="button"
                      >
                        <Pencil aria-hidden="true" size={15} /><span>Edit</span>
                      </button>
                      {announcement.status !== 'PUBLISHED' && (
                        <button
                          className="admin-user-action admin-user-action--success"
                          onClick={() => runAction(announcement, 'publish')}
                          type="button"
                        >
                          <Send aria-hidden="true" size={14} /><span>Publish</span>
                        </button>
                      )}
                      {announcement.status !== 'ARCHIVED' && (
                        <button
                          className="admin-user-action admin-user-action--danger"
                          onClick={() => runAction(announcement, 'archive')}
                          type="button"
                        >
                          <Archive aria-hidden="true" size={14} /><span>Archive</span>
                        </button>
                      )}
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

      {editor && (
        <AnnouncementEditor
          departments={departments}
          initial={editor.announcement ? editor.values : null}
          onClose={() => setEditor(null)}
          onSave={saveAnnouncement}
        />
      )}
    </div>
  )
}
