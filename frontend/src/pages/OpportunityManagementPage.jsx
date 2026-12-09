import { useEffect, useState } from 'react'
import { AlertCircle, BriefcaseBusiness, Check, LoaderCircle, RefreshCw } from 'lucide-react'
import { useAuth } from '../context/AuthContext.jsx'
import { getApiErrorMessage } from '../services/authErrors.js'
import { listManagedDepartments } from '../services/departments.js'
import {
  createOpportunity,
  listManagedOpportunities,
  listOpportunityApplications,
  listOpportunityTypes,
  syncExternalInternships,
  updateOpportunity,
  updateOpportunityApplication,
  updateOpportunityStatus,
} from '../services/workspaceManagement.js'

const APPLICATION_STATUSES = [
  'SUBMITTED',
  'UNDER_REVIEW',
  'SHORTLISTED',
  'REJECTED',
  'SELECTED',
]

const EMPTY_FORM = {
  type: '',
  category: 'GENERAL',
  title: '',
  companyName: '',
  departmentId: '',
  description: '',
  eligibilityCriteria: '',
  location: '',
  workMode: 'ONSITE',
  remote: false,
  stipendAmount: '',
  stipendText: '',
  currency: 'INR',
  durationMonths: '',
  applicationDeadline: '',
  sourceUrl: '',
  applyUrl: '',
  skills: '',
  adminConfirmed: false,
}

function displayDateTime(value, fallback = 'No deadline') {
  if (!value) return fallback
  const date = new Date(value.endsWith('Z') ? value : `${value}Z`)
  return Number.isNaN(date.getTime())
    ? fallback
    : new Intl.DateTimeFormat(undefined, { dateStyle: 'medium', timeStyle: 'short' }).format(date)
}

function toLocalDateTimeInput(value) {
  if (!value) return ''
  return value.slice(0, 16)
}

export default function OpportunityManagementPage() {
  const { user } = useAuth()
  const isAdmin = user.role === 'ADMIN'
  const [refresh, setRefresh] = useState(0)
  const [types, setTypes] = useState([])
  const [departments, setDepartments] = useState([])
  const [opportunities, setOpportunities] = useState([])
  const [loadedRefresh, setLoadedRefresh] = useState(null)
  const [error, setError] = useState('')
  const [departmentError, setDepartmentError] = useState('')
  const [editingId, setEditingId] = useState(null)
  const [form, setForm] = useState(EMPTY_FORM)
  const [saving, setSaving] = useState(false)
  const [syncing, setSyncing] = useState(false)
  const [notice, setNotice] = useState('')
  const [selectedId, setSelectedId] = useState('')
  const [applications, setApplications] = useState([])
  const [applicationsLoadedKey, setApplicationsLoadedKey] = useState('')
  const [applicationsError, setApplicationsError] = useState('')
  const [applicationRefresh, setApplicationRefresh] = useState(0)
  const [statusDrafts, setStatusDrafts] = useState({})
  const [busyApplicationId, setBusyApplicationId] = useState(null)
  const [busyStatusId, setBusyStatusId] = useState(null)
  const loading = loadedRefresh !== refresh
  const applicationsKey = `${selectedId}:${applicationRefresh}`
  const applicationsLoading = Boolean(selectedId) && applicationsLoadedKey !== applicationsKey

  useEffect(() => {
    const controller = new AbortController()
    Promise.all([
      listOpportunityTypes(controller.signal),
      listManagedOpportunities(controller.signal),
    ])
      .then(([activeTypes, managedOpportunities]) => {
        setTypes(activeTypes)
        setOpportunities(managedOpportunities)
        setError('')
      })
      .catch((requestError) => {
        if (!controller.signal.aborted) {
          setError(getApiErrorMessage(
            requestError,
            requestError instanceof Error
              ? requestError.message
              : 'Opportunity management data could not be loaded.',
          ))
        }
      })
      .finally(() => {
        if (!controller.signal.aborted) setLoadedRefresh(refresh)
      })
    return () => controller.abort()
  }, [refresh])

  useEffect(() => {
    if (!isAdmin) return undefined
    const controller = new AbortController()
    listManagedDepartments(controller.signal)
      .then((result) => {
        if (!controller.signal.aborted) {
          setDepartments(result.filter((department) => department.active))
          setDepartmentError('')
        }
      })
      .catch((requestError) => {
        if (!controller.signal.aborted) {
          setDepartmentError(getApiErrorMessage(
            requestError,
            requestError instanceof Error
              ? requestError.message
              : 'Active departments could not be loaded.',
          ))
        }
      })
    return () => controller.abort()
  }, [isAdmin])

  useEffect(() => {
    if (!selectedId) return undefined
    const controller = new AbortController()
    listOpportunityApplications(selectedId, controller.signal)
      .then((result) => {
        if (!controller.signal.aborted) {
          setApplications(result)
          setApplicationsError('')
          setStatusDrafts(Object.fromEntries(
            result.map((application) => [application.applicationId, application.status]),
          ))
        }
      })
      .catch((requestError) => {
        if (!controller.signal.aborted) {
          setApplicationsError(getApiErrorMessage(
            requestError,
            requestError instanceof Error
              ? requestError.message
              : 'Applications could not be loaded.',
          ))
        }
      })
      .finally(() => {
        if (!controller.signal.aborted) setApplicationsLoadedKey(applicationsKey)
      })
    return () => controller.abort()
  }, [selectedId, applicationRefresh, applicationsKey])

  function startEditing(opportunity) {
    setEditingId(opportunity.opportunityId)
    setForm({
      type: opportunity.type || '',
      category: opportunity.category || 'GENERAL',
      title: opportunity.title || '',
      companyName: opportunity.companyName || '',
      departmentId: opportunity.departmentId ? String(opportunity.departmentId) : '',
      description: opportunity.description || '',
      eligibilityCriteria: opportunity.eligibilityCriteria || '',
      location: opportunity.location || '',
      workMode: opportunity.workMode || (opportunity.remote ? 'REMOTE' : 'ONSITE'),
      remote: Boolean(opportunity.remote),
      stipendAmount: opportunity.stipendAmount != null ? String(opportunity.stipendAmount) : '',
      stipendText: opportunity.stipendText || '',
      currency: opportunity.currency || 'INR',
      durationMonths: opportunity.durationMonths != null ? String(opportunity.durationMonths) : '',
      applicationDeadline: toLocalDateTimeInput(opportunity.applicationDeadline),
      sourceUrl: opportunity.sourceUrl || '',
      applyUrl: opportunity.applyUrl || '',
      skills: (opportunity.skills || []).join(', '),
      adminConfirmed: true,
    })
    setNotice('')
    setError('')
  }

  async function submitOpportunity(event) {
    event.preventDefault()
    if (isAdmin && !editingId && !form.adminConfirmed) {
      setError('Administrator confirmation is required to publish a verified opportunity.')
      return
    }
    setSaving(true)
    setError('')
    setNotice('')
    const payload = {
      type: form.type,
      category: form.category || 'GENERAL',
      title: form.title,
      companyName: form.companyName,
      departmentId: isAdmin && form.departmentId ? Number(form.departmentId) : null,
      description: form.description,
      eligibilityCriteria: form.eligibilityCriteria,
      location: form.location,
      workMode: form.workMode,
      remote: form.workMode === 'REMOTE' || form.remote,
      stipendAmount: form.stipendAmount ? Number(form.stipendAmount) : null,
      stipendText: form.stipendText.trim() || null,
      currency: form.currency,
      durationMonths: form.durationMonths ? Number(form.durationMonths) : null,
      applicationDeadline: form.applicationDeadline || null,
      sourceUrl: form.sourceUrl.trim() || null,
      applyUrl: form.applyUrl.trim() || null,
      skills: form.skills.split(',').map((skill) => skill.trim()).filter(Boolean),
      adminConfirmed: isAdmin ? Boolean(form.adminConfirmed) : true,
    }
    try {
      if (editingId) {
        const updated = await updateOpportunity(editingId, payload)
        setNotice(`“${updated.title}” was updated.`)
        setEditingId(null)
      } else {
        const created = await createOpportunity(payload)
        setNotice(`“${created.title}” was published.`)
      }
      setForm(EMPTY_FORM)
      setRefresh((current) => current + 1)
    } catch (requestError) {
      setError(getApiErrorMessage(
        requestError,
        requestError instanceof Error ? requestError.message : 'The opportunity could not be saved.',
      ))
    } finally {
      setSaving(false)
    }
  }

  async function toggleStatus(opportunity) {
    setBusyStatusId(opportunity.opportunityId)
    setError('')
    setNotice('')
    try {
      const updated = await updateOpportunityStatus(opportunity.opportunityId, !opportunity.active)
      setNotice(`“${updated.title}” is now ${updated.active ? 'active' : 'deactivated'}.`)
      setRefresh((current) => current + 1)
    } catch (requestError) {
      setError(getApiErrorMessage(requestError, 'Could not update opportunity status.'))
    } finally {
      setBusyStatusId(null)
    }
  }

  async function runSync() {
    setSyncing(true)
    setError('')
    setNotice('')
    try {
      const summary = await syncExternalInternships()
      setNotice(
        `Sync complete: ${summary.totalFetched} fetched, ${summary.accepted} India-eligible accepted, `
        + `${summary.rejected} rejected, ${summary.upserted} upserted, `
        + `${summary.ineligibleDeactivated} non-India deactivated.`,
      )
      setRefresh((current) => current + 1)
    } catch (requestError) {
      setError(getApiErrorMessage(requestError, 'External internship sync failed.'))
    } finally {
      setSyncing(false)
    }
  }

  async function saveApplicationStatus(application) {
    setBusyApplicationId(application.applicationId)
    setApplicationsError('')
    try {
      await updateOpportunityApplication(
        application.opportunityId,
        application.applicationId,
        {
          status: statusDrafts[application.applicationId] || application.status,
          remarks: application.remarks || null,
        },
      )
      setNotice('Application status was updated.')
      setApplicationRefresh((current) => current + 1)
    } catch (requestError) {
      setApplicationsError(getApiErrorMessage(
        requestError,
        requestError instanceof Error ? requestError.message : 'The application status could not be updated.',
      ))
    } finally {
      setBusyApplicationId(null)
    }
  }

  const activeDepartments = departments

  return (
    <div className="dashboard-page">
      <header className="dashboard-page-heading">
        <div>
          <span className="dashboard-overline">{user.role} WORKSPACE</span>
          <h1>Opportunity Management</h1>
          <p>Publish verified opportunities, manage deadlines, sync external providers, and review applications.</p>
        </div>
        {isAdmin && (
          <button
            className="faculty-button faculty-button--secondary"
            disabled={syncing}
            onClick={runSync}
            type="button"
          >
            {syncing ? <LoaderCircle className="spinner" size={16} /> : <RefreshCw size={16} />}
            {syncing ? 'Syncing providers…' : 'Sync Verified Internships'}
          </button>
        )}
      </header>

      {notice && <p className="workspace-success" role="status"><Check size={17} />{notice}</p>}
      {error && (
        <p className="faculty-directory-error" role="alert">
          <AlertCircle size={17} />{error}
          <button className="faculty-directory-retry" onClick={() => setRefresh((value) => value + 1)} type="button">Retry</button>
        </p>
      )}
      {departmentError && <p className="faculty-directory-error" role="alert">{departmentError}</p>}

      <section className="workspace-card">
        <h2>{editingId ? 'Edit opportunity' : 'Publish a verified opportunity'}</h2>
        <p className="workspace-muted">
          {editingId
            ? 'Update opportunity details, department eligibility, or deadlines.'
            : 'Manually added external opportunities require an official company application URL and administrator confirmation.'}
        </p>
        <form className="workspace-form opportunity-management-form" onSubmit={submitOpportunity}>
          <label>
            Opportunity type
            <select
              onChange={(event) => setForm((current) => ({ ...current, type: event.target.value }))}
              required
              value={form.type}
            >
              <option value="">Select type</option>
              {types.map((type) => <option key={type.type} value={type.type}>{type.name}</option>)}
            </select>
          </label>
          <label>
            Category
            <input
              maxLength={40}
              onChange={(event) => setForm((current) => ({ ...current, category: event.target.value }))}
              placeholder="SOFTWARE_DEVELOPMENT"
              value={form.category}
            />
          </label>
          <label>
            Title
            <input maxLength={200} onChange={(event) => setForm((current) => ({ ...current, title: event.target.value }))} required value={form.title} />
          </label>
          <label>
            Organization
            <input maxLength={200} onChange={(event) => setForm((current) => ({ ...current, companyName: event.target.value }))} required value={form.companyName} />
          </label>
          {isAdmin && (
            <label>
              Department
              <select
                disabled={Boolean(departmentError)}
                onChange={(event) => setForm((current) => ({ ...current, departmentId: event.target.value }))}
                value={form.departmentId}
              >
                <option value="">All departments</option>
                {activeDepartments.map((department) => (
                  <option key={department.departmentId} value={department.departmentId}>
                    {department.name} ({department.code})
                  </option>
                ))}
              </select>
            </label>
          )}
          <label>
            Work mode
            <select
              onChange={(event) => setForm((current) => ({
                ...current,
                workMode: event.target.value,
                remote: event.target.value === 'REMOTE',
              }))}
              value={form.workMode}
            >
              <option value="ONSITE">Onsite</option>
              <option value="HYBRID">Hybrid</option>
              <option value="REMOTE">Remote</option>
            </select>
          </label>
          <label>
            Deadline
            <input onChange={(event) => setForm((current) => ({ ...current, applicationDeadline: event.target.value }))} type="datetime-local" value={form.applicationDeadline} />
          </label>
          <label>
            Official application link {isAdmin && !editingId ? '(required for external)' : ''}
            <input
              maxLength={1024}
              onChange={(event) => setForm((current) => ({ ...current, applyUrl: event.target.value }))}
              placeholder="https://company.example/careers/..."
              type="url"
              value={form.applyUrl}
            />
          </label>
          <label>
            Original source URL (optional)
            <input
              maxLength={1024}
              onChange={(event) => setForm((current) => ({ ...current, sourceUrl: event.target.value }))}
              placeholder="https://..."
              type="url"
              value={form.sourceUrl}
            />
          </label>
          <label className="opportunity-management-form__wide">
            Description
            <textarea maxLength={10000} onChange={(event) => setForm((current) => ({ ...current, description: event.target.value }))} rows={3} value={form.description} />
          </label>
          <label className="opportunity-management-form__wide">
            Eligibility
            <textarea maxLength={10000} onChange={(event) => setForm((current) => ({ ...current, eligibilityCriteria: event.target.value }))} rows={2} value={form.eligibilityCriteria} />
          </label>
          <label>
            Skills (comma-separated)
            <input maxLength={1600} onChange={(event) => setForm((current) => ({ ...current, skills: event.target.value }))} value={form.skills} />
          </label>
          <label>
            Location
            <input maxLength={200} onChange={(event) => setForm((current) => ({ ...current, location: event.target.value }))} value={form.location} />
          </label>
          <label>
            Stipend amount
            <input min="0" onChange={(event) => setForm((current) => ({ ...current, stipendAmount: event.target.value }))} step="0.01" type="number" value={form.stipendAmount} />
          </label>
          <label>
            Duration (months)
            <input max="120" min="1" onChange={(event) => setForm((current) => ({ ...current, durationMonths: event.target.value }))} step="1" type="number" value={form.durationMonths} />
          </label>
          {isAdmin && !editingId && (
            <label className="workspace-form__checkbox opportunity-management-form__wide">
              <input
                checked={form.adminConfirmed}
                onChange={(event) => setForm((current) => ({ ...current, adminConfirmed: event.target.checked }))}
                required
                type="checkbox"
              />
              I confirm this opportunity and its application link have been verified.
            </label>
          )}
          <div className="workspace-form__actions opportunity-management-form__wide">
            <button className="faculty-button faculty-button--primary" disabled={saving || loading || types.length === 0 || Boolean(departmentError)} type="submit">
              {saving ? <LoaderCircle className="spinner" size={16} /> : <BriefcaseBusiness size={16} />}
              {editingId ? 'Save changes' : 'Publish opportunity'}
            </button>
            {editingId && (
              <button
                className="faculty-button faculty-button--secondary"
                onClick={() => {
                  setEditingId(null)
                  setForm(EMPTY_FORM)
                }}
                type="button"
              >
                Cancel edit
              </button>
            )}
          </div>
        </form>
      </section>

      <section className="workspace-list" aria-label="Managed opportunities">
        <header className="dashboard-section-heading"><h2>Managed opportunities</h2></header>
        {loading ? (
          <div className="faculty-directory-state" aria-live="polite"><LoaderCircle className="spinner" size={22} />Loading opportunities...</div>
        ) : !error && opportunities.length === 0 ? (
          <div className="faculty-directory-state faculty-directory-empty"><BriefcaseBusiness size={26} /><h2>No opportunities published</h2><p>Published opportunities will appear here.</p></div>
        ) : opportunities.map((opportunity) => (
          <article className="workspace-card" key={opportunity.opportunityId}>
            <header>
              <div>
                <span className="dashboard-overline">
                  {opportunity.type} · {opportunity.sourceName || 'Campus'} · {opportunity.externalApplication ? 'External' : 'Internal'}
                </span>
                <h2>{opportunity.title}</h2>
              </div>
              <div className="workspace-form__actions">
                <span className="workspace-card__status">
                  {!opportunity.active ? 'Deactivated' : opportunity.expired ? 'Expired' : 'Active'}
                </span>
                <button
                  className="faculty-button faculty-button--secondary"
                  onClick={() => startEditing(opportunity)}
                  type="button"
                >
                  Edit
                </button>
                <button
                  className="faculty-button faculty-button--secondary"
                  disabled={busyStatusId === opportunity.opportunityId}
                  onClick={() => toggleStatus(opportunity)}
                  type="button"
                >
                  {opportunity.active ? 'Deactivate' : 'Activate'}
                </button>
                <button
                  className="faculty-button faculty-button--secondary"
                  onClick={() => setSelectedId((current) => current === String(opportunity.opportunityId) ? '' : String(opportunity.opportunityId))}
                  type="button"
                >
                  {selectedId === String(opportunity.opportunityId) ? 'Hide applications' : 'Review applications'}
                </button>
              </div>
            </header>
            <p className="workspace-card__subheading">
              {opportunity.companyName}{opportunity.departmentName ? ` · ${opportunity.departmentName}` : ' · All departments'}
            </p>
            <p className="workspace-muted">
              Deadline: {displayDateTime(opportunity.applicationDeadline)} · Last verified: {displayDateTime(opportunity.lastVerifiedAt, 'Pending')}
            </p>
            {selectedId === String(opportunity.opportunityId) && (
              <div className="workspace-list">
                {applicationsError && (
                  <p className="faculty-directory-error" role="alert">
                    {applicationsError}
                    <button
                      className="faculty-directory-retry"
                      onClick={() => setApplicationRefresh((current) => current + 1)}
                      type="button"
                    >
                      Retry
                    </button>
                  </p>
                )}
                {applicationsLoading ? (
                  <p className="workspace-muted">Loading applications…</p>
                ) : applications.length === 0 ? (
                  <p className="workspace-muted">No applications have been submitted yet.</p>
                ) : applications.map((application) => (
                  <article className="workspace-card workspace-card--nested" key={application.applicationId}>
                    <h3>{application.studentName}</h3>
                    <p className="workspace-muted">
                      {application.applicationMode === 'EXTERNAL_CONFIRMED' ? 'External (Self-Confirmed)' : 'Internal Application'}
                      {' · '}
                      Submitted {new Intl.DateTimeFormat(undefined, { dateStyle: 'medium' }).format(new Date(application.appliedAt))}
                    </p>
                    {application.coverLetter && <p>{application.coverLetter}</p>}
                    <label>
                      Application status
                      <select
                        onChange={(event) => setStatusDrafts((current) => ({
                          ...current,
                          [application.applicationId]: event.target.value,
                        }))}
                        value={statusDrafts[application.applicationId] || application.status}
                      >
                        {APPLICATION_STATUSES.map((status) => <option key={status} value={status}>{status.replaceAll('_', ' ')}</option>)}
                      </select>
                    </label>
                    <button
                      className="faculty-button faculty-button--primary"
                      disabled={busyApplicationId === application.applicationId}
                      onClick={() => saveApplicationStatus(application)}
                      type="button"
                    >
                      {busyApplicationId === application.applicationId ? 'Saving…' : 'Save status'}
                    </button>
                  </article>
                ))}
              </div>
            )}
          </article>
        ))}
      </section>
    </div>
  )
}
