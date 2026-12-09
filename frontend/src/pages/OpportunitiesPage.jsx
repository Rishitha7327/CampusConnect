import { useEffect, useMemo, useState } from 'react'
import {
  AlertCircle,
  BriefcaseBusiness,
  CheckCircle2,
  ChevronLeft,
  ChevronRight,
  ExternalLink,
  LoaderCircle,
  Search,
  ShieldCheck,
} from 'lucide-react'
import { getApiErrorMessage } from '../services/authErrors.js'
import { getStudentProfile } from '../services/studentProfile.js'
import {
  applyToOpportunity,
  listApplications,
  searchOpportunities,
} from '../services/workspace.js'

const PAGE_SIZE = 12

function formatDateTime(value, fallback = 'Not specified') {
  if (!value) return fallback
  const date = new Date(value.endsWith('Z') ? value : `${value}Z`)
  return Number.isNaN(date.getTime())
    ? fallback
    : new Intl.DateTimeFormat(undefined, { dateStyle: 'medium', timeStyle: 'short' }).format(date)
}

function safeLogoUrl(value) {
  if (typeof value !== 'string' || !value.trim()) return null
  try {
    const url = new URL(value.trim())
    return url.protocol === 'http:' || url.protocol === 'https:' ? url.href : null
  } catch {
    return null
  }
}

function formatStipend(opportunity) {
  if (opportunity.stipendText) return opportunity.stipendText
  if (opportunity.stipendAmount != null) {
    return `${opportunity.currency || ''} ${opportunity.stipendAmount}`.trim()
  }
  if (opportunity.paid === false) return 'Unpaid'
  return 'Not specified'
}

function formatWorkMode(opportunity) {
  if (opportunity.workMode === 'REMOTE' || opportunity.remote) return 'Remote'
  if (opportunity.workMode === 'HYBRID') return 'Hybrid'
  return 'Onsite'
}

function CompanyLogo({ name, logoUrl }) {
  const [failed, setFailed] = useState(false)
  const safeUrl = safeLogoUrl(logoUrl)
  if (!safeUrl || failed) return null
  return (
    <img
      alt={`${name} logo`}
      className="opportunity-company-logo"
      onError={() => setFailed(true)}
      src={safeUrl}
      style={{ width: 36, height: 36, objectFit: 'contain', borderRadius: 6 }}
    />
  )
}

export default function OpportunitiesPage() {
  const [refresh, setRefresh] = useState(0)
  const [page, setPage] = useState(0)
  const [filters, setFilters] = useState({
    search: '',
    category: '',
    departmentId: '',
    location: '',
    workMode: '',
    skill: '',
    paid: '',
    deadlineStatus: 'OPEN',
  })
  const [state, setState] = useState({
    key: null,
    pageData: { opportunities: [], page: 0, size: PAGE_SIZE, totalElements: 0, totalPages: 0 },
    appliedIds: new Set(),
    error: '',
    applicationsError: '',
    academicProfileProvisioned: null,
    profileError: '',
  })
  const [selectedId, setSelectedId] = useState(null)
  const [externalConfirmId, setExternalConfirmId] = useState(null)
  const [detailsId, setDetailsId] = useState(null)
  const [coverLetter, setCoverLetter] = useState('')
  const [action, setAction] = useState({ loading: false, error: '', success: '' })
  const requestKey = `${refresh}:${page}:${JSON.stringify(filters)}`
  const isLoading = state.key !== requestKey

  const opportunities = state.pageData.opportunities
  const departments = useMemo(() => {
    const map = new Map()
    for (const item of opportunities) {
      if (item.departmentId && item.departmentName) {
        map.set(String(item.departmentId), item.departmentName)
      }
    }
    return [...map.entries()].sort((a, b) => a[1].localeCompare(b[1]))
  }, [opportunities])

  const categories = useMemo(
    () => [...new Set(opportunities.map((item) => item.category).filter(Boolean))].sort(),
    [opportunities],
  )

  useEffect(() => {
    const controller = new AbortController()
    Promise.allSettled([
      searchOpportunities({ ...filters, page, size: PAGE_SIZE }, controller.signal),
      listApplications(controller.signal),
      getStudentProfile(controller.signal),
    ])
      .then(([opportunityResult, applicationsResult, profileResult]) => {
        if (controller.signal.aborted) return
        setState({
          key: requestKey,
          pageData: opportunityResult.status === 'fulfilled'
            ? opportunityResult.value
            : { opportunities: [], page: 0, size: PAGE_SIZE, totalElements: 0, totalPages: 0 },
          appliedIds: applicationsResult.status === 'fulfilled'
            ? new Set(applicationsResult.value.map((application) => application.opportunityId))
            : new Set(),
          error: opportunityResult.status === 'rejected'
            ? getApiErrorMessage(opportunityResult.reason, 'Opportunities could not be loaded.')
            : '',
          applicationsError: applicationsResult.status === 'rejected'
            ? getApiErrorMessage(applicationsResult.reason, 'Application status could not be loaded.')
            : '',
          academicProfileProvisioned: profileResult.status === 'fulfilled'
            ? Boolean(profileResult.value.studentNumber)
            : null,
          profileError: profileResult.status === 'rejected'
            ? getApiErrorMessage(profileResult.reason, 'Academic profile status could not be checked.')
            : '',
        })
      })
    return () => controller.abort()
  }, [filters, page, refresh, requestKey])

  function updateFilter(field, value) {
    setPage(0)
    setFilters((current) => ({ ...current, [field]: value }))
  }

  async function submitApplication(opportunityId, externalConfirmed = false) {
    setAction({ loading: true, error: '', success: '' })
    try {
      await applyToOpportunity(opportunityId, coverLetter, externalConfirmed)
      setSelectedId(null)
      setExternalConfirmId(null)
      setCoverLetter('')
      setAction({
        loading: false,
        error: '',
        success: externalConfirmed
          ? 'External application recorded under My Applications.'
          : 'Your application was submitted.',
      })
      setRefresh((value) => value + 1)
    } catch (error) {
      setAction({
        loading: false,
        error: getApiErrorMessage(error, 'Your application could not be submitted.'),
        success: '',
      })
    }
  }

  return (
    <div className="dashboard-page">
      <header className="dashboard-page-heading">
        <div>
          <span className="dashboard-overline">STUDENT WORKSPACE</span>
          <h1>Internships &amp; Opportunities</h1>
          <p>Explore verified internships and campus opportunities available to your department.</p>
        </div>
      </header>

      {action.success && <p role="status" className="workspace-success"><CheckCircle2 size={17} />{action.success}</p>}
      {action.error && <p role="alert" className="faculty-directory-error"><AlertCircle size={17} />{action.error}</p>}
      {state.error && (
        <p role="alert" className="faculty-directory-error">
          <AlertCircle size={17} />{state.error}
          <button className="faculty-directory-retry" onClick={() => setRefresh((value) => value + 1)} type="button">Retry</button>
        </p>
      )}
      {!isLoading && !state.error && !state.academicProfileProvisioned && (
        <p className="workspace-muted" role="status">
          {state.academicProfileProvisioned === false
            ? 'Only opportunities open to all departments are shown until an administrator provisions your official academic profile.'
            : `Academic profile status could not be checked: ${state.profileError}`}
        </p>
      )}

      <div className="opportunity-filters" aria-label="Filter opportunities">
        <label className="opportunity-filters__search">
          <Search size={16} aria-hidden="true" />
          <input
            aria-label="Search opportunities"
            onChange={(event) => updateFilter('search', event.target.value)}
            placeholder="Search title, company, skills..."
            value={filters.search}
          />
        </label>
        <label>
          Category
          <select onChange={(event) => updateFilter('category', event.target.value)} value={filters.category}>
            <option value="">All categories</option>
            {categories.map((item) => <option key={item} value={item}>{item.replaceAll('_', ' ')}</option>)}
          </select>
        </label>
        <label>
          Department
          <select onChange={(event) => updateFilter('departmentId', event.target.value)} value={filters.departmentId}>
            <option value="">All departments</option>
            {departments.map(([id, name]) => <option key={id} value={id}>{name}</option>)}
          </select>
        </label>
        <label>
          Location
          <input
            aria-label="Filter by location"
            onChange={(event) => updateFilter('location', event.target.value)}
            placeholder="City or region"
            value={filters.location}
          />
        </label>
        <label>
          Work mode
          <select onChange={(event) => updateFilter('workMode', event.target.value)} value={filters.workMode}>
            <option value="">All modes</option>
            <option value="REMOTE">Remote</option>
            <option value="HYBRID">Hybrid</option>
            <option value="ONSITE">Onsite</option>
          </select>
        </label>
        <label>
          Skill
          <input
            aria-label="Filter by skill"
            onChange={(event) => updateFilter('skill', event.target.value)}
            placeholder="e.g. Java, Python"
            value={filters.skill}
          />
        </label>
        <label>
          Compensation
          <select onChange={(event) => updateFilter('paid', event.target.value)} value={filters.paid}>
            <option value="">Any</option>
            <option value="PAID">Paid</option>
            <option value="UNPAID">Unpaid</option>
          </select>
        </label>
        <label>
          Deadline status
          <select onChange={(event) => updateFilter('deadlineStatus', event.target.value)} value={filters.deadlineStatus}>
            <option value="OPEN">Open</option>
            <option value="EXPIRING_SOON">Expiring within 7 days</option>
            <option value="EXPIRED">Expired / Closed</option>
          </select>
        </label>
      </div>

      {isLoading ? (
        <div className="faculty-directory-state" aria-live="polite"><LoaderCircle className="spinner" size={22} />Loading opportunities...</div>
      ) : !state.error && opportunities.length === 0 ? (
        <div className="faculty-directory-state faculty-directory-empty">
          <BriefcaseBusiness size={26} /><h2>No matching opportunities</h2>
          <p>Try adjusting your search terms or filters.</p>
        </div>
      ) : (
        <>
          <section className="workspace-list" aria-label="Published opportunities">
            {opportunities.map((opportunity) => {
              const applied = state.appliedIds.has(opportunity.opportunityId)
              const selected = selectedId === opportunity.opportunityId
              const confirmingExternal = externalConfirmId === opportunity.opportunityId
              const showDetails = detailsId === opportunity.opportunityId
              const canApply = state.academicProfileProvisioned === true && !state.applicationsError
              const isExpired = Boolean(opportunity.expired)
              const isExternal = Boolean(opportunity.externalApplication && opportunity.applyUrl)

              return (
                <article className="workspace-card" key={opportunity.opportunityId}>
                  <header>
                    <div style={{ display: 'flex', gap: '0.75rem', alignItems: 'center' }}>
                      <CompanyLogo logoUrl={opportunity.companyLogoUrl} name={opportunity.companyName} />
                      <div>
                        <span className="dashboard-overline">
                          {opportunity.type} · {opportunity.category?.replaceAll('_', ' ') || 'GENERAL'}
                        </span>
                        <h2>{opportunity.title}</h2>
                      </div>
                    </div>
                    <div style={{ display: 'flex', gap: '0.4rem', flexWrap: 'wrap' }}>
                      {opportunity.verified && (
                        <span
                          className="workspace-card__status"
                          title={isExternal
                            ? `Fetched from ${opportunity.sourceName} and checked for India internship eligibility`
                            : 'Published and reviewed by CampusConnect administration'}
                        >
                          <ShieldCheck size={13} aria-hidden="true" />{' '}
                          {isExternal
                            ? `External · ${opportunity.sourceName}`
                            : 'Campus Posting · Admin Reviewed'}
                        </span>
                      )}
                      {isExternal && (
                        <span className="workspace-card__status">Applies externally</span>
                      )}
                      {isExpired && (
                        <span className="workspace-card__status">Expired</span>
                      )}
                      {applied && (
                        <span className="workspace-card__status">Application submitted</span>
                      )}
                    </div>
                  </header>

                  <p className="workspace-card__subheading">
                    {opportunity.companyName}
                    {opportunity.departmentName ? ` · ${opportunity.departmentName}` : ' · All departments'}
                  </p>

                  {showDetails && opportunity.description && <p>{opportunity.description}</p>}

                  <dl className="workspace-facts">
                    <div><dt>Location</dt><dd>{opportunity.location || 'Not specified'}</dd></div>
                    <div><dt>Work mode</dt><dd>{formatWorkMode(opportunity)}</dd></div>
                    <div><dt>Stipend</dt><dd>{formatStipend(opportunity)}</dd></div>
                    <div><dt>Deadline</dt><dd>{formatDateTime(opportunity.applicationDeadline, 'No deadline listed')}</dd></div>
                    <div><dt>Source</dt><dd>{opportunity.sourceName || 'Campus'}</dd></div>
                    <div><dt>Last verified</dt><dd>{formatDateTime(opportunity.lastVerifiedAt, 'Pending')}</dd></div>
                    {showDetails && (
                      <>
                        <div><dt>Eligibility</dt><dd>{opportunity.eligibilityCriteria || 'Open to eligible students'}</dd></div>
                        <div><dt>Duration</dt><dd>{opportunity.durationMonths ? `${opportunity.durationMonths} months` : 'Not specified'}</dd></div>
                      </>
                    )}
                  </dl>

                  {opportunity.skills?.length > 0 && (
                    <p><strong>Skills:</strong> {opportunity.skills.join(', ')}</p>
                  )}

                  {showDetails && opportunity.sourceUrl && (
                    <p>
                      <a href={opportunity.sourceUrl} rel="noreferrer" target="_blank">
                        Original source listing <ExternalLink size={13} aria-hidden="true" />
                      </a>
                    </p>
                  )}

                  <div className="workspace-form__actions">
                    <button
                      className="faculty-button faculty-button--secondary"
                      onClick={() => setDetailsId((current) => current === opportunity.opportunityId ? null : opportunity.opportunityId)}
                      type="button"
                    >
                      {showDetails ? 'Hide details' : 'View details'}
                    </button>

                    {!isExpired && !applied && isExternal && (
                      <>
                        <a
                          className="faculty-button faculty-button--primary"
                          href={opportunity.applyUrl}
                          rel="noreferrer"
                          target="_blank"
                        >
                          Apply on Company Website <ExternalLink size={14} aria-hidden="true" />
                        </a>
                        {canApply && !confirmingExternal && (
                          <button
                            className="faculty-button faculty-button--secondary"
                            onClick={() => {
                              setExternalConfirmId(opportunity.opportunityId)
                              setAction({ loading: false, error: '', success: '' })
                            }}
                            type="button"
                          >
                            I have applied externally
                          </button>
                        )}
                      </>
                    )}

                    {!isExpired && !applied && !isExternal && canApply && !selected && (
                      <button
                        className="faculty-button faculty-button--primary"
                        onClick={() => {
                          setSelectedId(opportunity.opportunityId)
                          setAction({ loading: false, error: '', success: '' })
                        }}
                        type="button"
                      >
                        Apply
                      </button>
                    )}
                  </div>

                  {isExpired && (
                    <p className="workspace-muted">This opportunity has expired and is no longer accepting applications.</p>
                  )}
                  {applied && (
                    <p className="workspace-muted">Application submitted. View status under My Applications.</p>
                  )}
                  {!isExpired && !applied && !canApply && (
                    <p className="workspace-muted">
                      {state.applicationsError
                        ? 'Application status must be available before recording an application.'
                        : 'An administrator must provision your academic profile before recording an application.'}
                    </p>
                  )}

                  {confirmingExternal && !isExpired && !applied && (
                    <div className="workspace-form">
                      <p className="workspace-muted">
                        Only confirm after you have completed your application on {opportunity.companyName}’s website.
                      </p>
                      <div className="workspace-form__actions">
                        <button
                          className="faculty-button faculty-button--primary"
                          disabled={action.loading}
                          onClick={() => submitApplication(opportunity.opportunityId, true)}
                          type="button"
                        >
                          {action.loading ? 'Recording…' : 'Confirm external application'}
                        </button>
                        <button
                          className="faculty-button faculty-button--secondary"
                          onClick={() => setExternalConfirmId(null)}
                          type="button"
                        >
                          Cancel
                        </button>
                      </div>
                    </div>
                  )}

                  {selected && !isExpired && !applied && !isExternal && (
                    <form className="workspace-form" onSubmit={(event) => {
                      event.preventDefault()
                      submitApplication(opportunity.opportunityId, false)
                    }}>
                      <label>
                        Optional cover letter
                        <textarea maxLength={10000} onChange={(event) => setCoverLetter(event.target.value)} value={coverLetter} />
                      </label>
                      <div className="workspace-form__actions">
                        <button className="faculty-button faculty-button--primary" disabled={action.loading} type="submit">
                          {action.loading ? 'Submitting…' : 'Submit application'}
                        </button>
                        <button className="faculty-button faculty-button--secondary" onClick={() => setSelectedId(null)} type="button">
                          Cancel
                        </button>
                      </div>
                    </form>
                  )}
                </article>
              )
            })}
          </section>

          {state.pageData.totalPages > 1 && (
            <footer className="faculty-directory-pagination">
              <button
                aria-label="Previous page"
                className="faculty-page-button"
                disabled={page <= 0}
                onClick={() => setPage((current) => Math.max(0, current - 1))}
                type="button"
              >
                <ChevronLeft aria-hidden="true" size={17} />
                Previous
              </button>
              <span>Page {page + 1} of {state.pageData.totalPages}</span>
              <button
                aria-label="Next page"
                className="faculty-page-button"
                disabled={page + 1 >= state.pageData.totalPages}
                onClick={() => setPage((current) => current + 1)}
                type="button"
              >
                Next
                <ChevronRight aria-hidden="true" size={17} />
              </button>
            </footer>
          )}
        </>
      )}
    </div>
  )
}
