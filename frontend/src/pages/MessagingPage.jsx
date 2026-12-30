import { useCallback, useEffect, useState } from 'react'
import { AlertCircle, Check, CheckCheck, MessageCircle, Paperclip, Send, UserRound } from 'lucide-react'
import { useAuth } from '../context/AuthContext.jsx'
import { getApiErrorMessage } from '../services/authErrors.js'
import {
  getConversation,
  listChatContacts,
  sendChatMessage,
} from '../services/messaging.js'

export default function MessagingPage() {
  const { user } = useAuth()
  const [contacts, setContacts] = useState([])
  const [selected, setSelected] = useState(null)
  const [messages, setMessages] = useState([])
  const [body, setBody] = useState('')
  const [attachment, setAttachment] = useState(null)
  const [error, setError] = useState('')
  const [sending, setSending] = useState(false)

  const loadContacts = useCallback(async () => {
    try {
      const list = await listChatContacts()
      setContacts(list)
    } catch (err) {
      setError(getApiErrorMessage(err, 'Could not load contacts.'))
    }
  }, [])

  const loadConversation = useCallback(async (otherUserId) => {
    if (!otherUserId) return
    try {
      const list = await getConversation(otherUserId)
      setMessages(list)
    } catch (err) {
      setError(getApiErrorMessage(err, 'Could not load conversation.'))
    }
  }, [])

  useEffect(() => {
    const t0 = setTimeout(loadContacts, 0)
    const timer = setInterval(loadContacts, 15000)
    return () => { clearTimeout(t0); clearInterval(timer) }
  }, [loadContacts])

  useEffect(() => {
    if (!selected?.userId) return undefined
    const t0 = setTimeout(() => loadConversation(selected.userId), 0)
    const timer = setInterval(() => loadConversation(selected.userId), 4000)
    return () => { clearTimeout(t0); clearInterval(timer) }
  }, [selected, loadConversation])

  function handleFileChange(event) {
    const file = event.target.files?.[0]
    if (!file) return
    const reader = new FileReader()
    reader.onload = () => {
      if (typeof reader.result === 'string') {
        const commaIndex = reader.result.indexOf(',')
        setAttachment({
          attachmentName: file.name,
          attachmentMime: file.type || 'application/octet-stream',
          attachmentBase64: commaIndex >= 0 ? reader.result.slice(commaIndex + 1) : reader.result,
        })
      }
    }
    reader.readAsDataURL(file)
  }

  async function handleSend(event) {
    event.preventDefault()
    if (!selected || (!body.trim() && !attachment) || sending) return
    setError('')
    setSending(true)
    try {
      await sendChatMessage({
        recipientId: selected.userId,
        body: body.trim() || `Shared file: ${attachment.attachmentName}`,
        ...(attachment || {}),
      })
      setBody('')
      setAttachment(null)
      await loadConversation(selected.userId)
      await loadContacts()
    } catch (err) {
      setError(getApiErrorMessage(err, 'Message could not be sent.'))
    } finally {
      setSending(false)
    }
  }

  return (
    <div className="dashboard-page">
      {error && (
        <p className="faculty-directory-error" role="alert">
          <AlertCircle size={17} />
          {error}
        </p>
      )}

      <div
        style={{
          position: 'fixed',
          top: '72px',
          left: 0,
          right: 0,
          bottom: 0,
          display: 'grid',
          gridTemplateColumns: '340px minmax(0, 1fr)',
          borderTop: '1px solid #d8c5ff',
          background: '#ffffff',
          zIndex: 20,
        }}
      >
        {/* Left WhatsApp-style Chats Sidebar */}
        <aside
          style={{
            background: '#ffffff',
            borderRight: '1px solid #e5e7eb',
            display: 'flex',
            flexDirection: 'column',
          }}
        >
          <div
            style={{
              padding: '0.9rem 1rem',
              background: '#3b2478',
              color: '#ffffff',
              display: 'flex',
              alignItems: 'center',
              gap: '0.5rem',
              fontWeight: 700,
              fontSize: '1rem',
            }}
          >
            <MessageCircle size={20} color="#d9f99d" />
            CampusChat
          </div>
          <div style={{ flex: 1, overflowY: 'auto' }}>
            {contacts.length === 0 && (
              <p style={{ fontSize: '0.84rem', color: '#64748b', padding: '1rem' }}>
                No contacts available.
              </p>
            )}
            {contacts.map((contact) => {
              const active = selected?.userId === contact.userId
              return (
                <button
                  key={contact.userId}
                  type="button"
                  onClick={() => setSelected(contact)}
                  style={{
                    width: '100%',
                    display: 'flex',
                    alignItems: 'center',
                    justifyContent: 'space-between',
                    gap: '0.6rem',
                    padding: '0.75rem 0.9rem',
                    border: 'none',
                    borderBottom: '1px solid #f1f5f9',
                    background: active ? '#f3efff' : '#ffffff',
                    cursor: 'pointer',
                    textAlign: 'left',
                  }}
                >
                  <div style={{ display: 'flex', alignItems: 'center', gap: '0.65rem', minWidth: 0 }}>
                    <div style={{ position: 'relative' }}>
                      <div
                        style={{
                          width: '2.4rem',
                          height: '2.4rem',
                          borderRadius: '999px',
                          background: '#6d28d9',
                          color: '#ffffff',
                          display: 'grid',
                          placeItems: 'center',
                        }}
                      >
                        <UserRound size={16} />
                      </div>
                      <span
                        title={contact.online ? 'Online' : 'Offline'}
                        style={{
                          position: 'absolute',
                          right: 0,
                          bottom: 0,
                          width: '0.65rem',
                          height: '0.65rem',
                          borderRadius: '999px',
                          background: contact.online ? '#22c55e' : '#94a3b8',
                          border: '2px solid #fff',
                        }}
                      />
                    </div>
                    <div style={{ minWidth: 0 }}>
                      <div style={{ fontWeight: 600, fontSize: '0.9rem', color: '#111b21', whiteSpace: 'nowrap', overflow: 'hidden', textOverflow: 'ellipsis' }}>
                        {contact.name}
                      </div>
                      <div style={{ fontSize: '0.72rem', color: '#667781' }}>
                        {contact.online ? 'online' : contact.role.toLowerCase()}
                      </div>
                    </div>
                  </div>
                  {contact.unreadCount > 0 && (
                    <span
                      style={{
                        background: '#d9f99d',
                        color: '#1a2e05',
                        fontSize: '0.72rem',
                        fontWeight: 700,
                        borderRadius: '999px',
                        padding: '0.12rem 0.48rem',
                      }}
                    >
                      {contact.unreadCount}
                    </span>
                  )}
                </button>
              )
            })}
          </div>
        </aside>

        {/* Right WhatsApp-style Conversation Pane */}
        <section style={{ display: 'flex', flexDirection: 'column', background: '#f6f3ff' }}>
          {!selected ? (
            <div style={{ flex: 1, display: 'grid', placeItems: 'center', color: '#4c1d95', padding: '2rem', textAlign: 'center' }}>
              <div>
                <MessageCircle size={42} color="#6d28d9" style={{ marginBottom: '0.5rem' }} />
                <div style={{ fontWeight: 700, fontSize: '1.05rem', color: '#2e1065' }}>CampusChat</div>
                <p style={{ fontSize: '0.86rem', margin: '0.3rem 0 0', color: '#64748b' }}>
                  Select a contact on the left to start chatting.
                </p>
              </div>
            </div>
          ) : (
            <>
              <div
                style={{
                  padding: '0.75rem 1.1rem',
                  background: '#3b2478',
                  color: '#ffffff',
                  display: 'flex',
                  alignItems: 'center',
                  justifyContent: 'space-between',
                  gap: '0.65rem',
                }}
              >
                <div style={{ display: 'flex', alignItems: 'center', gap: '0.65rem' }}>
                  <div
                    style={{
                      width: '2.2rem',
                      height: '2.2rem',
                      borderRadius: '999px',
                      background: 'rgba(255,255,255,0.2)',
                      display: 'grid',
                      placeItems: 'center',
                    }}
                  >
                    <UserRound size={16} />
                  </div>
                  <div>
                    <div style={{ fontWeight: 600, fontSize: '0.96rem' }}>{selected.name}</div>
                    <div style={{ fontSize: '0.72rem', opacity: 0.85 }}>
                      {selected.online ? '● online' : '○ offline'} · {selected.role.toLowerCase()}
                    </div>
                  </div>
                </div>
                {selected.role === 'FACULTY' && (
                  <a
                    href={`/student/availability?facultyId=${encodeURIComponent(selected.userId)}`}
                    style={{
                      fontSize: '0.74rem',
                      fontWeight: 700,
                      padding: '0.3rem 0.7rem',
                      borderRadius: '999px',
                      background: '#d9f99d',
                      color: '#1a2e05',
                      textDecoration: 'none',
                    }}
                  >
                    View office hours
                  </a>
                )}
              </div>

              <div
                style={{
                  flex: 1,
                  padding: '1rem 1.25rem',
                  display: 'flex',
                  flexDirection: 'column',
                  gap: '0.45rem',
                  overflowY: 'auto',
                  background: 'repeating-linear-gradient(45deg, #f6f3ff, #f6f3ff 14px, #efeaff 14px, #efeaff 28px)',
                }}
              >
                {messages.length === 0 && (
                  <p style={{ color: '#54656f', fontSize: '0.85rem', margin: 'auto', background: '#fff', padding: '0.4rem 0.9rem', borderRadius: '0.6rem' }}>
                    No messages yet. Say hello!
                  </p>
                )}
                {messages.map((msg) => {
                  const mine = String(msg.senderId) === String(user.userId ?? user.id)
                  return (
                    <div
                      key={msg.messageId}
                      style={{
                        alignSelf: mine ? 'flex-end' : 'flex-start',
                        maxWidth: '72%',
                        background: mine ? '#e9ddff' : '#ffffff',
                        color: '#111b21',
                        padding: '0.48rem 0.72rem',
                        borderRadius: mine ? '0.65rem 0.15rem 0.65rem 0.65rem' : '0.15rem 0.65rem 0.65rem 0.65rem',
                        boxShadow: '0 1px 2px rgba(15, 23, 42, 0.12)',
                        fontSize: '0.9rem',
                      }}
                    >
                      <div>{msg.body}</div>
                      {msg.attachmentName && msg.attachmentBase64 && (
                        <a
                          href={`data:${msg.attachmentMime || 'application/octet-stream'};base64,${msg.attachmentBase64}`}
                          download={msg.attachmentName}
                          style={{
                            display: 'inline-flex',
                            alignItems: 'center',
                            gap: '0.25rem',
                            marginTop: '0.3rem',
                            fontSize: '0.76rem',
                            color: '#0284c7',
                            textDecoration: 'underline',
                          }}
                        >
                          <Paperclip size={12} />
                          {msg.attachmentName}
                        </a>
                      )}
                      <div style={{ display: 'flex', justifyContent: 'flex-end', alignItems: 'center', gap: '0.2rem', fontSize: '0.66rem', color: '#667781', marginTop: '0.15rem' }}>
                        {new Date(msg.createdAt).toLocaleTimeString([], { hour: '2-digit', minute: '2-digit' })}
                        {mine && (
                          msg.read
                            ? <CheckCheck size={13} color="#53bdeb" />
                            : <Check size={13} color="#667781" />
                        )}
                      </div>
                    </div>
                  )
                })}
              </div>

              <form
                onSubmit={handleSend}
                style={{
                  display: 'flex',
                  alignItems: 'center',
                  gap: '0.55rem',
                  padding: '0.65rem 0.85rem',
                  background: '#f0f2f5',
                }}
              >
                <label style={{ cursor: 'pointer', padding: '0.45rem', color: '#54656f', display: 'grid', placeItems: 'center' }} title="Attach file">
                  <Paperclip size={20} />
                  <input type="file" onChange={handleFileChange} hidden />
                </label>
                <input
                  type="text"
                  value={body}
                  onChange={(e) => setBody(e.target.value)}
                  placeholder={attachment ? `Attached: ${attachment.attachmentName}` : 'Type a message'}
                  style={{
                    flex: 1,
                    border: 'none',
                    borderRadius: '999px',
                    padding: '0.65rem 1rem',
                    fontSize: '0.92rem',
                    background: '#ffffff',
                    outline: 'none',
                  }}
                />
                <button
                  disabled={sending || (!body.trim() && !attachment)}
                  type="submit"
                  aria-label="Send message"
                  style={{
                    width: '2.6rem',
                    height: '2.6rem',
                    borderRadius: '999px',
                    border: 'none',
                    background: '#6d28d9',
                    color: '#ffffff',
                    display: 'grid',
                    placeItems: 'center',
                    cursor: 'pointer',
                    opacity: sending || (!body.trim() && !attachment) ? 0.6 : 1,
                  }}
                >
                  <Send size={17} />
                </button>
              </form>
            </>
          )}
        </section>
      </div>
    </div>
  )
}
