import { useEffect, useState } from 'react'
import { Bell, Check, CheckCheck } from 'lucide-react'
import { Link } from 'react-router-dom'
import notifications from '../services/notifications.js'
import { notificationActionTarget, notificationDate, unreadBadgeLabel } from '../services/notificationView.js'

function errorMessage(error) {
  return error.response?.data?.message || 'Notifications could not be loaded. Please try again.'
}

export default function NotificationBell({ role }) {
  const [unreadCount, setUnreadCount] = useState(0)
  const [items, setItems] = useState(null)
  const [open, setOpen] = useState(false)
  const [error, setError] = useState('')

  useEffect(() => {
    const controller = new AbortController()
    const refresh = async () => {
      try {
        const count = await notifications.unreadCount(controller.signal)
        if (!controller.signal.aborted) setUnreadCount(count)
      } catch (requestError) {
        if (!controller.signal.aborted) setError(errorMessage(requestError))
      }
    }
    void refresh()
    const timer = window.setInterval(() => void refresh(), 60000)
    return () => {
      controller.abort()
      window.clearInterval(timer)
    }
  }, [])

  useEffect(() => {
    if (!open) return undefined
    const controller = new AbortController()
    const load = async () => {
      try {
        const result = await notifications.list({ page: 0, size: 6 }, controller.signal)
        if (!controller.signal.aborted) setItems(result.notifications)
      } catch (requestError) {
        if (!controller.signal.aborted) setError(errorMessage(requestError))
      }
    }
    void load()
    return () => controller.abort()
  }, [open])

  async function markRead(notificationId) {
    try {
      await notifications.markRead(notificationId)
      const [result, count] = await Promise.all([
        notifications.list({ page: 0, size: 6 }),
        notifications.unreadCount(),
      ])
      setItems(result.notifications)
      setUnreadCount(count)
    } catch (requestError) {
      setError(errorMessage(requestError))
    }
  }

  async function markAllRead() {
    try {
      await notifications.markAllRead()
      setUnreadCount(0)
      const result = await notifications.list({ page: 0, size: 6 })
      setItems(result.notifications)
    } catch (requestError) {
      setError(errorMessage(requestError))
    }
  }

  const badge = unreadBadgeLabel(unreadCount)
  const notificationPath = `/${role.toLowerCase()}/notifications`

  return (
    <div className="notification-bell">
      <button
        aria-expanded={open}
        aria-label={badge ? `Notifications, ${unreadCount} unread` : 'Notifications'}
        className="notification-bell__trigger"
        onClick={() => {
          setOpen((current) => !current)
          setItems(null)
          setError('')
        }}
        type="button"
      >
        <Bell aria-hidden="true" size={19} />
        {badge && <span className="notification-bell__badge">{badge}</span>}
      </button>

      {open && (
        <section aria-label="Recent notifications" className="notification-popover">
          <div className="notification-popover__heading">
            <div>
              <strong>Notifications</strong>
              <span>{unreadCount ? `${unreadCount} unread` : 'You are all caught up'}</span>
            </div>
            <button
              aria-label="Mark all notifications as read"
              className="notification-icon-button"
              disabled={unreadCount === 0}
              onClick={markAllRead}
              title="Mark all as read"
              type="button"
            >
              <CheckCheck aria-hidden="true" size={17} />
            </button>
          </div>
          {error && <p className="notification-message notification-message--error" role="alert">{error}</p>}
          {items === null ? (
            <p className="notification-message" role="status">Loading notifications…</p>
          ) : items.length === 0 && !error ? (
            <p className="notification-message">No notifications yet.</p>
          ) : (
            <ul className="notification-popover__list">
              {items.map((item) => {
                const target = notificationActionTarget(item.actionUrl)
                return (
                  <li className={`notification-item${item.read ? '' : ' is-unread'}`} key={item.notificationId}>
                    <div className="notification-item__content">
                      {target ? (
                        <Link className="notification-item__title" to={target}>
                          {item.title}
                        </Link>
                      ) : (
                        <strong className="notification-item__title">{item.title}</strong>
                      )}
                      <p>{item.message}</p>
                      <time dateTime={item.createdAt}>{notificationDate(item.createdAt)}</time>
                    </div>
                    {!item.read && (
                      <button
                        aria-label={`Mark ${item.title} as read`}
                        className="notification-icon-button"
                        onClick={() => void markRead(item.notificationId)}
                        type="button"
                      >
                        <Check aria-hidden="true" size={16} />
                      </button>
                    )}
                  </li>
                )
              })}
            </ul>
          )}
          <Link className="notification-popover__footer" onClick={() => setOpen(false)} to={notificationPath}>
            View notification history
          </Link>
        </section>
      )}
    </div>
  )
}
