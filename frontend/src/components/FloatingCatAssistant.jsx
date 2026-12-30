import { useState } from 'react'
import { Link } from 'react-router-dom'
import { ExternalLink, LoaderCircle, Send, Sparkles, X } from 'lucide-react'
import { askCampusAssistant } from '../services/assistant.js'
import { getApiErrorMessage } from '../services/authErrors.js'

export default function FloatingCatAssistant() {
  const [open, setOpen] = useState(false)
  const [language, setLanguage] = useState('en')
  const [input, setInput] = useState('')
  const [busy, setBusy] = useState(false)
  const [error, setError] = useState('')
  const [messages, setMessages] = useState([
    {
      id: 'welcome',
      role: 'assistant',
      text: 'Meow! I am your CampusConnect AI Cat. Ask me anything in English or Telugu!',
      sources: [],
    },
  ])

  async function send(event) {
    event.preventDefault()
    const trimmed = input.trim()
    if (!trimmed || busy) return
    setInput('')
    setError('')
    setBusy(true)
    setMessages((prev) => [...prev, { id: `u-${Date.now()}`, role: 'user', text: trimmed, sources: [] }])
    try {
      const res = await askCampusAssistant({ question: trimmed, language })
      setMessages((prev) => [
        ...prev,
        { id: `a-${Date.now()}`, role: 'assistant', text: res.answer, sources: res.sources || [] },
      ])
    } catch (err) {
      setError(getApiErrorMessage(err, 'Meow! Could not reach the assistant right now.'))
    } finally {
      setBusy(false)
    }
  }

  return (
    <>
      <style>{`
        @keyframes cc-cat-walk {
          0%   { transform: translateX(0px); }
          48%  { transform: translateX(calc(-100vw + 190px)); }
          50%  { transform: translateX(calc(-100vw + 190px)); }
          98%  { transform: translateX(0px); }
          100% { transform: translateX(0px); }
        }
        @keyframes cc-cat-flip {
          0%, 48%   { transform: scaleX(1); }
          50%, 98%  { transform: scaleX(-1); }
          100%      { transform: scaleX(1); }
        }
        @keyframes cc-cat-bob {
          0%, 100% { transform: translateY(0px); }
          50% { transform: translateY(-4px); }
        }
        @keyframes cc-tail-wag {
          0%, 100% { transform: rotate(-10deg); }
          50% { transform: rotate(16deg); }
        }
        .cc-floating-cat-walker {
          position: fixed;
          right: 22px;
          bottom: 18px;
          z-index: 90;
          animation: cc-cat-walk 26s linear infinite;
        }
        .cc-floating-cat-walker:hover {
          animation-play-state: paused;
        }
        .cc-floating-cat-btn {
          background: linear-gradient(135deg, #f5f3ff 0%, #ede9fe 100%);
          border: 2px solid #a78bfa;
          border-radius: 999px;
          padding: 8px 14px;
          box-shadow: 0 12px 30px rgba(91, 33, 182, 0.28);
          cursor: pointer;
          display: flex;
          align-items: center;
          gap: 8px;
          animation: cc-cat-bob 0.7s ease-in-out infinite;
        }
        .cc-floating-cat-btn:hover {
          animation-play-state: paused;
          transform: scale(1.08);
        }
        .cc-cat-tail {
          transform-origin: 40px 28px;
          animation: cc-tail-wag 1.1s ease-in-out infinite;
        }
      `}</style>

      {/* Chat Popup Window */}
      {open && (
        <section
          aria-label="Floating AI Campus Assistant"
          style={{
            position: 'fixed',
            right: '20px',
            bottom: '84px',
            width: 'min(360px, calc(100vw - 32px))',
            height: '460px',
            background: '#ffffff',
            border: '1px solid #ddd6fe',
            borderRadius: '1.15rem',
            boxShadow: '0 22px 54px rgba(46, 16, 101, 0.28)',
            display: 'flex',
            flexDirection: 'column',
            overflow: 'hidden',
            zIndex: 95,
          }}
        >
          <header
            style={{
              background: 'linear-gradient(135deg, #4c1d95 0%, #6d28d9 100%)',
              color: '#ffffff',
              padding: '0.75rem 0.95rem',
              display: 'flex',
              alignItems: 'center',
              justifyContent: 'space-between',
              gap: '0.5rem',
            }}
          >
            <div style={{ display: 'flex', alignItems: 'center', gap: '0.45rem', fontWeight: 700, fontSize: '0.92rem' }}>
              <Sparkles size={16} color="#d9f99d" />
              CampusCat AI
            </div>
            <div style={{ display: 'flex', alignItems: 'center', gap: '0.35rem' }}>
              <button
                type="button"
                onClick={() => setLanguage((l) => (l === 'en' ? 'te' : 'en'))}
                style={{
                  background: 'rgba(255,255,255,0.18)',
                  color: '#ffffff',
                  border: '1px solid rgba(255,255,255,0.28)',
                  borderRadius: '999px',
                  padding: '0.18rem 0.55rem',
                  fontSize: '0.72rem',
                  fontWeight: 600,
                  cursor: 'pointer',
                }}
              >
                {language === 'en' ? 'EN' : 'తెలుగు'}
              </button>
              <button
                type="button"
                onClick={() => setOpen(false)}
                aria-label="Close assistant"
                style={{ background: 'transparent', border: 'none', color: '#ffffff', cursor: 'pointer', display: 'grid', placeItems: 'center' }}
              >
                <X size={18} />
              </button>
            </div>
          </header>

          <div style={{ flex: 1, overflowY: 'auto', padding: '0.8rem', display: 'flex', flexDirection: 'column', gap: '0.6rem', background: '#faf8ff' }}>
            {messages.map((msg) => {
              const isUser = msg.role === 'user'
              return (
                <div
                  key={msg.id}
                  style={{
                    alignSelf: isUser ? 'flex-end' : 'flex-start',
                    maxWidth: '85%',
                    background: isUser ? '#6d28d9' : '#ffffff',
                    color: isUser ? '#ffffff' : '#0f172a',
                    border: isUser ? 'none' : '1px solid #e9e5ff',
                    borderRadius: '0.85rem',
                    padding: '0.55rem 0.8rem',
                    fontSize: '0.84rem',
                    lineHeight: 1.45,
                    whiteSpace: 'pre-line',
                  }}
                >
                  <div>{msg.text}</div>
                  {msg.sources?.length > 0 && (
                    <div style={{ display: 'flex', flexWrap: 'wrap', gap: '0.3rem', marginTop: '0.4rem' }}>
                      {msg.sources.map((src, idx) => (
                        <Link
                          key={`${src.title}-${idx}`}
                          to={src.path}
                          onClick={() => setOpen(false)}
                          style={{
                            display: 'inline-flex',
                            alignItems: 'center',
                            gap: '0.2rem',
                            fontSize: '0.68rem',
                            fontWeight: 600,
                            padding: '0.12rem 0.45rem',
                            borderRadius: '999px',
                            background: '#ede9fe',
                            color: '#5b21b6',
                            textDecoration: 'none',
                          }}
                        >
                          {src.title} <ExternalLink size={10} />
                        </Link>
                      ))}
                    </div>
                  )}
                </div>
              )
            })}
            {busy && (
              <div style={{ display: 'flex', alignItems: 'center', gap: '0.4rem', fontSize: '0.78rem', color: '#6d28d9' }}>
                <LoaderCircle className="spinner" size={14} /> Thinking...
              </div>
            )}
            {error && <div style={{ fontSize: '0.76rem', color: '#dc2626' }}>{error}</div>}
          </div>

          <form onSubmit={send} style={{ display: 'flex', gap: '0.4rem', padding: '0.65rem', borderTop: '1px solid #e9e5ff', background: '#ffffff' }}>
            <input
              type="text"
              value={input}
              onChange={(e) => setInput(e.target.value)}
              placeholder={language === 'te' ? 'మీ ప్రశ్న అడగండి...' : 'Ask CampusCat AI...'}
              disabled={busy}
              style={{
                flex: 1,
                border: '1px solid #ddd6fe',
                borderRadius: '999px',
                padding: '0.45rem 0.85rem',
                fontSize: '0.84rem',
                outline: 'none',
              }}
            />
            <button
              type="submit"
              disabled={busy || !input.trim()}
              aria-label="Send message"
              style={{
                width: '2.2rem',
                height: '2.2rem',
                borderRadius: '999px',
                border: 'none',
                background: '#6d28d9',
                color: '#ffffff',
                display: 'grid',
                placeItems: 'center',
                cursor: 'pointer',
              }}
            >
              <Send size={14} />
            </button>
          </form>
        </section>
      )}

      {/* Walking Cat Floating Launcher */}
      <div className={open ? '' : 'cc-floating-cat-walker'} style={open ? { position: 'fixed', right: '22px', bottom: '18px', zIndex: 90 } : undefined}>
        <button
          type="button"
          className="cc-floating-cat-btn"
          onClick={() => setOpen((v) => !v)}
          title="Open CampusCat AI Assistant"
          aria-label="Open CampusCat AI Assistant"
        >
          <svg width="68" height="52" viewBox="0 0 50 38" aria-hidden="true" style={!open ? { animation: 'cc-cat-flip 26s linear infinite' } : undefined}>
            {/* Wagging tail */}
            <path className="cc-cat-tail" d="M40 28 Q48 20 45 12" fill="none" stroke="#6d28d9" strokeWidth="3.2" strokeLinecap="round" />
            {/* Body */}
            <ellipse cx="28" cy="24" rx="13" ry="9" fill="#7c3aed" />
            {/* Legs */}
            <rect x="20" y="29" width="3.5" height="7" rx="1.8" fill="#5b21b6" />
            <rect x="25" y="29" width="3.5" height="7" rx="1.8" fill="#6d28d9" />
            <rect x="31" y="29" width="3.5" height="7" rx="1.8" fill="#5b21b6" />
            <rect x="36" y="29" width="3.5" height="7" rx="1.8" fill="#6d28d9" />
            {/* Head */}
            <circle cx="15" cy="17" r="9" fill="#7c3aed" />
            {/* Ears */}
            <polygon points="8,11 10,3 15,9" fill="#6d28d9" />
            <polygon points="16,9 21,3 22,11" fill="#6d28d9" />
            {/* Eyes */}
            <circle cx="12" cy="16" r="1.5" fill="#d9f99d" />
            <circle cx="18" cy="16" r="1.5" fill="#d9f99d" />
            {/* Nose */}
            <circle cx="15" cy="19.2" r="1.2" fill="#f9a8d4" />
          </svg>
          <span style={{ fontSize: '0.84rem', fontWeight: 700, color: '#5b21b6' }}>
            {open ? 'Hide' : 'Ask me!'}
          </span>
        </button>
      </div>
    </>
  )
}
