import { useEffect, useState } from 'react'
import notifications from '../services/notifications.js'

const EMAIL_OPTIONS = [
  ['meetingEmailsEnabled', 'Meetings', 'Requests, responses, cancellations, and reminders'],
  ['announcementEmailsEnabled', 'Announcements', 'Important campus and department announcements'],
  ['internshipEmailsEnabled', 'Internship applications', 'Application confirmations and status changes'],
  ['academicEmailsEnabled', 'Academic updates', 'Academic and course-related notifications'],
  ['accountEmailsEnabled', 'Account updates', 'Non-security account and administrative updates'],
]

function errorMessage(error) {
  return error.response?.data?.message || 'Notification preferences could not be saved. Please try again.'
}

export default function NotificationPreferencesPage() {
  const [preferences, setPreferences] = useState(null)
  const [loading, setLoading] = useState(true)
  const [saving, setSaving] = useState(false)
  const [error, setError] = useState('')
  const [status, setStatus] = useState('')

  useEffect(() => {
    const controller = new AbortController()
    notifications.preferences(controller.signal)
      .then(setPreferences)
      .catch((requestError) => {
        if (!controller.signal.aborted) setError(errorMessage(requestError))
      })
      .finally(() => {
        if (!controller.signal.aborted) setLoading(false)
      })
    return () => controller.abort()
  }, [])

  function update(field, value) {
    setPreferences((current) => ({ ...current, [field]: value }))
    setStatus('')
  }

  async function save(event) {
    event.preventDefault()
    setSaving(true)
    setError('')
    setStatus('')
    try {
      setPreferences(await notifications.savePreferences(preferences))
      setStatus('Your notification preferences have been saved.')
    } catch (requestError) {
      setError(errorMessage(requestError))
    } finally {
      setSaving(false)
    }
  }

  return (
    <section className="notification-page">
      <header className="dashboard-page-heading">
        <div>
          <span className="dashboard-overline">CONTROL YOUR UPDATES</span>
          <h1>Notification preferences</h1>
          <p>Choose how CampusConnect keeps you informed.</p>
        </div>
      </header>

      {error && <p className="notification-banner notification-banner--error" role="alert">{error}</p>}
      {status && <p className="notification-banner notification-banner--success" role="status">{status}</p>}
      {loading ? (
        <div className="notification-empty" role="status">Loading your preferences…</div>
      ) : preferences && (
        <form className="notification-preferences" onSubmit={save}>
          <fieldset className="notification-preferences__group">
            <legend>In-app notifications</legend>
            <p>In-app alerts appear in your notification centre and dashboard bell.</p>
            <label className="notification-preference">
              <span>
                <strong>Enable in-app notifications</strong>
                <small>Turn the notification centre on or off for your account.</small>
              </span>
              <input
                checked={preferences.inAppEnabled}
                onChange={(event) => update('inAppEnabled', event.target.checked)}
                type="checkbox"
              />
            </label>
          </fieldset>

          <fieldset className="notification-preferences__group">
            <legend>Email notifications</legend>
            <p>Account verification and password-security emails are always sent when required.</p>
            <label className="notification-preference">
              <span>
                <strong>Enable non-essential email notifications</strong>
                <small>Security-critical emails are not controlled by this setting.</small>
              </span>
              <input
                checked={preferences.emailEnabled}
                onChange={(event) => update('emailEnabled', event.target.checked)}
                type="checkbox"
              />
            </label>
            <div className="notification-preferences__options">
              {EMAIL_OPTIONS.map(([field, title, description]) => (
                <label className="notification-preference" key={field}>
                  <span>
                    <strong>{title}</strong>
                    <small>{description}</small>
                  </span>
                  <input
                    checked={preferences[field]}
                    disabled={!preferences.emailEnabled}
                    onChange={(event) => update(field, event.target.checked)}
                    type="checkbox"
                  />
                </label>
              ))}
            </div>
          </fieldset>

          <button className="notification-primary-button" disabled={saving} type="submit">
            {saving ? 'Saving…' : 'Save preferences'}
          </button>
        </form>
      )}
    </section>
  )
}
