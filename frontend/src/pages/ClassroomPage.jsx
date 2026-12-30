import { useCallback, useEffect, useState } from 'react'
import { AlertCircle, BookOpenCheck, CheckCircle2, Clock3, Paperclip, Plus, Send, X } from 'lucide-react'
import { useAuth } from '../context/AuthContext.jsx'
import { getApiErrorMessage } from '../services/authErrors.js'
import {
  createAssignment,
  gradeSubmission,
  listAssignments,
  listSubmissions,
  submitAssignment,
} from '../services/classroom.js'

export default function ClassroomPage() {
  const { user } = useAuth()
  const canPost = user.role === 'FACULTY' || user.role === 'ADMIN'
  const [assignments, setAssignments] = useState([])
  const [error, setError] = useState('')
  const [showForm, setShowForm] = useState(false)
  const [form, setForm] = useState({ subject: '', title: '', description: '', dueDate: '', maxMarks: 100 })
  const [submitTarget, setSubmitTarget] = useState(null)
  const [answerText, setAnswerText] = useState('')
  const [fileData, setFileData] = useState(null)
  const [viewSubsFor, setViewSubsFor] = useState(null)
  const [submissions, setSubmissions] = useState([])
  const [gradeDraft, setGradeDraft] = useState({})

  const refresh = useCallback(async () => {
    try {
      setAssignments(await listAssignments())
    } catch (err) {
      setError(getApiErrorMessage(err, 'Could not load classroom assignments.'))
    }
  }, [])

  useEffect(() => {
    refresh()
  }, [refresh])

  function handleFile(event) {
    const file = event.target.files?.[0]
    if (!file) return
    const reader = new FileReader()
    reader.onload = () => {
      if (typeof reader.result === 'string') {
        const comma = reader.result.indexOf(',')
        setFileData({
          fileName: file.name,
          fileMime: file.type || 'application/octet-stream',
          fileBase64: comma >= 0 ? reader.result.slice(comma + 1) : reader.result,
        })
      }
    }
    reader.readAsDataURL(file)
  }

  async function handleCreate(event) {
    event.preventDefault()
    setError('')
    try {
      await createAssignment({
        ...form,
        dueDate: form.dueDate || null,
        maxMarks: Number(form.maxMarks) || 100,
      })
      setShowForm(false)
      setForm({ subject: '', title: '', description: '', dueDate: '', maxMarks: 100 })
      await refresh()
    } catch (err) {
      setError(getApiErrorMessage(err, 'Could not post assignment.'))
    }
  }

  async function handleSubmitWork(event) {
    event.preventDefault()
    if (!submitTarget) return
    setError('')
    try {
      await submitAssignment(submitTarget.assignmentId, {
        answerText,
        ...(fileData || {}),
      })
      setSubmitTarget(null)
      setAnswerText('')
      setFileData(null)
      await refresh()
    } catch (err) {
      setError(getApiErrorMessage(err, 'Could not submit work.'))
    }
  }

  async function openSubmissions(assignment) {
    setViewSubsFor(assignment)
    try {
      setSubmissions(await listSubmissions(assignment.assignmentId))
    } catch (err) {
      setError(getApiErrorMessage(err, 'Could not load submissions.'))
    }
  }

  async function handleGrade(submissionId) {
    const draft = gradeDraft[submissionId] || {}
    try {
      await gradeSubmission(submissionId, { marks: draft.marks ?? 0, feedback: draft.feedback ?? '' })
      if (viewSubsFor) setSubmissions(await listSubmissions(viewSubsFor.assignmentId))
      await refresh()
    } catch (err) {
      setError(getApiErrorMessage(err, 'Could not save grade.'))
    }
  }

  return (
    <div className="dashboard-page">
      <header className="dashboard-page-heading">
        <div>
          <span className="dashboard-overline">{user.role} WORKSPACE · GOOGLE CLASSROOM STYLE</span>
          <h1 style={{ display: 'flex', alignItems: 'center', gap: '0.5rem' }}>
            <BookOpenCheck size={26} color="#0f766e" />
            Classroom
          </h1>
          <p>
            {canPost
              ? 'Post assignments, collect student submissions, and grade work in one place.'
              : 'View posted coursework, submit assignments with files, and check your grades.'}
          </p>
        </div>
        {canPost && (
          <button
            className="faculty-button faculty-button--primary"
            onClick={() => setShowForm((v) => !v)}
            type="button"
          >
            {showForm ? <X size={16} /> : <Plus size={16} />}
            {showForm ? 'Close' : 'Post assignment'}
          </button>
        )}
      </header>

      {error && (
        <p className="faculty-directory-error" role="alert">
          <AlertCircle size={17} />
          {error}
        </p>
      )}

      {canPost && showForm && (
        <form
          onSubmit={handleCreate}
          style={{
            background: '#ffffff',
            border: '1px solid #cbd5e1',
            borderRadius: '1rem',
            padding: '1.25rem',
            display: 'grid',
            gap: '0.85rem',
            marginBottom: '1.25rem',
          }}
        >
          <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(200px, 1fr))', gap: '0.85rem' }}>
            <input required placeholder="Subject (e.g. DBMS)" value={form.subject} onChange={(e) => setForm((p) => ({ ...p, subject: e.target.value }))} style={{ border: '1px solid #cbd5e1', borderRadius: '0.6rem', padding: '0.55rem 0.75rem' }} />
            <input required placeholder="Assignment title" value={form.title} onChange={(e) => setForm((p) => ({ ...p, title: e.target.value }))} style={{ border: '1px solid #cbd5e1', borderRadius: '0.6rem', padding: '0.55rem 0.75rem' }} />
            <input type="date" value={form.dueDate} onChange={(e) => setForm((p) => ({ ...p, dueDate: e.target.value }))} style={{ border: '1px solid #cbd5e1', borderRadius: '0.6rem', padding: '0.55rem 0.75rem' }} />
            <input type="number" min="1" max="1000" placeholder="Max marks" value={form.maxMarks} onChange={(e) => setForm((p) => ({ ...p, maxMarks: e.target.value }))} style={{ border: '1px solid #cbd5e1', borderRadius: '0.6rem', padding: '0.55rem 0.75rem' }} />
          </div>
          <textarea rows={3} placeholder="Instructions for students..." value={form.description} onChange={(e) => setForm((p) => ({ ...p, description: e.target.value }))} style={{ border: '1px solid #cbd5e1', borderRadius: '0.6rem', padding: '0.6rem 0.75rem' }} />
          <div>
            <button className="faculty-button faculty-button--primary" type="submit">
              <Send size={15} /> Publish Assignment
            </button>
          </div>
        </form>
      )}

      <div style={{ display: 'grid', gap: '0.9rem' }}>
        {assignments.length === 0 ? (
          <div className="faculty-directory-state faculty-directory-empty">
            <BookOpenCheck size={28} />
            <h2>No assignments yet</h2>
            <p>{canPost ? 'Click "Post assignment" to share work with students.' : 'Posted coursework from your teachers will appear here.'}</p>
          </div>
        ) : (
          assignments.map((item) => (
            <article
              key={item.assignmentId}
              style={{
                background: '#ffffff',
                border: '1px solid #e2e8f0',
                borderLeft: '5px solid #0f766e',
                borderRadius: '0.9rem',
                padding: '1.1rem 1.25rem',
                display: 'grid',
                gap: '0.5rem',
                boxShadow: '0 4px 14px rgba(15, 23, 42, 0.04)',
              }}
            >
              <div style={{ display: 'flex', flexWrap: 'wrap', justifyContent: 'space-between', alignItems: 'center', gap: '0.5rem' }}>
                <div>
                  <span style={{ fontSize: '0.72rem', fontWeight: 700, color: '#0f766e', textTransform: 'uppercase', letterSpacing: '0.04em' }}>
                    {item.subject} · {item.facultyName}
                  </span>
                  <h2 style={{ margin: '0.15rem 0 0', fontSize: '1.08rem' }}>{item.title}</h2>
                </div>
                <span style={{ fontSize: '0.75rem', fontWeight: 700, padding: '0.22rem 0.65rem', borderRadius: '999px', background: item.myStatus === 'GRADED' ? '#dcfce7' : item.myStatus === 'SUBMITTED' ? '#dbeafe' : '#fef3c7', color: item.myStatus === 'GRADED' ? '#15803d' : item.myStatus === 'SUBMITTED' ? '#1d4ed8' : '#b45309' }}>
                  {item.myStatus === 'GRADED' ? `Graded: ${item.myMarks}/${item.maxMarks}` : item.myStatus}
                </span>
              </div>
              {item.description && <p style={{ margin: 0, color: '#334155', fontSize: '0.9rem' }}>{item.description}</p>}
              <div style={{ display: 'flex', flexWrap: 'wrap', alignItems: 'center', justifyContent: 'space-between', gap: '0.5rem', fontSize: '0.8rem', color: '#64748b' }}>
                <span style={{ display: 'inline-flex', alignItems: 'center', gap: '0.3rem' }}>
                  <Clock3 size={14} /> {item.dueDate ? `Due ${item.dueDate}` : 'No due date'} · {item.maxMarks} marks
                </span>
                {canPost ? (
                  <button className="faculty-button faculty-button--secondary" type="button" onClick={() => openSubmissions(item)}>
                    View submissions ({item.submissionCount})
                  </button>
                ) : (
                  <button className="faculty-button faculty-button--primary" type="button" onClick={() => { setSubmitTarget(item); setAnswerText(''); setFileData(null) }}>
                    <CheckCircle2 size={15} /> {item.myStatus === 'PENDING' ? 'Submit work' : 'Update submission'}
                  </button>
                )}
              </div>
              {item.myFeedback && (
                <p style={{ margin: 0, fontSize: '0.84rem', background: '#f0fdf4', padding: '0.45rem 0.7rem', borderRadius: '0.5rem', color: '#166534' }}>
                  <strong>Teacher feedback:</strong> {item.myFeedback}
                </p>
              )}
            </article>
          ))
        )}
      </div>

      {submitTarget && (
        <form onSubmit={handleSubmitWork} style={{ marginTop: '1.25rem', background: '#f8fafc', border: '1px solid #93c5fd', borderRadius: '1rem', padding: '1.15rem', display: 'grid', gap: '0.7rem' }}>
          <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center' }}>
            <strong>Submit work: {submitTarget.title}</strong>
            <button type="button" className="faculty-directory-retry" onClick={() => setSubmitTarget(null)}>Close</button>
          </div>
          <textarea rows={3} placeholder="Write your answer or notes..." value={answerText} onChange={(e) => setAnswerText(e.target.value)} style={{ border: '1px solid #cbd5e1', borderRadius: '0.6rem', padding: '0.6rem' }} />
          <div style={{ display: 'flex', alignItems: 'center', gap: '0.75rem' }}>
            <label className="faculty-button faculty-button--secondary" style={{ cursor: 'pointer', display: 'inline-flex', alignItems: 'center', gap: '0.35rem' }}>
              <Paperclip size={15} /> Attach file
              <input type="file" onChange={handleFile} hidden />
            </label>
            {fileData && <span style={{ fontSize: '0.8rem', color: '#334155' }}>{fileData.fileName}</span>}
          </div>
          <div>
            <button className="faculty-button faculty-button--primary" type="submit">Turn in assignment</button>
          </div>
        </form>
      )}

      {viewSubsFor && (
        <section style={{ marginTop: '1.25rem', background: '#f8fafc', border: '1px solid #cbd5e1', borderRadius: '1rem', padding: '1.15rem', display: 'grid', gap: '0.75rem' }}>
          <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center' }}>
            <strong>Submissions for: {viewSubsFor.title}</strong>
            <button type="button" className="faculty-directory-retry" onClick={() => setViewSubsFor(null)}>Close</button>
          </div>
          {submissions.length === 0 ? (
            <p style={{ margin: 0, color: '#64748b', fontSize: '0.86rem' }}>No student submissions yet.</p>
          ) : (
            submissions.map((sub) => (
              <div key={sub.submissionId} style={{ background: '#fff', border: '1px solid #e2e8f0', borderRadius: '0.7rem', padding: '0.8rem', display: 'grid', gap: '0.4rem' }}>
                <strong>{sub.studentName}</strong>
                {sub.answerText && <p style={{ margin: 0, fontSize: '0.86rem' }}>{sub.answerText}</p>}
                {sub.fileName && sub.fileBase64 && (
                  <a href={`data:${sub.fileMime || 'application/octet-stream'};base64,${sub.fileBase64}`} download={sub.fileName} style={{ fontSize: '0.8rem', color: '#0f766e', fontWeight: 600 }}>
                    📎 {sub.fileName}
                  </a>
                )}
                <div style={{ display: 'flex', flexWrap: 'wrap', gap: '0.5rem', alignItems: 'center' }}>
                  <input type="number" min="0" max={viewSubsFor.maxMarks} placeholder={`Marks / ${viewSubsFor.maxMarks}`} value={gradeDraft[sub.submissionId]?.marks ?? sub.marks ?? ''} onChange={(e) => setGradeDraft((p) => ({ ...p, [sub.submissionId]: { ...p[sub.submissionId], marks: e.target.value } }))} style={{ width: '120px', border: '1px solid #cbd5e1', borderRadius: '0.5rem', padding: '0.35rem 0.5rem' }} />
                  <input type="text" placeholder="Feedback..." value={gradeDraft[sub.submissionId]?.feedback ?? sub.feedback ?? ''} onChange={(e) => setGradeDraft((p) => ({ ...p, [sub.submissionId]: { ...p[sub.submissionId], feedback: e.target.value } }))} style={{ flex: 1, minWidth: '160px', border: '1px solid #cbd5e1', borderRadius: '0.5rem', padding: '0.35rem 0.5rem' }} />
                  <button type="button" className="faculty-button faculty-button--primary" onClick={() => handleGrade(sub.submissionId)}>Save grade</button>
                </div>
              </div>
            ))
          )}
        </section>
      )}
    </div>
  )
}
