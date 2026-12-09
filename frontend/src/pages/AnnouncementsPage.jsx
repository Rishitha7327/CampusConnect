import { useEffect, useState } from 'react'
import { AlertCircle, ChevronLeft, ChevronRight, LoaderCircle, Megaphone } from 'lucide-react'
import { useAuth } from '../context/AuthContext.jsx'
import { listVisibleAnnouncements } from '../services/announcements.js'
import { getApiErrorMessage } from '../services/authErrors.js'

const PAGE_SIZE = 10

function formatDate(value) {
  if (!value) return '—'
  const date = new Date(value.endsWith('Z') ? value : `${value}Z`)
  return Number.isNaN(date.getTime())
    ? '—'
    : new Intl.DateTimeFormat(undefined, { dateStyle: 'medium', timeStyle: 'short' }).format(date)
}

export default function AnnouncementsPage() {
  const { user } = useAuth()
  const [page, setPage] = useState(0)
  const [refreshKey, setRefreshKey] = useState(0)
  const [state, setState] = useState({ key: null, data: null, error: '' })
  const requestKey = `${page}:${refreshKey}`
  const isLoading = state.key !== requestKey
  const data = isLoading ? null : state.data
  const error = isLoading ? '' : state.error

  useEffect(() => {
    const controller = new AbortController()
    listVisibleAnnouncements({ page, size: PAGE_SIZE }, controller.signal)
      .then((result) => {
        if (page > 0 && page >= result.totalPages) {
          setPage(Math.max(0, result.totalPages - 1))
          return
        }
        setState({ key: requestKey, data: result, error: '' })
      })
      .catch((requestError) => {
        if (!controller.signal.aborted) {
          setState({
            key: requestKey,
            data: null,
            error: getApiErrorMessage(
              requestError,
              requestError instanceof Error ? requestError.message : 'Announcements could not be loaded.',
            ),
          })
        }
      })
    return () => controller.abort()
  }, [page, refreshKey, requestKey])

  return (
    <div className="dashboard-page announcement-feed-page">
      <header className="dashboard-page-heading">
        <div>
          <span className="dashboard-overline">{user.role} WORKSPACE</span>
          <h1>Announcements</h1>
          <p>Published announcements relevant to your role and department.</p>
        </div>
      </header>

      {error && (
        <div className="admin-user-alert" role="alert">
          <AlertCircle aria-hidden="true" size={17} />
          <span>{error}</span>
          <button
            className="admin-user-alert__retry"
            onClick={() => setRefreshKey((value) => value + 1)}
            type="button"
          >
            Retry
          </button>
        </div>
      )}

      {isLoading ? (
        <div className="announcement-feed-state" aria-live="polite">
          <LoaderCircle aria-hidden="true" className="spinner" size={22} /> Loading announcements...
        </div>
      ) : error ? (
        <div className="announcement-feed-state">The announcement feed is unavailable.</div>
      ) : data?.announcements.length ? (
        <section aria-label="Published announcements" className="announcement-feed-list">
          {data.announcements.map((announcement) => (
            <article className="announcement-feed-card" key={announcement.announcementId}>
              <div className="announcement-feed-card__header">
                <span className="announcement-feed-card__icon" aria-hidden="true"><Megaphone size={19} /></span>
                <div>
                  <span className={`announcement-priority announcement-priority--${announcement.priority.toLowerCase()}`}>
                    {announcement.priority}
                  </span>
                  <h2>{announcement.title}</h2>
                </div>
              </div>
              <p className="announcement-feed-card__body">{announcement.body}</p>
              <footer>
                <span>Published by account {announcement.authorUserId}</span>
                <span>{formatDate(announcement.publishedAt || announcement.publishAt)}</span>
                {announcement.expiresAt && <span>Expires {formatDate(announcement.expiresAt)}</span>}
              </footer>
            </article>
          ))}
        </section>
      ) : (
        <div className="announcement-feed-state">
          <Megaphone aria-hidden="true" size={28} />
          <strong>No current announcements</strong>
          <span>New announcements will appear here when they are published.</span>
        </div>
      )}

      {data && data.totalPages > 1 && (
        <div className="admin-user-pagination">
          <button
            className="admin-user-button admin-user-button--secondary"
            disabled={page === 0 || isLoading}
            onClick={() => setPage((value) => Math.max(0, value - 1))}
            type="button"
          >
            <ChevronLeft aria-hidden="true" size={16} /> Previous
          </button>
          <span>Page {page + 1} of {data.totalPages}</span>
          <button
            className="admin-user-button admin-user-button--secondary"
            disabled={page + 1 >= data.totalPages || isLoading}
            onClick={() => setPage((value) => value + 1)}
            type="button"
          >
            Next <ChevronRight aria-hidden="true" size={16} />
          </button>
        </div>
      )}
    </div>
  )
}
