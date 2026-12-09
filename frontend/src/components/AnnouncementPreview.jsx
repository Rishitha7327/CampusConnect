import { useEffect, useState } from 'react'
import { LoaderCircle, Megaphone } from 'lucide-react'
import { Link } from 'react-router-dom'
import { getDashboardPath } from '../routes/dashboardConfig.js'
import { listVisibleAnnouncements } from '../services/announcements.js'
import { getApiErrorMessage } from '../services/authErrors.js'

function formatDate(value) {
  if (!value) return ''
  const date = new Date(value.endsWith('Z') ? value : `${value}Z`)
  return Number.isNaN(date.getTime())
    ? ''
    : new Intl.DateTimeFormat(undefined, { dateStyle: 'medium' }).format(date)
}

export default function AnnouncementPreview({ role, limit = 3 }) {
  const [state, setState] = useState({ status: 'loading', announcements: [], error: '' })

  useEffect(() => {
    const controller = new AbortController()
    listVisibleAnnouncements({ page: 0, size: limit }, controller.signal)
      .then((result) => {
        setState({ status: 'ready', announcements: result.announcements, error: '' })
      })
      .catch((error) => {
        if (!controller.signal.aborted) {
          setState({
            status: 'error',
            announcements: [],
            error: getApiErrorMessage(
              error,
              error instanceof Error ? error.message : 'Announcements could not be loaded.',
            ),
          })
        }
      })
    return () => controller.abort()
  }, [limit])

  if (state.status === 'loading') {
    return (
      <p className="announcement-preview__state">
        <LoaderCircle aria-hidden="true" className="spinner" size={16} /> Loading announcements...
      </p>
    )
  }
  if (state.status === 'error') {
    return <p className="announcement-preview__error" role="alert">{state.error}</p>
  }
  if (state.announcements.length === 0) {
    return <p className="announcement-preview__state">There are no current announcements.</p>
  }

  return (
    <div className="announcement-preview">
      <ul>
        {state.announcements.map((announcement) => (
          <li key={announcement.announcementId}>
            <span className="announcement-preview__icon" aria-hidden="true">
              <Megaphone size={15} />
            </span>
            <div>
              <strong>{announcement.title}</strong>
              <p>{announcement.body}</p>
              <small>
                {announcement.priority}
                {announcement.publishedAt && ` · ${formatDate(announcement.publishedAt)}`}
              </small>
              <small>Publisher account {announcement.authorUserId}</small>
            </div>
          </li>
        ))}
      </ul>
      <Link to={getDashboardPath(role, 'announcements')}>View all announcements</Link>
    </div>
  )
}
