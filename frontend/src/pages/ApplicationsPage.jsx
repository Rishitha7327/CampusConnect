import { useEffect, useState } from 'react'
import { AlertCircle, ClipboardCheck, ExternalLink, LoaderCircle } from 'lucide-react'
import { getApiErrorMessage } from '../services/authErrors.js'
import { listApplications } from '../services/workspace.js'

export default function ApplicationsPage() {
  const [refresh, setRefresh] = useState(0)
  const [state, setState] = useState({ key: null, applications: [], error: '' })
  const isLoading = state.key !== refresh

  useEffect(() => {
    const controller = new AbortController()
    listApplications(controller.signal)
      .then((applications) => setState({ key: refresh, applications, error: '' }))
      .catch((error) => {
        if (!controller.signal.aborted) {
          setState({
            key: refresh,
            applications: [],
            error: getApiErrorMessage(error, 'Your applications could not be loaded.'),
          })
        }
      })
    return () => controller.abort()
  }, [refresh])

  return (
    <div className="dashboard-page">
      <header className="dashboard-page-heading">
        <div>
          <span className="dashboard-overline">STUDENT WORKSPACE</span>
          <h1>My Applications</h1>
          <p>Review internal and self-confirmed external applications from your account.</p>
        </div>
      </header>
      {state.error && (
        <p className="faculty-directory-error" role="alert">
          <AlertCircle size={17} />{state.error}
          <button className="faculty-directory-retry" onClick={() => setRefresh((value) => value + 1)} type="button">Retry</button>
        </p>
      )}
      {isLoading ? (
        <div className="faculty-directory-state" aria-live="polite"><LoaderCircle className="spinner" size={22} />Loading applications...</div>
      ) : state.error ? null : state.applications.length === 0 ? (
        <div className="faculty-directory-state faculty-directory-empty">
          <ClipboardCheck size={26} />
          <h2>No applications yet</h2>
          <p>Applications you submit or confirm for open opportunities will appear here.</p>
        </div>
      ) : (
        <section className="workspace-list" aria-label="My submitted applications">
          {state.applications.map((application) => {
            const isExternal = application.applicationMode === 'EXTERNAL_CONFIRMED'
            return (
              <article className="workspace-card" key={application.applicationId}>
                <header>
                  <div>
                    <h2>{application.opportunityTitle}</h2>
                    <p className="workspace-card__subheading">
                      {application.companyName} · {application.sourceName || 'Campus'}
                    </p>
                  </div>
                  <div style={{ display: 'flex', gap: '0.4rem', flexWrap: 'wrap' }}>
                    <span className="workspace-card__status">
                      {isExternal ? 'External (Self-Confirmed)' : 'Internal Application'}
                    </span>
                    <span className="workspace-card__status">{application.status.replaceAll('_', ' ')}</span>
                  </div>
                </header>
                <p>
                  {isExternal ? 'Confirmed' : 'Submitted'}{' '}
                  {new Intl.DateTimeFormat(undefined, { dateStyle: 'medium' }).format(new Date(application.appliedAt))}
                </p>
                {application.applyUrl && (
                  <p>
                    <a href={application.applyUrl} rel="noreferrer" target="_blank">
                      Company application link <ExternalLink size={13} aria-hidden="true" />
                    </a>
                  </p>
                )}
                {application.remarks && <p>{application.remarks}</p>}
              </article>
            )
          })}
        </section>
      )}
    </div>
  )
}
