import { useState } from 'react'
import { Link } from 'react-router-dom'
import { AlertCircle, Bot, ExternalLink, LoaderCircle, Send, Sparkles, UserRound } from 'lucide-react'
import { useAuth } from '../context/AuthContext.jsx'
import { askCampusAssistant } from '../services/assistant.js'
import { getApiErrorMessage } from '../services/authErrors.js'

const QUICK_PROMPTS = {
  en: [
    'How do I reschedule or cancel a meeting?',
    'Find faculty cabin locations',
    'Show latest campus announcements',
    'What internships are currently open?',
  ],
  te: [
    'మీటింగ్ ఎలా మార్చాలి లేదా రద్దు చేయాలి?',
    'ఫ్యాకల్టీ క్యాబిన్ వివరాలు చూపించు',
    'తాజా ప్రకటనలు ఏవి?',
    'ప్రస్తుతం ఉన్న ఇంటర్న్‌షిప్‌లు ఏవి?',
  ],
}

export default function CampusAssistantPage() {
  const { user } = useAuth()
  const [language, setLanguage] = useState('en')
  const [input, setInput] = useState('')
  const [busy, setBusy] = useState(false)
  const [error, setError] = useState('')
  const [messages, setMessages] = useState(() => [
    {
      id: 'welcome',
      role: 'assistant',
      text: 'Hi! I am the CampusConnect AI Assistant. Ask me about faculty, cabins, appointments, announcements, opportunities, or academic procedures in English or Telugu — every answer includes clickable source references.',
      sources: [],
    },
  ])

  async function sendQuestion(text) {
    const trimmed = text.trim()
    if (!trimmed || busy) return
    setError('')
    setInput('')
    setBusy(true)
    const userMsg = { id: `u-${Date.now()}`, role: 'user', text: trimmed, sources: [] }
    setMessages((prev) => [...prev, userMsg])
    try {
      const response = await askCampusAssistant({ question: trimmed, language })
      setMessages((prev) => [
        ...prev,
        {
          id: `a-${Date.now()}`,
          role: 'assistant',
          text: response.answer,
          sources: response.sources,
        },
      ])
    } catch (err) {
      setError(getApiErrorMessage(err, 'The assistant could not answer right now.'))
    } finally {
      setBusy(false)
    }
  }

  function handleSubmit(event) {
    event.preventDefault()
    sendQuestion(input)
  }

  return (
    <div className="dashboard-page">
      <header className="dashboard-page-heading">
        <div>
          <span className="dashboard-overline">{user.role} WORKSPACE · RAG ASSISTANT</span>
          <h1 style={{ display: 'flex', alignItems: 'center', gap: '0.5rem' }}>
            <Sparkles size={26} color="#2563eb" />
            AI Campus Assistant
          </h1>
          <p>
            Grounded answers with source citations, scoped to your {user.role.toLowerCase()} permissions.
          </p>
        </div>

        <div style={{ display: 'flex', gap: '0.4rem' }} role="group" aria-label="Language">
          <button
            className={`faculty-button ${language === 'en' ? 'faculty-button--primary' : 'faculty-button--secondary'}`}
            onClick={() => setLanguage('en')}
            type="button"
          >
            English
          </button>
          <button
            className={`faculty-button ${language === 'te' ? 'faculty-button--primary' : 'faculty-button--secondary'}`}
            onClick={() => setLanguage('te')}
            type="button"
          >
            తెలుగు
          </button>
        </div>
      </header>

      <div style={{ display: 'flex', flexWrap: 'wrap', gap: '0.5rem', marginBottom: '1rem' }}>
        {QUICK_PROMPTS[language].map((prompt) => (
          <button
            key={prompt}
            type="button"
            disabled={busy}
            onClick={() => sendQuestion(prompt)}
            style={{
              background: '#eff6ff',
              color: '#1d4ed8',
              border: '1px solid #bfdbfe',
              borderRadius: '999px',
              padding: '0.4rem 0.85rem',
              fontSize: '0.82rem',
              fontWeight: 500,
              cursor: 'pointer',
            }}
          >
            {prompt}
          </button>
        ))}
      </div>

      {error && (
        <p className="faculty-directory-error" role="alert">
          <AlertCircle size={17} />
          {error}
        </p>
      )}

      <section
        style={{
          background: '#ffffff',
          border: '1px solid #e2e8f0',
          borderRadius: '1rem',
          padding: '1rem',
          display: 'flex',
          flexDirection: 'column',
          gap: '0.9rem',
          minHeight: '22rem',
          boxShadow: '0 6px 20px rgba(15, 23, 42, 0.05)',
        }}
      >
        <div style={{ display: 'flex', flexDirection: 'column', gap: '0.85rem', flex: 1 }}>
          {messages.map((msg) => {
            const isUser = msg.role === 'user'
            return (
              <div
                key={msg.id}
                style={{
                  display: 'flex',
                  gap: '0.65rem',
                  alignSelf: isUser ? 'flex-end' : 'flex-start',
                  maxWidth: '85%',
                  flexDirection: isUser ? 'row-reverse' : 'row',
                }}
              >
                <div
                  style={{
                    width: '2rem',
                    height: '2rem',
                    borderRadius: '999px',
                    flexShrink: 0,
                    display: 'grid',
                    placeItems: 'center',
                    background: isUser ? '#2563eb' : '#eff6ff',
                    color: isUser ? '#fff' : '#2563eb',
                  }}
                >
                  {isUser ? <UserRound size={15} /> : <Bot size={15} />}
                </div>
                <div
                  style={{
                    background: isUser ? '#2563eb' : '#f8fafc',
                    color: isUser ? '#ffffff' : '#0f172a',
                    border: isUser ? 'none' : '1px solid #e2e8f0',
                    borderRadius: '0.9rem',
                    padding: '0.7rem 0.95rem',
                    whiteSpace: 'pre-line',
                    fontSize: '0.9rem',
                    lineHeight: 1.5,
                  }}
                >
                  <div>{msg.text}</div>
                  {msg.sources?.length > 0 && (
                    <div
                      style={{
                        marginTop: '0.65rem',
                        paddingTop: '0.55rem',
                        borderTop: '1px solid #cbd5e1',
                        display: 'flex',
                        flexWrap: 'wrap',
                        gap: '0.4rem',
                      }}
                    >
                      {msg.sources.map((src, idx) => (
                        <Link
                          key={`${src.title}-${idx}`}
                          to={src.path}
                          style={{
                            display: 'inline-flex',
                            alignItems: 'center',
                            gap: '0.25rem',
                            fontSize: '0.74rem',
                            fontWeight: 600,
                            padding: '0.2rem 0.55rem',
                            borderRadius: '999px',
                            background: '#ffffff',
                            color: '#1d4ed8',
                            border: '1px solid #bfdbfe',
                            textDecoration: 'none',
                          }}
                        >
                          {src.title}
                          <ExternalLink size={11} />
                        </Link>
                      ))}
                    </div>
                  )}
                </div>
              </div>
            )
          })}
          {busy && (
            <div style={{ display: 'flex', alignItems: 'center', gap: '0.5rem', color: '#64748b', fontSize: '0.85rem' }}>
              <LoaderCircle className="spinner" size={16} />
              Searching campus sources...
            </div>
          )}
        </div>

        <form onSubmit={handleSubmit} style={{ display: 'flex', gap: '0.5rem', borderTop: '1px solid #e2e8f0', paddingTop: '0.85rem' }}>
          <input
            type="text"
            value={input}
            onChange={(e) => setInput(e.target.value)}
            placeholder={
              language === 'te'
                ? 'తెలుగు లేదా ఇంగ్లీష్‌లో మీ ప్రశ్న అడగండి...'
                : 'Ask about faculty, meetings, announcements, or procedures...'
            }
            disabled={busy}
            style={{
              flex: 1,
              border: '1px solid #cbd5e1',
              borderRadius: '0.65rem',
              padding: '0.6rem 0.85rem',
              fontSize: '0.92rem',
            }}
          />
          <button
            className="faculty-button faculty-button--primary"
            disabled={busy || !input.trim()}
            type="submit"
          >
            <Send size={16} />
            Send
          </button>
        </form>
      </section>
    </div>
  )
}
