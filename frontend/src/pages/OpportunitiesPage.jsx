import { useEffect, useMemo, useState } from 'react'
import {
  AlertCircle,
  ArrowRight,
  Bookmark,
  BriefcaseBusiness,
  CalendarDays,
  Check,
  ChevronLeft,
  ChevronRight,
  ExternalLink,
  LoaderCircle,
  MapPin,
  Search,
  SlidersHorizontal,
  X,
} from 'lucide-react'
import { Link } from 'react-router-dom'
import { getApiErrorMessage } from '../services/authErrors.js'
import {
  applyToOpportunity,
  listApplications,
  searchOpportunities,
} from '../services/workspace.js'

const PAGE_SIZE = 12

const INITIAL_BG = ['#dcfce7', '#ede9fe', '#fef3c7', '#e0f2fe', '#fce7f3', '#f1f5f9']

function initialsFor(name = '') {
  const words = name.trim().split(/\s+/).filter(Boolean)
  if (words.length === 0) return 'CC'
  if (words.length === 1) return words[0].slice(0, 2).toUpperCase()
  return (words[0][0] + words[1][0]).toUpperCase()
}

function formatDate(value) {
  if (!value) return 'Rolling'
  const date = new Date(value.endsWith('Z') ? value : `${value}Z`)
  if (Number.isNaN(date.getTime())) return 'Rolling'
  return new Intl.DateTimeFormat(undefined, { day: 'numeric', month: 'short', year: 'numeric' }).format(date)
}

function daysUntil(value) {
  if (!value) return null
  const date = new Date(value.endsWith('Z') ? value : `${value}Z`)
  if (Number.isNaN(date.getTime())) return null
  return Math.ceil((date.getTime() - Date.now()) / (1000 * 60 * 60 * 24))
}

function formatPay(opportunity) {
  if (opportunity.stipendText) return opportunity.stipendText
  if (opportunity.stipendAmount != null && Number(opportunity.stipendAmount) > 0) {
    return `${opportunity.currency || '₹'} ${Number(opportunity.stipendAmount).toLocaleString()}`.trim()
  }
  if (opportunity.paid === false) return 'Unpaid'
  return 'Pay not listed'
}

function formatWorkMode(opportunity) {
  if (opportunity.workMode === 'REMOTE' || opportunity.remote) return 'Remote'
  if (opportunity.workMode === 'HYBRID') return 'Hybrid'
  return 'Onsite'
}

export default function OpportunitiesPage() {
  const [refresh, setRefresh] = useState(0)
  const [page, setPage] = useState(0)
  const [showMoreFilters, setShowMoreFilters] = useState(false)
  const [savedIds, setSavedIds] = useState(() => new Set())
  const [tab, setTab] = useState('explore')
  const [applyTarget, setApplyTarget] = useState(null)
  const [coverLetter, setCoverLetter] = useState('')
  const [busyApply, setBusyApply] = useState(false)
  const [actionError, setActionError] = useState('')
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
  })

  const queryKey = JSON.stringify([filters, page, refresh])
  const isLoading = state.key !== queryKey

  useEffect(() => {
    const controller = new AbortController()
    Promise.all([
      searchOpportunities({ ...filters, page, size: PAGE_SIZE }, controller.signal),
      listApplications(controller.signal).catch(() => []),
    ])
      .then(([pageData, apps]) => {
        const appliedIds = new Set(apps.map((a) => String(a.opportunityId)))
        setState({ key: queryKey, pageData, appliedIds, error: '' })
      })
      .catch((error) => {
        if (!controller.signal.aborted) {
          setState({
            key: queryKey,
            pageData: { opportunities: [], page: 0, size: PAGE_SIZE, totalElements: 0, totalPages: 0 },
            appliedIds: new Set(),
            error: getApiErrorMessage(error, 'Opportunities could not be loaded.'),
          })
        }
      })
    return () => controller.abort()
  }, [filters, page, queryKey])

  function updateFilter(key, value) {
    setFilters((prev) => ({ ...prev, [key]: value }))
    setPage(0)
  }

  function toggleSaved(id) {
    setSavedIds((prev) => {
      const next = new Set(prev)
      if (next.has(id)) next.delete(id)
      else next.add(id)
      return next
    })
  }

  async function submitApplication(opportunity) {
    setActionError('')
    setBusyApply(true)
    try {
      await applyToOpportunity(opportunity.opportunityId, coverLetter, Boolean(opportunity.applyUrl))
      setApplyTarget(null)
      setCoverLetter('')
      setRefresh((v) => v + 1)
    } catch (err) {
      setActionError(getApiErrorMessage(err, 'Could not submit application.'))
    } finally {
      setBusyApply(false)
    }
  }

  const activeFilterChips = useMemo(() => {
    const chips = []
    if (filters.category) chips.push({ key: 'category', label: `Category: ${filters.category}` })
    if (filters.workMode) chips.push({ key: 'workMode', label: `Mode: ${filters.workMode}` })
    if (filters.paid) chips.push({ key: 'paid', label: filters.paid === 'true' ? 'Paid' : 'Unpaid' })
    if (filters.departmentId) chips.push({ key: 'departmentId', label: `Dept #${filters.departmentId}` })
    if (filters.location) chips.push({ key: 'location', label: `Location: ${filters.location}` })
    if (filters.skill) chips.push({ key: 'skill', label: `Skill: ${filters.skill}` })
    return chips
  }, [filters])

  const displayedOpportunities = useMemo(() => {
    const all = state.pageData.opportunities ?? []
    if (tab === 'saved') return all.filter((o) => savedIds.has(String(o.opportunityId)))
    return all
  }, [state.pageData.opportunities, tab, savedIds])

  return (
    <div className="dashboard-page" style={{ display: 'grid', gap: '1.15rem' }}>
      {/* Lavender Hero Banner */}
      <header
        style={{
          background: 'linear-gradient(125deg, #f5f3ff 0%, #ede9fe 65%, #e9d5ff 100%)',
          border: '1px solid #ddd6fe',
          borderRadius: '1.25rem',
          padding: '2rem 2.25rem',
          display: 'grid',
          gap: '0.6rem',
        }}
      >
        <span
          style={{
            justifySelf: 'start',
            background: '#ffffff',
            color: '#5b21b6',
            border: '1px solid #ddd6fe',
            borderRadius: '999px',
            padding: '0.25rem 0.8rem',
            fontSize: '0.78rem',
            fontWeight: 600,
          }}
        >
          ✦ Campus career hub
        </span>
        <h1 style={{ margin: 0, fontSize: 'clamp(1.8rem, 3.2vw, 2.5rem)', lineHeight: 1.08, color: '#0f172a' }}>
          Internships &amp;
          <br />
          <span style={{ color: '#6d28d9' }}>Opportunities</span>
        </h1>
        <p style={{ margin: 0, color: '#475569', maxWidth: '460px', fontSize: '0.94rem' }}>
          Find internships, workshops, and projects to put your skills into practice.
        </p>
      </header>

      {/* Tabs */}
      <div style={{ display: 'flex', flexWrap: 'wrap', gap: '0.6rem', alignItems: 'center' }}>
        <button
          type="button"
          onClick={() => setTab('explore')}
          style={{
            display: 'inline-flex',
            alignItems: 'center',
            gap: '0.4rem',
            padding: '0.5rem 1rem',
            borderRadius: '0.65rem',
            border: 'none',
            background: tab === 'explore' ? '#6d28d9' : '#f1f5f9',
            color: tab === 'explore' ? '#ffffff' : '#334155',
            fontWeight: 600,
            cursor: 'pointer',
          }}
        >
          <BriefcaseBusiness size={15} /> Explore
        </button>
        <button
          type="button"
          onClick={() => setTab('saved')}
          style={{
            display: 'inline-flex',
            alignItems: 'center',
            gap: '0.4rem',
            padding: '0.5rem 1rem',
            borderRadius: '0.65rem',
            border: '1px solid #e2e8f0',
            background: tab === 'saved' ? '#ede9fe' : '#ffffff',
            color: '#334155',
            fontWeight: 600,
            cursor: 'pointer',
          }}
        >
          <Bookmark size={15} /> Saved ({savedIds.size})
        </button>
        <Link
          to="/student/applications"
          style={{
            display: 'inline-flex',
            alignItems: 'center',
            gap: '0.4rem',
            padding: '0.5rem 1rem',
            borderRadius: '0.65rem',
            border: '1px solid #e2e8f0',
            background: '#ffffff',
            color: '#334155',
            fontWeight: 600,
            textDecoration: 'none',
          }}
        >
          <Check size={15} /> My applications ({state.appliedIds.size})
        </Link>
        <Link
          to="/student/placement"
          style={{
            display: 'inline-flex',
            alignItems: 'center',
            gap: '0.4rem',
            padding: '0.5rem 1rem',
            borderRadius: '0.65rem',
            border: '1px solid #ddd6fe',
            background: '#f5f3ff',
            color: '#5b21b6',
            fontWeight: 600,
            textDecoration: 'none',
          }}
        >
          ✦ Smart Placement
        </Link>
      </div>

      {/* Filters Card */}
      <section
        style={{
          background: '#ffffff',
          border: '1px solid #e2e8f0',
          borderRadius: '1rem',
          padding: '1.15rem 1.25rem',
          display: 'grid',
          gap: '0.85rem',
        }}
      >
        <div style={{ position: 'relative' }}>
          <Search size={16} style={{ position: 'absolute', left: '0.85rem', top: '50%', transform: 'translateY(-50%)', color: '#64748b' }} />
          <input
            type="search"
            placeholder="Search title, company, or skill..."
            value={filters.search}
            onChange={(e) => updateFilter('search', e.target.value)}
            style={{ width: '100%', padding: '0.65rem 0.9rem 0.65rem 2.4rem', borderRadius: '0.65rem', border: '1px solid #cbd5e1', boxSizing: 'border-box' }}
          />
        </div>

        <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: '0.75rem' }}>
          <select value={filters.category} onChange={(e) => updateFilter('category', e.target.value)} style={{ padding: '0.6rem 0.75rem', borderRadius: '0.65rem', border: '1px solid #cbd5e1', background: '#fff' }}>
            <option value="">All categories</option>
            <option value="INTERNSHIP">Internship</option>
            <option value="FELLOWSHIP">Fellowship</option>
            <option value="WORKSHOP">Workshop</option>
            <option value="RESEARCH">Research</option>
            <option value="HACKATHON">Hackathon</option>
          </select>

          <select value={filters.workMode} onChange={(e) => updateFilter('workMode', e.target.value)} style={{ padding: '0.6rem 0.75rem', borderRadius: '0.65rem', border: '1px solid #cbd5e1', background: '#fff' }}>
            <option value="">All modes</option>
            <option value="REMOTE">Remote</option>
            <option value="HYBRID">Hybrid</option>
            <option value="ONSITE">Onsite</option>
          </select>

          <select value={filters.paid} onChange={(e) => updateFilter('paid', e.target.value)} style={{ padding: '0.6rem 0.75rem', borderRadius: '0.65rem', border: '1px solid #cbd5e1', background: '#fff' }}>
            <option value="">Any pay</option>
            <option value="true">Paid</option>
            <option value="false">Unpaid</option>
          </select>

          <button
            type="button"
            onClick={() => setShowMoreFilters((v) => !v)}
            style={{
              display: 'inline-flex',
              alignItems: 'center',
              justifyContent: 'center',
              gap: '0.4rem',
              padding: '0.6rem 0.85rem',
              borderRadius: '0.65rem',
              border: '1px solid #ddd6fe',
              background: showMoreFilters ? '#f5f3ff' : '#ffffff',
              color: '#5b21b6',
              fontWeight: 600,
              cursor: 'pointer',
            }}
          >
            <SlidersHorizontal size={15} /> More filters
          </button>
        </div>

        {showMoreFilters && (
          <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: '0.75rem', paddingTop: '0.35rem', borderTop: '1px solid #f1f5f9' }}>
            <input placeholder="Department ID" value={filters.departmentId} onChange={(e) => updateFilter('departmentId', e.target.value)} style={{ padding: '0.55rem 0.75rem', borderRadius: '0.6rem', border: '1px solid #cbd5e1' }} />
            <input placeholder="Location (e.g. Hyderabad)" value={filters.location} onChange={(e) => updateFilter('location', e.target.value)} style={{ padding: '0.55rem 0.75rem', borderRadius: '0.6rem', border: '1px solid #cbd5e1' }} />
            <input placeholder="Skill (e.g. Java, Python)" value={filters.skill} onChange={(e) => updateFilter('skill', e.target.value)} style={{ padding: '0.55rem 0.75rem', borderRadius: '0.6rem', border: '1px solid #cbd5e1' }} />
          </div>
        )}

        {activeFilterChips.length > 0 && (
          <div style={{ display: 'flex', flexWrap: 'wrap', gap: '0.4rem' }}>
            {activeFilterChips.map((chip) => (
              <button
                key={chip.key}
                type="button"
                onClick={() => updateFilter(chip.key, '')}
                style={{
                  display: 'inline-flex',
                  alignItems: 'center',
                  gap: '0.3rem',
                  fontSize: '0.76rem',
                  fontWeight: 600,
                  padding: '0.2rem 0.6rem',
                  borderRadius: '999px',
                  background: '#ede9fe',
                  color: '#5b21b6',
                  border: 'none',
                  cursor: 'pointer',
                }}
              >
                {chip.label} <X size={12} />
              </button>
            ))}
          </div>
        )}
      </section>

      <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center' }}>
        <strong style={{ fontSize: '0.96rem', color: '#0f172a' }}>
          Open opportunities ({displayedOpportunities.length})
        </strong>
      </div>

      {state.error && (
        <p className="faculty-directory-error" role="alert"><AlertCircle size={17} />{state.error}</p>
      )}
      {actionError && (
        <p className="faculty-directory-error" role="alert"><AlertCircle size={17} />{actionError}</p>
      )}

      {isLoading ? (
        <div className="faculty-directory-state"><LoaderCircle className="spinner" size={22} /> Loading opportunities...</div>
      ) : displayedOpportunities.length === 0 ? (
        <div className="faculty-directory-state faculty-directory-empty">
          <BriefcaseBusiness size={26} />
          <h2>No opportunities found</h2>
          <p>Try clearing a filter or switching back to Explore.</p>
        </div>
      ) : (
        <section className="opportunities-grid">
          {displayedOpportunities.map((opp, idx) => {
            const idStr = String(opp.opportunityId)
            const isApplied = state.appliedIds.has(idStr)
            const isSaved = savedIds.has(idStr)
            const remaining = daysUntil(opp.applicationDeadline)
            const isUrgent = remaining != null && remaining >= 0 && remaining <= 3
            const payLabel = formatPay(opp)
            const modeLabel = formatWorkMode(opp)
            const skills = Array.isArray(opp.skills) ? opp.skills.slice(0, 3) : []

            return (
              <article className="opportunity-card" key={opp.opportunityId}>
                <div style={{ display: 'grid', gap: '0.7rem' }}>
                  <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'flex-start', gap: '0.75rem' }}>
                    <div style={{ display: 'flex', gap: '0.75rem', alignItems: 'flex-start', minWidth: 0 }}>
                      <div
                        style={{
                          width: '2.65rem',
                          height: '2.65rem',
                          borderRadius: '0.7rem',
                          flexShrink: 0,
                          display: 'grid',
                          placeItems: 'center',
                          fontWeight: 700,
                          fontSize: '0.9rem',
                          color: '#1e293b',
                          background: INITIAL_BG[idx % INITIAL_BG.length],
                        }}
                      >
                        {initialsFor(opp.companyName)}
                      </div>
                      <div style={{ minWidth: 0 }}>
                        <div style={{ fontSize: '0.74rem', fontWeight: 700, color: '#6d28d9' }}>
                          {opp.category || 'Opportunity'}
                        </div>
                        <h3 style={{ margin: '0.1rem 0 0', fontSize: '1.05rem', color: '#0f172a' }}>
                          {opp.title}
                        </h3>
                        <div style={{ fontSize: '0.84rem', color: '#64748b' }}>
                          {opp.companyName}
                        </div>
                      </div>
                    </div>

                    <button
                      type="button"
                      aria-label={isSaved ? 'Remove bookmark' : 'Save opportunity'}
                      onClick={() => toggleSaved(idStr)}
                      style={{ background: 'transparent', border: 'none', color: isSaved ? '#6d28d9' : '#94a3b8', cursor: 'pointer', padding: '0.2rem' }}
                    >
                      <Bookmark size={18} fill={isSaved ? '#6d28d9' : 'none'} />
                    </button>
                  </div>

                  {/* Badges */}
                  <div style={{ display: 'flex', flexWrap: 'wrap', gap: '0.4rem' }}>
                    <span style={{ fontSize: '0.75rem', fontWeight: 600, padding: '0.18rem 0.6rem', borderRadius: '999px', background: '#ede9fe', color: '#5b21b6' }}>
                      {modeLabel}
                    </span>
                    <span style={{ fontSize: '0.75rem', fontWeight: 600, padding: '0.18rem 0.6rem', borderRadius: '999px', background: payLabel === 'Pay not listed' ? '#f1f5f9' : '#ecfdf5', color: payLabel === 'Pay not listed' ? '#475569' : '#15803d' }}>
                      {payLabel}
                    </span>
                    {isApplied && (
                      <span style={{ display: 'inline-flex', alignItems: 'center', gap: '0.25rem', fontSize: '0.75rem', fontWeight: 700, padding: '0.18rem 0.6rem', borderRadius: '999px', background: '#dcfce7', color: '#15803d' }}>
                        <Check size={12} /> Applied
                      </span>
                    )}
                  </div>

                  <div style={{ display: 'inline-flex', alignItems: 'center', gap: '0.3rem', fontSize: '0.82rem', color: '#64748b' }}>
                    <MapPin size={14} /> {opp.location || modeLabel}
                  </div>

                  {skills.length > 0 && (
                    <div style={{ display: 'flex', flexWrap: 'wrap', gap: '0.35rem' }}>
                      {skills.map((skill) => (
                        <span key={skill} style={{ fontSize: '0.72rem', padding: '0.15rem 0.5rem', borderRadius: '0.4rem', border: '1px solid #e2e8f0', color: '#475569', background: '#f8fafc' }}>
                          {skill}
                        </span>
                      ))}
                    </div>
                  )}
                </div>

                {/* Footer */}
                <div style={{ display: 'flex', flexWrap: 'wrap', alignItems: 'center', justifyContent: 'space-between', gap: '0.6rem', marginTop: '0.9rem', paddingTop: '0.75rem', borderTop: '1px solid #f1f5f9' }}>
                  <div style={{ display: 'flex', alignItems: 'center', gap: '0.4rem', fontSize: '0.8rem', color: '#475569' }}>
                    <CalendarDays size={14} />
                    <span>{formatDate(opp.applicationDeadline)}</span>
                    {isUrgent && (
                      <span className="opportunity-meta-chip opportunity-deadline--urgent">
                        Closes in {remaining} {remaining === 1 ? 'day' : 'days'}
                      </span>
                    )}
                  </div>

                  {isApplied ? (
                    <Link
                      to="/student/applications"
                      style={{
                        display: 'inline-flex',
                        alignItems: 'center',
                        gap: '0.3rem',
                        padding: '0.42rem 0.85rem',
                        borderRadius: '0.6rem',
                        border: '1px solid #ddd6fe',
                        color: '#5b21b6',
                        fontWeight: 600,
                        fontSize: '0.84rem',
                        textDecoration: 'none',
                      }}
                    >
                      View application <ArrowRight size={14} />
                    </Link>
                  ) : opp.applyUrl ? (
                    <a
                      href={opp.applyUrl}
                      target="_blank"
                      rel="noreferrer"
                      style={{
                        display: 'inline-flex',
                        alignItems: 'center',
                        gap: '0.3rem',
                        padding: '0.42rem 0.85rem',
                        borderRadius: '0.6rem',
                        border: '1px solid #6d28d9',
                        background: '#6d28d9',
                        color: '#ffffff',
                        fontWeight: 600,
                        fontSize: '0.84rem',
                        textDecoration: 'none',
                      }}
                    >
                      Apply <ExternalLink size={13} />
                    </a>
                  ) : (
                    <button
                      type="button"
                      onClick={() => { setApplyTarget(opp); setCoverLetter('') }}
                      style={{
                        display: 'inline-flex',
                        alignItems: 'center',
                        gap: '0.3rem',
                        padding: '0.42rem 0.85rem',
                        borderRadius: '0.6rem',
                        border: '1px solid #ddd6fe',
                        background: '#ffffff',
                        color: '#5b21b6',
                        fontWeight: 600,
                        fontSize: '0.84rem',
                        cursor: 'pointer',
                      }}
                    >
                      Apply <ArrowRight size={14} />
                    </button>
                  )}
                </div>
              </article>
            )
          })}
        </section>
      )}

      {applyTarget && (
        <section style={{ background: '#f8fafc', border: '1px solid #c4b5fd', borderRadius: '1rem', padding: '1.15rem', display: 'grid', gap: '0.7rem' }}>
          <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center' }}>
            <strong>Apply for: {applyTarget.title}</strong>
            <button type="button" className="faculty-directory-retry" onClick={() => setApplyTarget(null)}>Close</button>
          </div>
          <textarea
            rows={3}
            placeholder="Optional cover letter..."
            value={coverLetter}
            onChange={(e) => setCoverLetter(e.target.value)}
            style={{ border: '1px solid #cbd5e1', borderRadius: '0.6rem', padding: '0.6rem' }}
          />
          <div>
            <button
              type="button"
              disabled={busyApply}
              onClick={() => submitApplication(applyTarget)}
              style={{ padding: '0.55rem 1.1rem', borderRadius: '0.6rem', border: 'none', background: '#6d28d9', color: '#fff', fontWeight: 600, cursor: 'pointer' }}
            >
              {busyApply ? 'Submitting...' : 'Submit application'}
            </button>
          </div>
        </section>
      )}

      {state.pageData.totalPages > 1 && (
        <div style={{ display: 'flex', justifyContent: 'flex-end', alignItems: 'center', gap: '0.4rem' }}>
          <button
            type="button"
            disabled={page <= 0}
            onClick={() => setPage((p) => Math.max(0, p - 1))}
            className="faculty-button faculty-button--secondary"
          >
            <ChevronLeft size={15} /> Previous
          </button>
          <span style={{ padding: '0.45rem 0.85rem', borderRadius: '0.55rem', background: '#6d28d9', color: '#fff', fontWeight: 700, fontSize: '0.86rem' }}>
            {page + 1}
          </span>
          <button
            type="button"
            disabled={page + 1 >= state.pageData.totalPages}
            onClick={() => setPage((p) => p + 1)}
            className="faculty-button faculty-button--secondary"
          >
            Next <ChevronRight size={15} />
          </button>
        </div>
      )}
    </div>
  )
}
