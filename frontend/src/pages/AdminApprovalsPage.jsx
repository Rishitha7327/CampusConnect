import { useEffect, useState } from 'react'
import {
  AlertCircle,
  Check,
  ChevronLeft,
  ChevronRight,
  CircleUserRound,
  LoaderCircle,
  X,
} from 'lucide-react'
import { changeAdminUserStatus, listAdminUsers } from '../services/adminUsers.js'
import { getApiErrorMessage, getApiFieldErrors } from '../services/authErrors.js'

const PAGE_SIZE = 20
const APPROVAL_ACTIONS = {
  approval: { label: 'Approve', targetStatus: 'ACTIVE', tone: 'success' },
  rejection: { label: 'Reject', targetStatus: 'REJECTED', tone: 'danger' },
}

function formatRegistrationDate(value) {
  if (!value) {
    return '-'
  }
  const date = new Date(value)
  return Number.isNaN(date.getTime())
    ? '-'
    : new Intl.DateTimeFormat(undefined, { dateStyle: 'medium', timeStyle: 'short' }).format(date)
}

function ApprovalConfirmationDialog({ action, user, onCancel, onConfirm }) {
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
    if (action.action === 'rejection' && !reason.trim()) {
      setReasonError('A reason is required to reject this account.')
      return
    }

    setIsSubmitting(true)
    try {
      await onConfirm(reason)
    } catch (requestError) {
      setError(getApiErrorMessage(
        requestError,
        requestError instanceof Error
          ? requestError.message
          : 'The account decision could not be saved.',
      ))
      setReasonError(getApiFieldErrors(requestError).reason || '')
      setIsSubmitting(false)
    }
  }

  const reasonRequired = action.action === 'rejection'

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
        aria-labelledby="admin-approval-confirm-heading"
        aria-modal="true"
        className="admin-user-dialog admin-user-dialog--confirm"
        role="dialog"
      >
        <header className="admin-user-dialog__header">
          <div>
            <span className="dashboard-overline">ACCOUNT DECISION</span>
            <h2 id="admin-approval-confirm-heading">{action.label} account?</h2>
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
          <label htmlFor="admin-approval-reason">
            Reason <span>{reasonRequired ? 'Required' : 'Optional'}</span>
          </label>
          <textarea
            aria-describedby={reasonError ? 'admin-approval-reason-error' : undefined}
            aria-invalid={Boolean(reasonError)}
            aria-required={reasonRequired}
            id="admin-approval-reason"
            maxLength={500}
            onChange={(event) => setReason(event.target.value)}
            rows={3}
            value={reason}
          />
          {reasonError && (
            <span className="admin-user-field-error" id="admin-approval-reason-error">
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
                  Saving...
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

export default function AdminApprovalsPage() {
  const [page, setPage] = useState(0)
  const [refreshKey, setRefreshKey] = useState(0)
  const [listState, setListState] = useState({ key: null, pageData: null, error: '' })
  const [notice, setNotice] = useState('')
  const [selectedAction, setSelectedAction] = useState(null)
  const requestKey = JSON.stringify([page, refreshKey])
  const isLoading = listState.key !== requestKey
  const pageData = isLoading ? null : listState.pageData
  const loadError = isLoading ? '' : listState.error

  useEffect(() => {
    const controller = new AbortController()
    listAdminUsers(
      { page, size: PAGE_SIZE, accountStatus: 'PENDING' },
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
              error instanceof Error ? error.message : 'Pending accounts could not be loaded.',
            ),
          })
        }
      })

    return () => controller.abort()
  }, [page, refreshKey, requestKey])

  async function confirmStatusChange(reason) {
    const result = await changeAdminUserStatus(
      selectedAction.user.userId,
      selectedAction.action,
      reason,
    )
    setSelectedAction(null)
    setPage(0)
    setRefreshKey((current) => current + 1)
    setNotice(`${result.name}'s account was ${selectedAction.action === 'approval' ? 'approved' : 'rejected'}.`)
  }

  const users = pageData?.users ?? []

  return (
    <div className="dashboard-page admin-user-page">
      <header className="dashboard-page-heading">
        <div>
          <span className="dashboard-overline">ADMIN WORKSPACE</span>
          <h1>Pending account approvals</h1>
          <p>Review student and faculty accounts. Only email-verified accounts can be approved.</p>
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

      <section aria-label="Pending account list" className="admin-user-table-card">
        <div className="admin-user-table-card__heading">
          <div>
            <h2>Accounts awaiting review</h2>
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
                <th scope="col">Registration date</th>
                <th scope="col">Email verification</th>
                <th scope="col">Actions</th>
              </tr>
            </thead>
            <tbody>
              {isLoading ? (
                <tr>
                  <td className="admin-user-table__message" colSpan={6}>
                    <LoaderCircle aria-hidden="true" className="spinner" size={20} />
                    Loading pending accounts...
                  </td>
                </tr>
              ) : loadError ? (
                <tr>
                  <td className="admin-user-table__message" colSpan={6}>
                    Pending accounts are unavailable.
                  </td>
                </tr>
              ) : users.length === 0 ? (
                <tr>
                  <td className="admin-user-table__message admin-user-table__empty" colSpan={6}>
                    <CircleUserRound aria-hidden="true" size={25} />
                    <strong>No pending accounts</strong>
                    <span>There are no accounts waiting for approval.</span>
                  </td>
                </tr>
              ) : users.map((user) => {
                const emailVerified = Boolean(user.emailVerifiedAt)
                return (
                  <tr key={user.userId}>
                    <td className="admin-user-table__name">{user.name}</td>
                    <td>{user.email}</td>
                    <td><span className="admin-user-role">{user.role}</span></td>
                    <td>{formatRegistrationDate(user.createdAt)}</td>
                    <td>
                      <span className={`admin-user-status ${emailVerified
                        ? 'admin-user-status--active'
                        : 'admin-user-status--pending'}`}
                      >
                        {emailVerified ? 'Verified' : 'Not verified'}
                      </span>
                    </td>
                    <td>
                      <div className="admin-user-row-actions">
                        <button
                          className="admin-user-action admin-user-action--success"
                          disabled={!emailVerified}
                          onClick={() => setSelectedAction({
                            user,
                            action: 'approval',
                          })}
                          title={emailVerified ? undefined : 'Email verification is required before approval.'}
                          type="button"
                        >
                          Approve
                        </button>
                        <button
                          className="admin-user-action admin-user-action--danger"
                          onClick={() => setSelectedAction({
                            user,
                            action: 'rejection',
                          })}
                          type="button"
                        >
                          Reject
                        </button>
                      </div>
                    </td>
                  </tr>
                )
              })}
            </tbody>
          </table>
        </div>

        <footer className="admin-user-pagination">
          <span>
            {pageData
              ? `Page ${pageData.page + 1} of ${Math.max(pageData.totalPages, 1)}`
              : '-'}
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

      {selectedAction && (
        <ApprovalConfirmationDialog
          action={{
            action: selectedAction.action,
            ...APPROVAL_ACTIONS[selectedAction.action],
          }}
          onCancel={() => setSelectedAction(null)}
          onConfirm={confirmStatusChange}
          user={selectedAction.user}
        />
      )}
    </div>
  )
}
