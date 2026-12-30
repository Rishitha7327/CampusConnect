import { useEffect, useMemo, useState } from 'react'
import {
  AlertCircle,
  ArrowRight,
  Building2,
  CheckCircle2,
  ChevronRight,
  ClipboardCheck,
  Clock3,
  ExternalLink,
  Layers,
  LoaderCircle,
  Search,
} from 'lucide-react'
import { Link } from 'react-router-dom'
import { getApiErrorMessage } from '../services/authErrors.js'
import { listApplications } from '../services/workspace.js'

function initialsFor(name = '') {
  const words = name.trim().split(/\s+/).filter(Boolean)
  if (words.length === 0) return 'CC'
  if (words.length === 1) return words[0].slice(0, 2).toUpperCase()
  return (words[0][0] + words[1][0]).toUpperCase()
}

function formatDate(value) {
  if (!value) return 'Recently'
  const date = new Date(value.endsWith('Z') ? value : `${value}Z`)
  if (Number.isNaN(date.getTime())) return 'Recently'
  return new Intl.DateTimeFormat(undefined, { month: 'short', day: 'numeric', year: 'numeric' }).format(date)
}

function isExternalApplication(app) {
  return Boolean(app.applyUrl) || (app.sourceName && app.sourceName !== 'CAMPUS_ADMIN')
}

export default function ApplicationsPage() {
  const [state, setState] = useState({ loading: true, apps: [], error: '' })
  const [search, setSearch] = useState('')
  const [statusFilter, setStatusFilter] = useState('')
  const [selectedId, setSelectedId] = useState(null)

  useEffect(() => {
    const controller = new AbortController()
    listApplications(controller.signal)
      .then((apps) => {
        setState({ loading: false, apps, error: '' })
        if (apps.length > 0) setSelectedId(apps[0].applicationId ?? apps[0].opportunityId)
      })
      .catch((error) => {
        if (!controller.signal.aborted) {
          setState({
            loading: false,
            apps: [],
            error: getApiErrorMessage(error, 'Applications could not be loaded.'),
          })
        }
      })
    return () => controller.abort()
  }, [])

  const stats = useMemo(() => {
    const total = state.apps.length
    const external = state.apps.filter(isExternalApplication).length
    const internal = total - external
    return { total, internal, external }
  }, [state.apps])

  const filteredApps = useMemo(() => {
    const term = search.trim().toLowerCase()
    return state.apps.filter((app) => {
      const matchesStatus = !statusFilter || String(app.status || '').toUpperCase() === statusFilter
      const matchesSearch =
        !term ||
        String(app.opportunityTitle || app.title || '').toLowerCase().includes(term) ||
        String(app.companyName || '').toLowerCase().includes(term)
      return matchesStatus && matchesSearch
    })
  }, [state.apps, search, statusFilter])

  const selected = useMemo(
    () => filteredApps.find((a) => (a.applicationId ?? a.opportunityId) === selectedId) ?? filteredApps[0] ?? null,
    [filteredApps, selectedId],
  )

  return (
    <div className="dashboard-page" style={{ display: 'grid', gap: '1.15rem' }}>
      {/* Hero Banner */}
      <header
        style={{
          background: 'linear-gradient(125deg, #1e1145 0%, #3b1d7a 58%, #5b21b6 100%)',
          borderRadius: '1.25rem',
          padding: '2rem 2.25rem',
          color: '#ffffff',
          display: 'flex',
          flexWrap: 'wrap',
          alignItems: 'center',
          justifyContent: 'space-between',
          gap: '1.5rem',
          boxShadow: '0 14px 36px rgba(46, 16, 101, 0.24)',
        }}
      >
        <div style={{ display: 'grid', gap: '0.65rem', maxWidth: '520px' }}>
          <span
            style={{
              justifySelf: 'start',
              display: 'inline-flex',
              alignItems: 'center',
              gap: '0.35rem',
              fontSize: '0.76rem',
              fontWeight: 600,
              padding: '0.25rem 0.75rem',
              borderRadius: '999px',
              background: 'rgba(255,255,255,0.14)',
              border: '1px solid rgba(255,255,255,0.22)',
            }}
          >
            <ClipboardCheck size={13} /> Career tracker
          </span>
          <h1 style={{ margin: 0, fontSize: 'clamp(1.9rem, 3.5vw, 2.6rem)', color: '#ffffff', letterSpacing: '-0.02em' }}>
            My <span style={{ color: '#ddd6fe' }}>Applications</span>
          </h1>
          <p style={{ margin: 0, color: 'rgba(255,255,255,0.86)', fontSize: '0.94rem', lineHeight: 1.5 }}>
            Review your campus applications and the external applications you&apos;ve marked as submitted.
          </p>
          <Link
            to="/student/opportunities"
            style={{
              justifySelf: 'start',
              marginTop: '0.2rem',
              display: 'inline-flex',
              alignItems: 'center',
              gap: '0.4rem',
              padding: '0.6rem 1.15rem',
              borderRadius: '0.65rem',
              background: '#d9f99d',
              color: '#1e1b4b',
              fontWeight: 700,
              fontSize: '0.88rem',
              textDecoration: 'none',
            }}
          >
            Browse opportunities <ArrowRight size={15} />
          </Link>
        </div>

        <svg aria-hidden="true" viewBox="0 0 180 140" style={{ width: '165px', flexShrink: 0, opacity: 0.95 }}>
          <rect x="38" y="20" width="96" height="106" rx="14" fill="#ede9fe" transform="rotate(-6 86 73)" />
          <rect x="64" y="10" width="44" height="16" rx="6" fill="#a78bfa" transform="rotate(-6 86 18)" />
          <circle cx="62" cy="52" r="9" fill="#6d28d9" />
          <path d="M58 52 L61 55 L67 49" fill="none" stroke="#fff" strokeWidth="2.2" strokeLinecap="round" />
          <rect x="78" y="48" width="40" height="6" rx="3" fill="#a78bfa" />
          <circle cx="65" cy="78" r="8" fill="none" stroke="#a78bfa" strokeWidth="2" />
          <rect x="80" y="75" width="38" height="6" rx="3" fill="#c4b5fd" />
          <rect x="116" y="84" width="42" height="38" rx="10" fill="#d9f99d" stroke="#bef264" />
          <path d="M128 103 L135 110 L147 96" fill="none" stroke="#1e1b4b" strokeWidth="3" strokeLinecap="round" />
        </svg>
      </header>

      {/* KPI Row */}
      <section style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(210px, 1fr))', gap: '0.9rem' }}>
        <div style={{ background: '#ffffff', border: '1px solid #ddd6fe', borderRadius: '0.95rem', padding: '1rem 1.15rem', display: 'flex', alignItems: 'center', gap: '0.85rem' }}>
          <span style={{ width: '2.5rem', height: '2.5rem', borderRadius: '0.7rem', background: '#ede9fe', color: '#6d28d9', display: 'grid', placeItems: 'center' }}>
            <Layers size={18} />
          </span>
          <div>
            <div style={{ fontSize: '0.78rem', color: '#64748b' }}>Total applications</div>
            <div style={{ fontSize: '1.5rem', fontWeight: 800, color: '#0f172a' }}>{stats.total}</div>
          </div>
        </div>
        <div style={{ background: '#ffffff', border: '1px solid #e2e8f0', borderRadius: '0.95rem', padding: '1rem 1.15rem', display: 'flex', alignItems: 'center', gap: '0.85rem' }}>
          <span style={{ width: '2.5rem', height: '2.5rem', borderRadius: '0.7rem', background: '#e0f2fe', color: '#0369a1', display: 'grid', placeItems: 'center' }}>
            <Building2 size={18} />
          </span>
          <div>
            <div style={{ fontSize: '0.78rem', color: '#64748b' }}>Internal applications</div>
            <div style={{ fontSize: '1.5rem', fontWeight: 800, color: '#0f172a' }}>{stats.internal}</div>
          </div>
        </div>
        <div style={{ background: '#ffffff', border: '1px solid #e2e8f0', borderRadius: '0.95rem', padding: '1rem 1.15rem', display: 'flex', alignItems: 'center', gap: '0.85rem' }}>
          <span style={{ width: '2.5rem', height: '2.5rem', borderRadius: '0.7rem', background: '#dcfce7', color: '#15803d', display: 'grid', placeItems: 'center' }}>
            <ExternalLink size={18} />
          </span>
          <div>
            <div style={{ fontSize: '0.78rem', color: '#64748b' }}>Self-confirmed external</div>
            <div style={{ fontSize: '1.5rem', fontWeight: 800, color: '#0f172a' }}>{stats.external}</div>
          </div>
        </div>
      </section>

      {state.error && (
        <p className="faculty-directory-error" role="alert"><AlertCircle size={17} />{state.error}</p>
      )}

      {/* Application history card */}
      <section style={{ background: '#ffffff', border: '1px solid #e2e8f0', borderRadius: '1rem', padding: '1.2rem', display: 'grid', gap: '0.9rem' }}>
        <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center' }}>
          <h2 style={{ margin: 0, fontSize: '1.15rem', color: '#0f172a' }}>Application history</h2>
          <span style={{ fontSize: '0.84rem', color: '#64748b' }}>
            {filteredApps.length} {filteredApps.length === 1 ? 'application' : 'applications'}
          </span>
        </div>

        <div style={{ display: 'flex', flexWrap: 'wrap', gap: '0.75rem' }}>
          <div style={{ position: 'relative', flex: '1 1 260px' }}>
            <Search size={16} style={{ position: 'absolute', left: '0.85rem', top: '50%', transform: 'translateY(-50%)', color: '#64748b' }} />
            <input
              type="search"
              placeholder="Search by role or company..."
              value={search}
              onChange={(e) => setSearch(e.target.value)}
              style={{ width: '100%', padding: '0.6rem 0.9rem 0.6rem 2.35rem', borderRadius: '0.6rem', border: '1px solid #cbd5e1', boxSizing: 'border-box' }}
            />
          </div>
          <select
            value={statusFilter}
            onChange={(e) => setStatusFilter(e.target.value)}
            style={{ padding: '0.6rem 0.85rem', borderRadius: '0.6rem', border: '1px solid #cbd5e1', background: '#fff' }}
          >
            <option value="">All statuses</option>
            <option value="SUBMITTED">Submitted</option>
            <option value="APPLIED">Applied</option>
            <option value="SHORTLISTED">Shortlisted</option>
            <option value="ACCEPTED">Accepted</option>
            <option value="REJECTED">Rejected</option>
          </select>
        </div>

        {state.loading ? (
          <div className="faculty-directory-state"><LoaderCircle className="spinner" size={20} /> Loading applications...</div>
        ) : filteredApps.length === 0 ? (
          <div className="faculty-directory-state faculty-directory-empty">
            <ClipboardCheck size={24} />
            <h3>No applications yet</h3>
            <p>Apply to an opportunity from Internships &amp; Opportunities to track it here.</p>
          </div>
        ) : (
          <div style={{ display: 'grid', gap: '0.6rem' }}>
            {filteredApps.map((app) => {
              const id = app.applicationId ?? app.opportunityId
              const isSelected = selected && (selected.applicationId ?? selected.opportunityId) === id
              const external = isExternalApplication(app)
              return (
                <button
                  key={id}
                  type="button"
                  onClick={() => setSelectedId(id)}
                  style={{
                    width: '100%',
                    textAlign: 'left',
                    display: 'flex',
                    alignItems: 'center',
                    justifyContent: 'space-between',
                    gap: '0.85rem',
                    padding: '0.85rem 1rem',
                    borderRadius: '0.85rem',
                    border: isSelected ? '1px solid #a78bfa' : '1px solid #e2e8f0',
                    background: isSelected ? '#f5f3ff' : '#ffffff',
                    cursor: 'pointer',
                  }}
                >
                  <div style={{ display: 'flex', alignItems: 'center', gap: '0.85rem', minWidth: 0 }}>
                    <div
                      style={{
                        width: '2.55rem',
                        height: '2.55rem',
                        borderRadius: '0.65rem',
                        flexShrink: 0,
                        display: 'grid',
                        placeItems: 'center',
                        fontWeight: 700,
                        fontSize: '0.86rem',
                        background: external ? '#dcfce7' : '#ede9fe',
                        color: external ? '#15803d' : '#5b21b6',
                      }}
                    >
                      {initialsFor(app.companyName)}
                    </div>
                    <div style={{ minWidth: 0 }}>
                      <div style={{ fontWeight: 700, fontSize: '0.96rem', color: '#0f172a' }}>
                        {app.opportunityTitle || app.title}
                      </div>
                      <div style={{ fontSize: '0.82rem', color: '#475569' }}>
                        {app.companyName || 'Campus'}
                      </div>
                      <div style={{ fontSize: '0.74rem', color: '#64748b' }}>
                        {external ? 'External' : 'Internal'} · {formatDate(app.appliedAt)}
                      </div>
                    </div>
                  </div>
                  <div style={{ display: 'flex', alignItems: 'center', gap: '0.5rem', flexShrink: 0 }}>
                    <span
                      style={{
                        fontSize: '0.74rem',
                        fontWeight: 700,
                        padding: '0.2rem 0.65rem',
                        borderRadius: '999px',
                        background: external ? '#dcfce7' : '#ede9fe',
                        color: external ? '#15803d' : '#5b21b6',
                      }}
                    >
                      ● {external ? 'Self-confirmed' : (app.status || 'Submitted')}
                    </span>
                    <ChevronRight size={16} color="#6d28d9" />
                  </div>
                </button>
              )
            })}
          </div>
        )}
      </section>

      {/* Application details + timeline */}
      {selected && (
        <section style={{ background: '#ffffff', border: '1px solid #e2e8f0', borderRadius: '1rem', padding: '1.25rem 1.4rem', display: 'grid', gap: '1rem' }}>
          <div style={{ fontSize: '0.78rem', fontWeight: 700, color: '#6d28d9' }}>Application details</div>
          <div style={{ display: 'flex', alignItems: 'center', gap: '0.9rem' }}>
            <div style={{ width: '3rem', height: '3rem', borderRadius: '0.75rem', display: 'grid', placeItems: 'center', fontWeight: 800, background: isExternalApplication(selected) ? '#dcfce7' : '#ede9fe', color: isExternalApplication(selected) ? '#15803d' : '#5b21b6' }}>
              {initialsFor(selected.companyName)}
            </div>
            <div>
              <h2 style={{ margin: 0, fontSize: '1.25rem', color: '#0f172a' }}>
                {selected.opportunityTitle || selected.title}
              </h2>
              <div style={{ fontSize: '0.88rem', color: '#64748b' }}>
                {selected.companyName || 'Campus'}
              </div>
            </div>
          </div>

          <div style={{ display: 'flex', flexWrap: 'wrap', gap: '0.45rem' }}>
            <span style={{ fontSize: '0.75rem', fontWeight: 700, padding: '0.2rem 0.65rem', borderRadius: '999px', background: '#ede9fe', color: '#5b21b6' }}>
              ● {isExternalApplication(selected) ? 'Self-confirmed' : (selected.status || 'Submitted')}
            </span>
            <span style={{ fontSize: '0.75rem', fontWeight: 600, padding: '0.2rem 0.65rem', borderRadius: '999px', border: '1px solid #e2e8f0', color: '#475569' }}>
              {isExternalApplication(selected) ? 'External application' : 'Internal application'}
            </span>
          </div>

          <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: '0.85rem', paddingTop: '0.75rem', borderTop: '1px solid #f1f5f9' }}>
            <div>
              <div style={{ fontSize: '0.76rem', color: '#64748b' }}>Submitted on</div>
              <strong style={{ fontSize: '0.92rem', color: '#0f172a' }}>{formatDate(selected.appliedAt)}</strong>
            </div>
            <div>
              <div style={{ fontSize: '0.76rem', color: '#64748b' }}>Source</div>
              <strong style={{ fontSize: '0.92rem', color: '#0f172a' }}>
                {selected.sourceName || 'Campus admin'}
              </strong>
            </div>
          </div>

          <div style={{ display: 'grid', gap: '0.65rem', paddingTop: '0.75rem', borderTop: '1px solid #f1f5f9' }}>
            <strong style={{ fontSize: '0.96rem', color: '#0f172a' }}>Application timeline</strong>
            <div style={{ display: 'flex', alignItems: 'flex-start', gap: '0.65rem' }}>
              <span style={{ width: '1.9rem', height: '1.9rem', borderRadius: '999px', background: '#dcfce7', color: '#15803d', display: 'grid', placeItems: 'center', flexShrink: 0 }}>
                <CheckCircle2 size={15} />
              </span>
              <div>
                <div style={{ fontWeight: 700, fontSize: '0.88rem', color: '#0f172a' }}>Application submitted</div>
                <div style={{ fontSize: '0.78rem', color: '#64748b' }}>{formatDate(selected.appliedAt)}</div>
              </div>
            </div>
            <div style={{ display: 'flex', alignItems: 'flex-start', gap: '0.65rem' }}>
              <span style={{ width: '1.9rem', height: '1.9rem', borderRadius: '999px', background: '#ede9fe', color: '#6d28d9', display: 'grid', placeItems: 'center', flexShrink: 0 }}>
                <Clock3 size={15} />
              </span>
              <div>
                <div style={{ fontWeight: 700, fontSize: '0.88rem', color: '#0f172a' }}>
                  {selected.remarks ? `Update: ${selected.remarks}` : 'Awaiting an update'}
                </div>
                <div style={{ fontSize: '0.78rem', color: '#64748b' }}>
                  {selected.remarks ? 'Status updated by reviewer.' : 'No review or decision is recorded yet.'}
                </div>
              </div>
            </div>
          </div>
        </section>
      )}
    </div>
  )
}
