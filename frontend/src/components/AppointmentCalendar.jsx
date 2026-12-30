import { useMemo, useState } from 'react'
import { CalendarDays, ChevronLeft, ChevronRight, Clock3, MapPin } from 'lucide-react'

const WEEKDAYS = ['Sun', 'Mon', 'Tue', 'Wed', 'Thu', 'Fri', 'Sat']

const STATUS_META = {
  APPROVED: { label: 'Approved', color: '#059669', bg: '#ecfdf5', border: '#a7f3d0' },
  PENDING: { label: 'Pending', color: '#d97706', bg: '#fffbeb', border: '#fde68a' },
  REJECTED: { label: 'Rejected', color: '#dc2626', bg: '#fef2f2', border: '#fecaca' },
  CANCELLED: { label: 'Cancelled', color: '#64748b', bg: '#f1f5f9', border: '#cbd5e1' },
  COMPLETED: { label: 'Completed', color: '#2563eb', bg: '#eff6ff', border: '#bfdbfe' },
}

function toDateKey(year, monthIndex, day) {
  const m = String(monthIndex + 1).padStart(2, '0')
  const d = String(day).padStart(2, '0')
  return `${year}-${m}-${d}`
}

function statusStyle(status) {
  return STATUS_META[status] ?? STATUS_META.CANCELLED
}

export default function AppointmentCalendar({ meetings = [], selectedDate, onSelectDate }) {
  const [today] = useState(() => new Date())
  const [cursor, setCursor] = useState(() => ({
    year: today.getFullYear(),
    month: today.getMonth(),
  }))

  const meetingsByDate = useMemo(() => {
    const map = new Map()
    for (const meeting of meetings) {
      const key = meeting.slotDate
      if (!map.has(key)) map.set(key, [])
      map.get(key).push(meeting)
    }
    return map
  }, [meetings])

  const counts = useMemo(() => {
    const tally = { total: meetings.length, APPROVED: 0, PENDING: 0, OTHER: 0 }
    for (const m of meetings) {
      if (m.status === 'APPROVED') tally.APPROVED += 1
      else if (m.status === 'PENDING') tally.PENDING += 1
      else tally.OTHER += 1
    }
    return tally
  }, [meetings])

  const firstDayOfMonth = new Date(cursor.year, cursor.month, 1).getDay()
  const daysInMonth = new Date(cursor.year, cursor.month + 1, 0).getDate()
  const monthLabel = new Intl.DateTimeFormat(undefined, {
    month: 'long',
    year: 'numeric',
  }).format(new Date(cursor.year, cursor.month, 1))

  const todayKey = toDateKey(today.getFullYear(), today.getMonth(), today.getDate())
  const activeKey = selectedDate || ''
  const activeMeetings = activeKey ? (meetingsByDate.get(activeKey) ?? []) : []

  const cells = []
  for (let i = 0; i < firstDayOfMonth; i += 1) cells.push(null)
  for (let day = 1; day <= daysInMonth; day += 1) {
    cells.push({
      day,
      key: toDateKey(cursor.year, cursor.month, day),
    })
  }

  function shiftMonth(delta) {
    setCursor((prev) => {
      const next = new Date(prev.year, prev.month + delta, 1)
      return { year: next.getFullYear(), month: next.getMonth() }
    })
  }

  return (
    <section
      aria-label="Appointment calendar"
      style={{
        background: '#ffffff',
        border: '1px solid #e2e8f0',
        borderRadius: '1rem',
        boxShadow: '0 8px 24px rgba(15, 23, 42, 0.06)',
        overflow: 'hidden',
        marginBottom: '1.25rem',
      }}
    >
      {/* Header banner */}
      <div
        style={{
          display: 'flex',
          flexWrap: 'wrap',
          alignItems: 'center',
          justifyContent: 'space-between',
          gap: '1rem',
          padding: '1.1rem 1.35rem',
          background: 'linear-gradient(135deg, #1d4ed8 0%, #2563eb 55%, #0ea5e9 100%)',
          color: '#ffffff',
        }}
      >
        <div style={{ display: 'flex', alignItems: 'center', gap: '0.75rem' }}>
          <div
            style={{
              width: '2.5rem',
              height: '2.5rem',
              borderRadius: '0.75rem',
              background: 'rgba(255,255,255,0.18)',
              display: 'grid',
              placeItems: 'center',
            }}
          >
            <CalendarDays size={20} />
          </div>
          <div>
            <h2 style={{ margin: 0, fontSize: '1.2rem', fontWeight: 700, color: '#fff' }}>
              {monthLabel}
            </h2>
            <p style={{ margin: 0, fontSize: '0.78rem', opacity: 0.88 }}>
              Click any date to inspect or filter appointments
            </p>
          </div>
        </div>

        <div style={{ display: 'flex', alignItems: 'center', gap: '0.45rem' }}>
          <button
            onClick={() => shiftMonth(-1)}
            type="button"
            aria-label="Previous month"
            style={{
              background: 'rgba(255,255,255,0.18)',
              border: '1px solid rgba(255,255,255,0.28)',
              color: '#fff',
              borderRadius: '0.6rem',
              padding: '0.45rem 0.6rem',
              cursor: 'pointer',
              display: 'grid',
              placeItems: 'center',
            }}
          >
            <ChevronLeft size={16} />
          </button>
          <button
            onClick={() => setCursor({ year: today.getFullYear(), month: today.getMonth() })}
            type="button"
            style={{
              background: '#ffffff',
              border: 'none',
              color: '#1d4ed8',
              fontWeight: 600,
              fontSize: '0.82rem',
              borderRadius: '0.6rem',
              padding: '0.45rem 0.85rem',
              cursor: 'pointer',
            }}
          >
            Today
          </button>
          <button
            onClick={() => shiftMonth(1)}
            type="button"
            aria-label="Next month"
            style={{
              background: 'rgba(255,255,255,0.18)',
              border: '1px solid rgba(255,255,255,0.28)',
              color: '#fff',
              borderRadius: '0.6rem',
              padding: '0.45rem 0.6rem',
              cursor: 'pointer',
              display: 'grid',
              placeItems: 'center',
            }}
          >
            <ChevronRight size={16} />
          </button>
        </div>
      </div>

      {/* Stats + Legend bar */}
      <div
        style={{
          display: 'flex',
          flexWrap: 'wrap',
          alignItems: 'center',
          justifyContent: 'space-between',
          gap: '0.75rem',
          padding: '0.75rem 1.35rem',
          background: '#f8fafc',
          borderBottom: '1px solid #e2e8f0',
          fontSize: '0.8rem',
        }}
      >
        <div style={{ display: 'flex', flexWrap: 'wrap', gap: '0.6rem' }}>
          <span style={{ fontWeight: 600, color: '#0f172a' }}>
            {counts.total} Total
          </span>
          <span style={{ color: '#059669', fontWeight: 600 }}>
            ● {counts.APPROVED} Approved
          </span>
          <span style={{ color: '#d97706', fontWeight: 600 }}>
            ● {counts.PENDING} Pending
          </span>
          {counts.OTHER > 0 && (
            <span style={{ color: '#64748b', fontWeight: 600 }}>
              ● {counts.OTHER} Other
            </span>
          )}
        </div>

        <div style={{ display: 'flex', flexWrap: 'wrap', gap: '0.5rem' }}>
          {['APPROVED', 'PENDING', 'REJECTED', 'CANCELLED'].map((code) => {
            const meta = statusStyle(code)
            return (
              <span
                key={code}
                style={{
                  fontSize: '0.7rem',
                  fontWeight: 600,
                  padding: '0.15rem 0.5rem',
                  borderRadius: '999px',
                  background: meta.bg,
                  color: meta.color,
                  border: `1px solid ${meta.border}`,
                }}
              >
                {meta.label}
              </span>
            )
          })}
        </div>
      </div>

      {/* Grid */}
      <div style={{ padding: '1rem 1.35rem 1.25rem' }}>
        <div
          style={{
            display: 'grid',
            gridTemplateColumns: 'repeat(7, minmax(0, 1fr))',
            gap: '0.45rem',
          }}
        >
          {WEEKDAYS.map((day, i) => (
            <div
              key={day}
              style={{
                textAlign: 'center',
                fontSize: '0.72rem',
                fontWeight: 700,
                letterSpacing: '0.04em',
                textTransform: 'uppercase',
                color: i === 0 || i === 6 ? '#94a3b8' : '#475569',
                paddingBottom: '0.4rem',
              }}
            >
              {day}
            </div>
          ))}

          {cells.map((cell, index) => {
            if (!cell) return <div key={`empty-${index}`} />
            const items = meetingsByDate.get(cell.key) ?? []
            const isSelected = activeKey === cell.key
            const isToday = todayKey === cell.key
            const hasEvents = items.length > 0

            return (
              <button
                key={cell.key}
                type="button"
                onClick={() => onSelectDate(isSelected ? '' : cell.key)}
                style={{
                  minHeight: '5.5rem',
                  padding: '0.45rem',
                  textAlign: 'left',
                  borderRadius: '0.75rem',
                  border: isSelected
                    ? '2px solid #2563eb'
                    : hasEvents
                      ? '1px solid #cbd5e1'
                      : '1px solid #e2e8f0',
                  background: isSelected
                    ? 'linear-gradient(180deg, #eff6ff 0%, #ffffff 100%)'
                    : hasEvents
                      ? '#fafcff'
                      : '#ffffff',
                  boxShadow: isSelected
                    ? '0 4px 12px rgba(37, 99, 235, 0.16)'
                    : hasEvents
                      ? '0 2px 6px rgba(15, 23, 42, 0.04)'
                      : 'none',
                  cursor: 'pointer',
                  display: 'flex',
                  flexDirection: 'column',
                  gap: '0.3rem',
                  transition: 'transform 120ms ease, box-shadow 120ms ease',
                }}
              >
                <div style={{ display: 'flex', alignItems: 'center', justifyContent: 'space-between' }}>
                  <span
                    style={{
                      width: '1.55rem',
                      height: '1.55rem',
                      borderRadius: '999px',
                      display: 'grid',
                      placeItems: 'center',
                      fontSize: '0.78rem',
                      fontWeight: isToday || isSelected ? 700 : 500,
                      background: isToday ? '#2563eb' : 'transparent',
                      color: isToday ? '#ffffff' : '#1e293b',
                    }}
                  >
                    {cell.day}
                  </span>
                  {hasEvents && (
                    <span
                      style={{
                        fontSize: '0.65rem',
                        fontWeight: 700,
                        color: '#2563eb',
                        background: '#dbeafe',
                        padding: '0.05rem 0.35rem',
                        borderRadius: '999px',
                      }}
                    >
                      {items.length}
                    </span>
                  )}
                </div>

                {items.slice(0, 2).map((item) => {
                  const meta = statusStyle(item.status)
                  return (
                    <span
                      key={item.meetingId}
                      title={`${item.startTime.slice(0, 5)}–${item.endTime.slice(0, 5)} · ${item.purpose} (${meta.label})`}
                      style={{
                        fontSize: '0.68rem',
                        fontWeight: 600,
                        lineHeight: 1.25,
                        padding: '0.2rem 0.38rem',
                        borderRadius: '0.4rem',
                        background: meta.bg,
                        color: meta.color,
                        borderLeft: `3px solid ${meta.color}`,
                        overflow: 'hidden',
                        textOverflow: 'ellipsis',
                        whiteSpace: 'nowrap',
                      }}
                    >
                      {item.startTime.slice(0, 5)} {item.purpose}
                    </span>
                  )
                })}
                {items.length > 2 && (
                  <span style={{ fontSize: '0.66rem', color: '#64748b', fontWeight: 600 }}>
                    +{items.length - 2} more
                  </span>
                )}
              </button>
            )
          })}
        </div>
      </div>

      {/* Selected day quick agenda */}
      {activeKey && (
        <div
          style={{
            borderTop: '1px solid #e2e8f0',
            background: '#f8fafc',
            padding: '0.9rem 1.35rem',
          }}
        >
          <div style={{ display: 'flex', alignItems: 'center', justifyContent: 'space-between', marginBottom: '0.5rem' }}>
            <strong style={{ fontSize: '0.88rem', color: '#0f172a' }}>
              Agenda for {new Intl.DateTimeFormat(undefined, { dateStyle: 'full' }).format(new Date(`${activeKey}T00:00:00`))}
            </strong>
            <button
              type="button"
              className="faculty-directory-retry"
              onClick={() => onSelectDate('')}
            >
              Clear
            </button>
          </div>
          {activeMeetings.length === 0 ? (
            <p style={{ margin: 0, fontSize: '0.82rem', color: '#64748b' }}>
              No appointments scheduled on this day.
            </p>
          ) : (
            <div style={{ display: 'grid', gap: '0.45rem' }}>
              {activeMeetings.map((item) => {
                const meta = statusStyle(item.status)
                return (
                  <div
                    key={item.meetingId}
                    style={{
                      display: 'flex',
                      flexWrap: 'wrap',
                      alignItems: 'center',
                      justifyContent: 'space-between',
                      gap: '0.5rem',
                      padding: '0.55rem 0.75rem',
                      borderRadius: '0.6rem',
                      background: '#ffffff',
                      border: `1px solid ${meta.border}`,
                      borderLeft: `4px solid ${meta.color}`,
                    }}
                  >
                    <div>
                      <div style={{ fontWeight: 600, fontSize: '0.86rem', color: '#0f172a' }}>
                        {item.purpose}
                      </div>
                      <div style={{ display: 'flex', flexWrap: 'wrap', gap: '0.75rem', fontSize: '0.75rem', color: '#64748b', marginTop: '0.15rem' }}>
                        <span style={{ display: 'inline-flex', alignItems: 'center', gap: '0.25rem' }}>
                          <Clock3 size={12} /> {item.startTime.slice(0, 5)}–{item.endTime.slice(0, 5)}
                        </span>
                        {item.locationNote && (
                          <span style={{ display: 'inline-flex', alignItems: 'center', gap: '0.25rem' }}>
                            <MapPin size={12} /> {item.locationNote}
                          </span>
                        )}
                      </div>
                    </div>
                    <span
                      style={{
                        fontSize: '0.7rem',
                        fontWeight: 700,
                        padding: '0.2rem 0.55rem',
                        borderRadius: '999px',
                        background: meta.bg,
                        color: meta.color,
                      }}
                    >
                      {meta.label}
                    </span>
                  </div>
                )
              })}
            </div>
          )}
        </div>
      )}
    </section>
  )
}
