import { useEffect, useState } from 'react'
import { Bell, Check, CheckCheck, Trash2 } from 'lucide-react'
import { Link } from 'react-router-dom'
import notifications from '../services/notifications.js'
import { notificationActionTarget, notificationDate } from '../services/notificationView.js'

function errorMessage(error) {
  return error.response?.data?.message || 'Notifications could not be loaded. Please try again.'
}

function NotificationCard({ item, onMarkRead, onDelete }) {
  const target = notificationActionTarget(item.actionUrl)
  return (
    <article className={`notification-card${item.read ? '' : ' is-unread'}`}>
      <div className="notification-card__icon" aria-hidden="true">
        <Bell size={18} />
      </div>
      <div className="notification-card__body">
        <div className="notification-card__heading">
          {target ? (
            <Link className="notification-card__title" to={target}>{item.title}</Link>
          ) : (
            <h2 className="notification-card__title">{item.title}</h2>
          )}
          {!item.read && <span className="notification-unread-label">Unread</span>}
        </div>
        <p>{item.message}</p>
        <time dateTime={item.createdAt}>{notificationDate(item.createdAt)}</time>
      </div>
      <div className="notification-card__actions">
        {!item.read && (
          <button
            aria-label={`Mark ${item.title} as read`}
            className="notification-icon-button"
            onClick={() => onMarkRead(item.notificationId)}
            title="Mark as read"
            type="button"
          >
            <Check aria-hidden="true" size={17} />
          </button>
        )}
        <button
          aria-label={`Delete ${item.title}`}
          className="notification-icon-button notification-icon-button--danger"
          onClick={() => onDelete(item.notificationId)}
          title="Delete notification"
          type="button"
        >
          <Trash2 aria-hidden="true" size={16} />
        </button>
      </div>
    </article>
  )
}

export default function NotificationsPage() {
  const [result, setResult] = useState(null)
  const [page, setPage] = useState(0)
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')
  const [actionError, setActionError] = useState('')

  useEffect(() => {
    const controller = new AbortController()
    const load = async () => {
      try {
        const value = await notifications.list({ page, size: 20 }, controller.signal)
        if (!controller.signal.aborted) {
          setResult(value)
          setError('')
        }
      } catch (requestError) {
        if (!controller.signal.aborted) setError(errorMessage(requestError))
      } finally {
        if (!controller.signal.aborted) setLoading(false)
      }
    }
    void load()
    return () => controller.abort()
  }, [page])

  async function runAction(action) {
    setActionError('')
    setLoading(true)
    try {
      await action()
      setResult(await notifications.list({ page, size: 20 }))
      setError('')
    } catch (requestError) {
      setActionError(errorMessage(requestError))
    } finally {
      setLoading(false)
    }
  }

  const items = result?.notifications ?? []

  return (
    <section className="notification-page">
      <header className="dashboard-page-heading">
        <div>
          <span className="dashboard-overline">YOUR CAMPUS UPDATES</span>
          <h1>Notifications</h1>
          <p>Review account, academic, meeting, and campus updates.</p>
        </div>
        <div className="notification-page__heading-actions">
          <Link className="notification-settings-link" to="../notification-preferences">
            Notification preferences
          </Link>
          <button
            className="notification-secondary-button"
            disabled={!result || result.totalElements === 0}
            onClick={() => void runAction(() => notifications.markAllRead())}
            type="button"
          >
            <CheckCheck aria-hidden="true" size={17} />
            Mark all as read
          </button>
        </div>
      </header>

      {actionError && <p className="notification-banner notification-banner--error" role="alert">{actionError}</p>}
      {error && <p className="notification-banner notification-banner--error" role="alert">{error}</p>}
      {loading ? (
        <div className="notification-empty" role="status">Loading your notifications…</div>
      ) : error ? null : (
        items.length === 0 ? (
          <div className="notification-empty">
            <Bell aria-hidden="true" size={28} />
            <h2>No notifications yet</h2>
            <p>When there are updates for you, they will appear here.</p>
          </div>
        ) : (
          <div aria-label="Notification history" className="notification-list">
            {items.map((item) => (
              <NotificationCard
                item={item}
                key={item.notificationId}
                onDelete={(id) => void runAction(() => notifications.remove(id))}
                onMarkRead={(id) => void runAction(() => notifications.markRead(id))}
              />
            ))}
          </div>
        )
      )}

      {result?.totalPages > 1 && (
        <nav aria-label="Notification pages" className="notification-pagination">
          <button
            disabled={page === 0 || loading}
            onClick={() => {
              setLoading(true)
              setPage((value) => value - 1)
            }}
            type="button"
          >
            Previous
          </button>
          <span>Page {page + 1} of {result.totalPages}</span>
          <button
            disabled={page + 1 >= result.totalPages || loading}
            onClick={() => {
              setLoading(true)
              setPage((value) => value + 1)
            }}
            type="button"
          >
            Next
          </button>
        </nav>
      )}
    </section>
  )
}
