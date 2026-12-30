import { useState } from 'react'
import { Link } from 'react-router-dom'
import {
  AlertCircle,
  CheckCircle2,
  ExternalLink,
  FileUp,
  LoaderCircle,
  Sparkles,
  Target,
} from 'lucide-react'
import { getApiErrorMessage } from '../services/authErrors.js'
import { analyzePlacementProfile } from '../services/placement.js'

const ELIGIBILITY_META = {
  ELIGIBLE: { label: 'Eligible', bg: '#ecfdf5', color: '#059669', border: '#a7f3d0' },
  CHECK_CRITERIA: { label: 'Check criteria', bg: '#fffbeb', color: '#d97706', border: '#fde68a' },
  NOT_ELIGIBLE: { label: 'Not eligible', bg: '#fef2f2', color: '#dc2626', border: '#fecaca' },
}

export default function PlacementPortalPage() {
  const [cgpa, setCgpa] = useState('')
  const [skills, setSkills] = useState('')
  const [resumeText, setResumeText] = useState('')
  const [fileName, setFileName] = useState('')
  const [filePayload, setFilePayload] = useState(null)
  const [busy, setBusy] = useState(false)
  const [error, setError] = useState('')
  const [result, setResult] = useState(null)

  function handleFileUpload(event) {
    const file = event.target.files?.[0]
    if (!file) return
    setFileName(file.name)
    const isTextLike =
      file.type.startsWith('text/') ||
      /\.(txt|md|csv|json|rtf)$/i.test(file.name)
    if (isTextLike) {
      setFilePayload(null)
      const reader = new FileReader()
      reader.onload = () => {
        if (typeof reader.result === 'string') {
          setResumeText(reader.result.slice(0, 10000))
        }
      }
      reader.readAsText(file)
      return
    }
    const reader = new FileReader()
    reader.onload = () => {
      if (typeof reader.result === 'string') {
        const commaIndex = reader.result.indexOf(',')
        const base64 = commaIndex >= 0 ? reader.result.slice(commaIndex + 1) : reader.result
        setFilePayload({
          fileBase64: base64,
          fileMimeType: file.type || 'application/pdf',
          fileName: file.name,
        })
      }
    }
    reader.readAsDataURL(file)
  }

  async function handleAnalyze(event) {
    event.preventDefault()
    setError('')
    setBusy(true)
    try {
      const data = await analyzePlacementProfile({
        resumeText,
        skills,
        cgpa,
        ...(filePayload || {}),
      })
      setResult(data)
    } catch (err) {
      setError(getApiErrorMessage(err, 'Could not analyze your placement profile right now.'))
    } finally {
      setBusy(false)
    }
  }

  return (
    <div className="dashboard-page">
      <header
        style={{
          background: 'linear-gradient(125deg, #1e1145 0%, #3b1d7a 58%, #5b21b6 100%)',
          borderRadius: '1.25rem',
          padding: '2rem 2.25rem',
          color: '#ffffff',
          display: 'grid',
          gap: '0.55rem',
          marginBottom: '1.15rem',
          boxShadow: '0 14px 36px rgba(46, 16, 101, 0.24)',
        }}
      >
        <span
          style={{
            justifySelf: 'start',
            fontSize: '0.76rem',
            fontWeight: 600,
            padding: '0.25rem 0.75rem',
            borderRadius: '999px',
            background: 'rgba(255,255,255,0.14)',
            border: '1px solid rgba(255,255,255,0.22)',
          }}
        >
          ✦ Career intelligence
        </span>
        <h1 style={{ margin: 0, display: 'flex', alignItems: 'center', gap: '0.55rem', color: '#ffffff', fontSize: 'clamp(1.8rem, 3.2vw, 2.4rem)' }}>
          <Target size={26} color="#d9f99d" />
          Smart Placement Portal
        </h1>
        <p style={{ margin: 0, color: 'rgba(255,255,255,0.86)', maxWidth: '560px', fontSize: '0.94rem' }}>
          Analyze your resume, check CGPA &amp; skill eligibility, and get AI-powered job recommendations.
        </p>
        <Link
          to="/student/opportunities"
          style={{
            justifySelf: 'start',
            marginTop: '0.25rem',
            display: 'inline-flex',
            alignItems: 'center',
            gap: '0.35rem',
            padding: '0.5rem 1rem',
            borderRadius: '0.6rem',
            background: '#d9f99d',
            color: '#1e1b4b',
            fontWeight: 700,
            fontSize: '0.84rem',
            textDecoration: 'none',
          }}
        >
          ← Back to Opportunities
        </Link>
      </header>

      <form
        onSubmit={handleAnalyze}
        style={{
          background: '#ffffff',
          border: '1px solid #ddd6fe',
          borderRadius: '1rem',
          padding: '1.35rem',
          boxShadow: '0 8px 24px rgba(91, 33, 182, 0.06)',
          display: 'grid',
          gap: '1rem',
          marginBottom: '1.25rem',
        }}
      >
        <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(220px, 1fr))', gap: '1rem' }}>
          <label style={{ display: 'grid', gap: '0.35rem', fontWeight: 600, fontSize: '0.88rem' }}>
            Current CGPA (0–10)
            <input
              type="number"
              step="0.01"
              min="0"
              max="10"
              placeholder="e.g. 8.5"
              value={cgpa}
              onChange={(e) => setCgpa(e.target.value)}
              style={{ border: '1px solid #cbd5e1', borderRadius: '0.6rem', padding: '0.55rem 0.75rem' }}
            />
          </label>

          <label style={{ display: 'grid', gap: '0.35rem', fontWeight: 600, fontSize: '0.88rem' }}>
            Skills (comma-separated)
            <input
              type="text"
              placeholder="Java, Spring Boot, React, SQL"
              value={skills}
              onChange={(e) => setSkills(e.target.value)}
              style={{ border: '1px solid #cbd5e1', borderRadius: '0.6rem', padding: '0.55rem 0.75rem' }}
            />
          </label>
        </div>

        <label style={{ display: 'grid', gap: '0.35rem', fontWeight: 600, fontSize: '0.88rem' }}>
          Resume (upload any file or paste text)
          <div style={{ display: 'flex', alignItems: 'center', gap: '0.75rem', marginBottom: '0.25rem' }}>
            <label
              style={{
                cursor: 'pointer',
                display: 'inline-flex',
                alignItems: 'center',
                gap: '0.4rem',
                padding: '0.5rem 0.95rem',
                borderRadius: '0.65rem',
                border: '1px solid #ddd6fe',
                background: '#f5f3ff',
                color: '#5b21b6',
                fontWeight: 600,
                fontSize: '0.86rem',
              }}
            >
              <FileUp size={15} />
              Upload resume file
              <input type="file" onChange={handleFileUpload} hidden />
            </label>
            {fileName && <span style={{ fontSize: '0.8rem', color: '#475569' }}>{fileName}</span>}
          </div>
          <textarea
            rows={5}
            placeholder="Paste your resume summary, projects, and technical skills here..."
            value={resumeText}
            onChange={(e) => setResumeText(e.target.value)}
            style={{ border: '1px solid #cbd5e1', borderRadius: '0.6rem', padding: '0.65rem 0.8rem', fontFamily: 'inherit' }}
          />
        </label>

        <div>
          <button
            disabled={busy}
            type="submit"
            style={{
              display: 'inline-flex',
              alignItems: 'center',
              gap: '0.45rem',
              padding: '0.65rem 1.25rem',
              borderRadius: '0.65rem',
              border: 'none',
              background: '#6d28d9',
              color: '#ffffff',
              fontWeight: 700,
              fontSize: '0.9rem',
              cursor: busy ? 'not-allowed' : 'pointer',
              opacity: busy ? 0.7 : 1,
            }}
          >
            {busy ? <LoaderCircle className="spinner" size={16} /> : <Sparkles size={16} />}
            {busy ? 'Analyzing...' : 'Analyze & Match Jobs'}
          </button>
        </div>
      </form>

      {error && (
        <p className="faculty-directory-error" role="alert">
          <AlertCircle size={17} />
          {error}
        </p>
      )}

      {result && (
        <div style={{ display: 'grid', gap: '1.25rem' }}>
          <section
            style={{
              background: 'linear-gradient(135deg, #eff6ff 0%, #f8fafc 100%)',
              border: '1px solid #bfdbfe',
              borderRadius: '1rem',
              padding: '1.15rem 1.35rem',
            }}
          >
            <div style={{ display: 'flex', alignItems: 'center', gap: '0.5rem', marginBottom: '0.5rem' }}>
              <Sparkles size={18} color="#2563eb" />
              <strong style={{ color: '#1e3a8a' }}>
                AI Career Feedback {result.feedbackMode === 'gemini' ? '(Gemini)' : '(Smart Summary)'}
              </strong>
            </div>
            <div style={{ display: 'grid', gap: '0.35rem', color: '#0f172a', lineHeight: 1.55, fontSize: '0.92rem' }}>
              {result.aiFeedback
                .split('\n')
                .map((line) => line.trim())
                .filter(Boolean)
                .map((line, index) => {
                  const clean = line.replace(/^[-*]\s+/, '').replace(/\*\*(.*?)\*\*/g, '$1').replace(/\*(.*?)\*/g, '$1')
                  const colonIdx = clean.indexOf(':')
                  return (
                    <p key={index} style={{ margin: 0 }}>
                      {colonIdx > 0 && colonIdx < 32 ? (
                        <>
                          <strong>{clean.slice(0, colonIdx + 1)}</strong>
                          {clean.slice(colonIdx + 1)}
                        </>
                      ) : (
                        clean
                      )}
                    </p>
                  )
                })}
            </div>
            {result.detectedSkills.length > 0 && (
              <div style={{ display: 'flex', flexWrap: 'wrap', gap: '0.4rem', marginTop: '0.75rem' }}>
                {result.detectedSkills.map((skill) => (
                  <span
                    key={skill}
                    style={{
                      fontSize: '0.75rem',
                      fontWeight: 600,
                      padding: '0.2rem 0.55rem',
                      borderRadius: '999px',
                      background: '#dbeafe',
                      color: '#1d4ed8',
                    }}
                  >
                    {skill}
                  </span>
                ))}
              </div>
            )}
          </section>

          <section style={{ display: 'grid', gap: '0.85rem' }}>
            <h2 style={{ margin: 0, fontSize: '1.1rem' }}>
              Recommended Opportunities ({result.recommendations.length})
            </h2>
            {result.recommendations.map((job) => {
              const meta = ELIGIBILITY_META[job.eligibilityStatus] ?? ELIGIBILITY_META.CHECK_CRITERIA
              return (
                <article
                  key={job.opportunityId}
                  style={{
                    background: '#ffffff',
                    border: '1px solid #e2e8f0',
                    borderRadius: '0.9rem',
                    padding: '1rem 1.2rem',
                    display: 'grid',
                    gap: '0.55rem',
                  }}
                >
                  <div style={{ display: 'flex', flexWrap: 'wrap', alignItems: 'center', justifyContent: 'space-between', gap: '0.5rem' }}>
                    <div>
                      <h3 style={{ margin: 0, fontSize: '1rem' }}>{job.title}</h3>
                      <span style={{ fontSize: '0.82rem', color: '#64748b' }}>
                        {job.companyName} · {job.location} · {job.workMode}
                      </span>
                    </div>
                    <div style={{ display: 'flex', alignItems: 'center', gap: '0.5rem' }}>
                      <span
                        style={{
                          fontSize: '0.75rem',
                          fontWeight: 700,
                          padding: '0.2rem 0.6rem',
                          borderRadius: '999px',
                          background: meta.bg,
                          color: meta.color,
                          border: `1px solid ${meta.border}`,
                        }}
                      >
                        <CheckCircle2 size={12} style={{ verticalAlign: '-2px', marginRight: '3px' }} />
                        {meta.label}
                      </span>
                      <span style={{ fontWeight: 700, color: '#1d4ed8', fontSize: '0.95rem' }}>
                        {job.matchScore}% match
                      </span>
                    </div>
                  </div>

                  <div style={{ height: '6px', background: '#e2e8f0', borderRadius: '999px', overflow: 'hidden' }}>
                    <div
                      style={{
                        height: '100%',
                        width: `${Math.min(100, Math.max(4, job.matchScore))}%`,
                        background: job.matchScore >= 70 ? '#059669' : job.matchScore >= 40 ? '#2563eb' : '#d97706',
                      }}
                    />
                  </div>

                  <div style={{ display: 'flex', flexWrap: 'wrap', gap: '0.4rem' }}>
                    {job.matchedSkills.map((s) => (
                      <span key={`m-${s}`} style={{ fontSize: '0.72rem', fontWeight: 600, padding: '0.15rem 0.5rem', borderRadius: '999px', background: '#ecfdf5', color: '#059669' }}>
                        ✓ {s}
                      </span>
                    ))}
                    {job.missingSkills.map((s) => (
                      <span key={`x-${s}`} style={{ fontSize: '0.72rem', fontWeight: 600, padding: '0.15rem 0.5rem', borderRadius: '999px', background: '#fffbeb', color: '#b45309' }}>
                        + {s}
                      </span>
                    ))}
                  </div>

                  <div>
                    <Link to="/student/opportunities" style={{ fontSize: '0.82rem', fontWeight: 600, color: '#2563eb', textDecoration: 'none', display: 'inline-flex', alignItems: 'center', gap: '0.25rem' }}>
                      View in Opportunities <ExternalLink size={12} />
                    </Link>
                  </div>
                </article>
              )
            })}
          </section>
        </div>
      )}
    </div>
  )
}
