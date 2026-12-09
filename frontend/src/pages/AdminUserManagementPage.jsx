import { useEffect, useState } from 'react'
import {
  AlertCircle,
  Check,
  ChevronLeft,
  ChevronRight,
  CircleUserRound,
  Eye,
  LoaderCircle,
  Search,
  X,
} from 'lucide-react'
import {
  changeAdminUserStatus,
  getAdminUser,
  listAdminUsers,
} from '../services/adminUsers.js'
import { getApiErrorMessage, getApiFieldErrors } from '../services/authErrors.js'

const ROLES = ['ADMIN', 'FACULTY', 'STUDENT']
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

function formatDate(value) {
  if (!value) {
    return '—'
  }
  const date = new Date(value)
  if (Number.isNaN(date.getTime())) {
    return '—'
  }
  return new Intl.DateTimeFormat(undefined, {
    dateStyle: 'medium',
    timeStyle: 'short',
  }).format(date)
}

function displayValue(value) {
  return value === null || value === undefined || value === '' ? '—' : value
}

function statusClass(status) {
  return `admin-user-status admin-user-status--${String(status)
    .toLowerCase()
    .replace(/[^a-z0-9-]/g, '')}`
}

function UserDetailsDialog({ user, loading, error, onClose }) {
  return (
    <div className="admin-user-overlay" onMouseDown={(event) => {
      if (event.target === event.currentTarget) {
        onClose()
      }
    }}>
      <section
        aria-labelledby="admin-user-details-heading"
        aria-modal="true"
        className="admin-user-dialog"
        role="dialog"
      >
        <header className="admin-user-dialog__header">
          <div>
            <span className="dashboard-overline">USER RECORD</span>
            <h2 id="admin-user-details-heading">User details</h2>
          </div>
          <button
            aria-label="Close user details"
            className="admin-user-icon-button"
            onClick={onClose}
            type="button"
          >
            <X aria-hidden="true" size={18} />
          </button>
        </header>

        {loading ? (
          <div aria-live="polite" className="admin-user-dialog__loading">
            <LoaderCircle aria-hidden="true" className="spinner" size={22} />
            Loading user details...
          </div>
        ) : error ? (
          <div className="admin-user-alert" role="alert">
            <AlertCircle aria-hidden="true" size={17} />
            {error}
          </div>
        ) : user ? (
          <div className="admin-user-details">
            <div className="admin-user-details__identity">
              <span className="admin-user-details__avatar" aria-hidden="true">
                <CircleUserRound size={25} />
              </span>
              <div>
                <h3>{user.name}</h3>
                <p>{user.email}</p>
              </div>
            </div>
            <dl className="admin-user-details__grid">
              <div>
                <dt>Role</dt>
                <dd>{user.role}</dd>
              </div>
              <div>
                <dt>Account status</dt>
                <dd><span className={statusClass(user.accountStatus)}>{user.accountStatus}</span></dd>
              </div>
              <div>
                <dt>Phone</dt>
                <dd>{displayValue(user.phone)}</dd>
              </div>
              <div>
                <dt>Email verified</dt>
                <dd>{user.emailVerifiedAt ? `Yes · ${formatDate(user.emailVerifiedAt)}` : 'No'}</dd>
              </div>
              <div>
                <dt>Last login</dt>
                <dd>{formatDate(user.lastLoginAt)}</dd>
              </div>
              <div>
                <dt>Registered</dt>
                <dd>{formatDate(user.createdAt)}</dd>
              </div>
              <div>
                <dt>Status changed</dt>
                <dd>{formatDate(user.statusChangedAt)}</dd>
              </div>
              <div>
                <dt>Status changed by (user ID)</dt>
                <dd>{displayValue(user.statusChangedBy)}</dd>
              </div>
              <div className="admin-user-details__wide">
                <dt>Status reason</dt>
                <dd>{displayValue(user.statusReason)}</dd>
              </div>
            </dl>
          </div>
        ) : null}
      </section>
    </div>
  )
}

function StatusConfirmationDialog({ action, user, onCancel, onConfirm }) {
  const [reason, setReason] = useState('')
  const [error, setError] = useState('')
  const [reasonError, setReasonError] = useState('')
  const [isSubmitting, setIsSubmitting] = useState(false)

  useEffect(() => {
    function handleEscape(event) {
      if (event.key === 'Escape' && !isSubmitting) {
        onCancel()
      }
    }
    window.addEventListener('keydown', handleEscape)
    return () => window.removeEventListener('keydown', handleEscape)
  }, [isSubmitting, onCancel])

  async function submit(event) {
    event.preventDefault()
    setError('')
    setReasonError('')
    setIsSubmitting(true)
    try {
      await onConfirm(reason)
    } catch (requestError) {
      setError(getApiErrorMessage(
        requestError,
        requestError instanceof Error
          ? requestError.message
          : 'The account status could not be changed.',
      ))
      setReasonError(getApiFieldErrors(requestError).reason || '')
      setIsSubmitting(false)
    }
  }

  return (
    <div
      className="admin-user-overlay"
      onMouseDown={(event) => {
        if (event.target === event.currentTarget && !isSubmitting) {
          onCancel()
        }
      }}
    >
      <section
        aria-labelledby="admin-user-confirm-heading"
        aria-modal="true"
        className="admin-user-dialog admin-user-dialog--confirm"
        role="dialog"
      >
        <header className="admin-user-dialog__header">
          <div>
            <span className="dashboard-overline">CONFIRM STATUS CHANGE</span>
            <h2 id="admin-user-confirm-heading">{action.label} account?</h2>
          </div>
          <button
            aria-label="Close confirmation"
            className="admin-user-icon-button"
            disabled={isSubmitting}
            onClick={onCancel}
            type="button"
          >
            <X aria-hidden="true" size={18} />
          </button>
        </header>

        <p className="admin-user-dialog__copy">
          {user.name} ({user.email}) will move to <strong>{action.targetStatus}</strong>.
          Confirm to continue.
        </p>

        {error && (
          <div className="admin-user-alert" role="alert">
            <AlertCircle aria-hidden="true" size={17} />
            {error}
          </div>
        )}

        <form className="admin-user-confirm-form" onSubmit={submit}>
          <label htmlFor="admin-status-reason">Reason <span>Optional</span></label>
          <textarea
            aria-describedby={reasonError ? 'admin-status-reason-error' : undefined}
            aria-invalid={Boolean(reasonError)}
            id="admin-status-reason"
            maxLength={500}
            onChange={(event) => setReason(event.target.value)}
            rows={3}
            value={reason}
          />
          {reasonError && (
            <span className="admin-user-field-error" id="admin-status-reason-error">
              {reasonError}
            </span>
          )}
          <div className="admin-user-dialog__actions">
            <button
              className="admin-user-button admin-user-button--secondary"
              disabled={isSubmitting}
              onClick={onCancel}
              type="button"
            >
              Cancel
            </button>
            <button
              className={`admin-user-button admin-user-button--${action.tone}`}
              disabled={isSubmitting}
              type="submit"
            >
              {isSubmitting ? (
                <>
                  <LoaderCircle aria-hidden="true" className="spinner" size={16} />
                  Updating...
                </>
              ) : (
                action.label
              )}
            </button>
          </div>
        </form>
      </section>
    </div>
  )
}

export default function AdminUserManagementPage() {
  const [searchInput, setSearchInput] = useState('')
  const [filters, setFilters] = useState({ search: '', role: '', accountStatus: '' })
  const [page, setPage] = useState(0)
  const [size, setSize] = useState(20)
  const [refreshKey, setRefreshKey] = useState(0)
  const [listState, setListState] = useState({ key: null, pageData: null, error: '' })
  const [notice, setNotice] = useState('')
  const [details, setDetails] = useState(null)
  const [selectedAction, setSelectedAction] = useState(null)
  const { search: searchFilter, role: roleFilter, accountStatus: statusFilter } = filters
  const requestKey = JSON.stringify([
    page,
    size,
    searchFilter,
    roleFilter,
    statusFilter,
    refreshKey,
  ])
  const isLoading = listState.key !== requestKey
  const pageData = isLoading ? null : listState.pageData
  const loadError = isLoading ? '' : listState.error

  useEffect(() => {
    const controller = new AbortController()

    listAdminUsers(
      {
        page,
        size,
        role: roleFilter || undefined,
        accountStatus: statusFilter || undefined,
        search: searchFilter || undefined,
      },
      controller.signal,
    )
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
              error instanceof Error ? error.message : 'Users could not be loaded.',
            ),
          })
        }
      })

    return () => controller.abort()
  }, [page, refreshKey, requestKey, roleFilter, searchFilter, size, statusFilter])

  function applyFilters(event) {
    event.preventDefault()
    setPage(0)
    setFilters((current) => ({ ...current, search: searchInput.trim() }))
  }

  function changeFilter(filter, value) {
    setPage(0)
    setNotice('')
    setFilters((current) => ({ ...current, [filter]: value }))
  }

  async function openDetails(userId) {
    setDetails({ loading: true, user: null, error: '' })
    try {
      const user = await getAdminUser(userId)
      setDetails({ loading: false, user, error: '' })
    } catch (error) {
      setDetails({
        loading: false,
        user: null,
        error: getApiErrorMessage(
          error,
          error instanceof Error ? error.message : 'User details could not be loaded.',
        ),
      })
    }
  }

  async function confirmStatusChange(reason) {
    const result = await changeAdminUserStatus(
      selectedAction.user.userId,
      selectedAction.action.action,
      reason,
    )
    setSelectedAction(null)
    setPage(0)
    setRefreshKey((current) => current + 1)
    setNotice(`${result.name}'s account status is now ${result.accountStatus}.`)
    if (details?.user?.userId === result.userId) {
      setDetails({ loading: false, user: result, error: '' })
    }
  }

  const users = pageData?.users ?? []

  return (
    <div className="dashboard-page admin-user-page">
      <header className="dashboard-page-heading">
        <div>
          <span className="dashboard-overline">ADMIN WORKSPACE</span>
          <h1>User management</h1>
          <p>Review accounts, verify user details, and manage account status.</p>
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

      <section aria-label="User search and filters" className="admin-user-toolbar">
        <form className="admin-user-search" onSubmit={applyFilters}>
          <label className="visually-hidden" htmlFor="admin-user-search">
            Search by name or email
          </label>
          <Search aria-hidden="true" size={17} />
          <input
            id="admin-user-search"
            maxLength={255}
            onChange={(event) => setSearchInput(event.target.value)}
            placeholder="Search name or email"
            type="search"
            value={searchInput}
          />
          <button className="admin-user-button admin-user-button--primary" type="submit">
            Search
          </button>
        </form>

        <label className="admin-user-filter">
          <span>Role</span>
          <select
            onChange={(event) => changeFilter('role', event.target.value)}
            value={filters.role}
          >
            <option value="">All roles</option>
            {ROLES.map((role) => <option key={role} value={role}>{role}</option>)}
          </select>
        </label>

        <label className="admin-user-filter">
          <span>Status</span>
          <select
            onChange={(event) => changeFilter('accountStatus', event.target.value)}
            value={filters.accountStatus}
          >
            <option value="">All statuses</option>
            {ACCOUNT_STATUSES.map((status) => (
              <option key={status} value={status}>{status}</option>
            ))}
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
            {PAGE_SIZES.map((pageSize) => (
              <option key={pageSize} value={pageSize}>{pageSize}</option>
            ))}
          </select>
        </label>
      </section>

      <section aria-label="User list" className="admin-user-table-card">
        <div className="admin-user-table-card__heading">
          <div>
            <h2>Users</h2>
            {pageData && (
              <p>{pageData.totalElements} {pageData.totalElements === 1 ? 'account' : 'accounts'}</p>
            )}
          </div>
        </div>

        <div className="admin-user-table-scroll">
          <table className="admin-user-table">
            <thead>
              <tr>
                <th scope="col">Name</th>
                <th scope="col">Email</th>
                <th scope="col">Role</th>
                <th scope="col">Account status</th>
                <th scope="col">Registration date</th>
                <th scope="col">Actions</th>
              </tr>
            </thead>
            <tbody>
              {isLoading ? (
                <tr>
                  <td className="admin-user-table__message" colSpan={6}>
                    <LoaderCircle aria-hidden="true" className="spinner" size={20} />
                    Loading users...
                  </td>
                </tr>
              ) : loadError ? (
                <tr>
                  <td className="admin-user-table__message" colSpan={6}>
                    User list is unavailable.
                  </td>
                </tr>
              ) : users.length === 0 ? (
                <tr>
                  <td className="admin-user-table__message admin-user-table__empty" colSpan={6}>
                    <CircleUserRound aria-hidden="true" size={25} />
                    <strong>No users found</strong>
                    <span>Try changing the search or filters.</span>
                  </td>
                </tr>
              ) : users.map((user) => (
                <tr key={user.userId}>
                  <td className="admin-user-table__name">{displayValue(user.name)}</td>
                  <td>{displayValue(user.email)}</td>
                  <td><span className="admin-user-role">{displayValue(user.role)}</span></td>
                  <td>
                    <span className={statusClass(user.accountStatus)}>
                      {displayValue(user.accountStatus)}
                    </span>
                  </td>
                  <td>{formatDate(user.createdAt)}</td>
                  <td>
                    <div className="admin-user-row-actions">
                      <button
                        aria-label={`View details for ${user.name}`}
                        className="admin-user-action admin-user-action--view"
                        onClick={() => openDetails(user.userId)}
                        type="button"
                      >
                        <Eye aria-hidden="true" size={15} />
                        <span>View</span>
                      </button>
                      {(STATUS_ACTIONS[user.accountStatus] || []).map((action) => (
                        <button
                          className={`admin-user-action admin-user-action--${action.tone}`}
                          key={action.action}
                          onClick={() => setSelectedAction({ user, action })}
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

        <footer className="admin-user-pagination">
          <span>
            {pageData
              ? `Page ${pageData.page + 1} of ${Math.max(pageData.totalPages, 1)}`
              : '—'}
          </span>
          <div>
            <button
              aria-label="Previous page"
              className="admin-user-page-button"
              disabled={isLoading || !pageData || pageData.page <= 0}
              onClick={() => setPage((current) => Math.max(0, current - 1))}
              type="button"
            >
              <ChevronLeft aria-hidden="true" size={17} />
              Previous
            </button>
            <button
              aria-label="Next page"
              className="admin-user-page-button"
              disabled={isLoading || !pageData || pageData.page + 1 >= pageData.totalPages}
              onClick={() => setPage((current) => current + 1)}
              type="button"
            >
              Next
              <ChevronRight aria-hidden="true" size={17} />
            </button>
          </div>
        </footer>
      </section>

      {details && (
        <UserDetailsDialog
          error={details.error}
          loading={details.loading}
          onClose={() => setDetails(null)}
          user={details.user}
        />
      )}

      {selectedAction && (
        <StatusConfirmationDialog
          action={selectedAction.action}
          onCancel={() => setSelectedAction(null)}
          onConfirm={confirmStatusChange}
          user={selectedAction.user}
        />
      )}
    </div>
  )
}
