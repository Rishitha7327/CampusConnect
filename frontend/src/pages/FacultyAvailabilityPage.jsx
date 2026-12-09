import { useEffect, useMemo, useState } from 'react'
import {
  AlertCircle,
  CalendarDays,
  CheckCircle2,
  ChevronLeft,
  ChevronRight,
  Clock3,
  LoaderCircle,
  MapPin,
  Pencil,
  Plus,
  Save,
  Trash2,
  X,
} from 'lucide-react'
import { getApiErrorMessage } from '../services/authErrors.js'
import {
  createAvailabilitySlot,
  deleteAvailabilitySlot,
  listMyAvailability,
  updateAvailabilitySlot,
} from '../services/facultyAvailability.js'

function toLocalDateString(date) {
  const year = date.getFullYear()
  const month = String(date.getMonth() + 1).padStart(2, '0')
  const day = String(date.getDate()).padStart(2, '0')
  return `${year}-${month}-${day}`
}

function getWeekDates(offset) {
  const today = new Date()
  const mondayOffset = (today.getDay() + 6) % 7
  const monday = new Date(today.getFullYear(), today.getMonth(), today.getDate() - mondayOffset + offset * 7)
  return Array.from({ length: 7 }, (_, index) =>
    new Date(monday.getFullYear(), monday.getMonth(), monday.getDate() + index))
}

function formatDay(date) {
  return new Intl.DateTimeFormat(undefined, { weekday: 'short' }).format(date)
}

function formatDate(date) {
  return new Intl.DateTimeFormat(undefined, {
    month: 'short',
    day: 'numeric',
    year: 'numeric',
  }).format(date)
}

function formatTime(value) {
  return typeof value === 'string' ? value.slice(0, 5) : ''
}

function statusLabel(status) {
  if (status === 'BOOKED') return 'Booked'
  if (status === 'UNAVAILABLE') return 'Unavailable'
  return 'Available'
}

function emptyForm(date) {
  return { slotDate: date, startTime: '', endTime: '', locationNote: '' }
}

export default function FacultyAvailabilityPage() {
  const [weekOffset, setWeekOffset] = useState(0)
  const [refreshKey, setRefreshKey] = useState(0)
  const [slotsState, setSlotsState] = useState({ key: null, slots: null, error: '' })
  const weekDates = useMemo(() => getWeekDates(weekOffset), [weekOffset])
  const from = toLocalDateString(weekDates[0])
  const to = toLocalDateString(weekDates[6])
  const requestKey = `${from}:${to}:${refreshKey}`
  const isLoading = slotsState.key !== requestKey
  const slots = isLoading ? null : slotsState.slots
  const loadError = isLoading ? '' : slotsState.error
  const [isFormOpen, setIsFormOpen] = useState(false)
  const [editingSlotId, setEditingSlotId] = useState(null)
  const [form, setForm] = useState(() => emptyForm(toLocalDateString(new Date())))
  const [formError, setFormError] = useState('')
  const [successMessage, setSuccessMessage] = useState('')
  const [isSaving, setIsSaving] = useState(false)
  const [actionError, setActionError] = useState('')

  useEffect(() => {
    const controller = new AbortController()
    listMyAvailability({ from, to }, controller.signal)
      .then((result) => setSlotsState({ key: requestKey, slots: result, error: '' }))
      .catch((error) => {
        if (!controller.signal.aborted) {
          setSlotsState({
            key: requestKey,
            slots: null,
            error: getApiErrorMessage(
              error,
              error instanceof Error ? error.message : 'Availability could not be loaded.',
            ),
          })
        }
      })
    return () => controller.abort()
  }, [from, refreshKey, requestKey, to])

  const slotsByDate = useMemo(() => {
    const grouped = new Map()
    for (const date of weekDates) {
      grouped.set(toLocalDateString(date), [])
    }
    for (const slot of slots ?? []) {
      grouped.get(slot.slotDate)?.push(slot)
    }
    return grouped
  }, [slots, weekDates])

  function openCreateForm(slotDate = from) {
    setEditingSlotId(null)
    setForm(emptyForm(slotDate))
    setFormError('')
    setActionError('')
    setSuccessMessage('')
    setIsFormOpen(true)
  }

  function openEditForm(slot) {
    setEditingSlotId(slot.slotId)
    setForm({
      slotDate: slot.slotDate,
      startTime: formatTime(slot.startTime),
      endTime: formatTime(slot.endTime),
      locationNote: slot.locationNote ?? '',
    })
    setFormError('')
    setActionError('')
    setSuccessMessage('')
    setIsFormOpen(true)
  }

  function closeForm() {
    setIsFormOpen(false)
    setEditingSlotId(null)
    setFormError('')
  }

  async function saveSlot(event) {
    event.preventDefault()
    setFormError('')
    setActionError('')
    setSuccessMessage('')
    if (!form.slotDate || !form.startTime || !form.endTime) {
      setFormError('Choose a date, start time, and end time.')
      return
    }
    if (form.endTime <= form.startTime) {
      setFormError('The end time must be later than the start time.')
      return
    }

    setIsSaving(true)
    try {
      const request = {
        slotDate: form.slotDate,
        startTime: form.startTime,
        endTime: form.endTime,
        locationNote: form.locationNote.trim() || null,
      }
      if (editingSlotId === null) {
        await createAvailabilitySlot(request)
        setSuccessMessage('Availability slot added.')
      } else {
        await updateAvailabilitySlot(editingSlotId, request)
        setSuccessMessage('Availability slot updated.')
      }
      closeForm()
      setRefreshKey((current) => current + 1)
    } catch (error) {
      setFormError(getApiErrorMessage(
        error,
        error instanceof Error ? error.message : 'The availability slot could not be saved.',
      ))
    } finally {
      setIsSaving(false)
    }
  }

  async function removeSlot(slot) {
    if (!window.confirm('Delete this availability slot? Booked or pending slots cannot be changed.')) {
      return
    }
    setActionError('')
    setSuccessMessage('')
    try {
      await deleteAvailabilitySlot(slot.slotId)
      setSuccessMessage('Availability slot removed.')
      setRefreshKey((current) => current + 1)
    } catch (error) {
      setActionError(getApiErrorMessage(
        error,
        error instanceof Error ? error.message : 'The availability slot could not be deleted.',
      ))
    }
  }

  const weekLabel = `${formatDate(weekDates[0])} – ${formatDate(weekDates[6])}`

  return (
    <div className="dashboard-page availability-page">
      <header className="dashboard-page-heading">
        <div>
          <span className="dashboard-overline">FACULTY WORKSPACE</span>
          <h1>My Availability</h1>
          <p>Publish and manage the dated time slots students can view.</p>
        </div>
        <button className="faculty-button faculty-button--primary" onClick={openCreateForm} type="button">
          <Plus aria-hidden="true" size={16} />
          Add availability
        </button>
      </header>

      {successMessage && (
        <div className="availability-feedback availability-feedback--success" role="status">
          <CheckCircle2 aria-hidden="true" size={17} />
          {successMessage}
        </div>
      )}
      {actionError && (
        <div className="availability-feedback availability-feedback--error" role="alert">
          <AlertCircle aria-hidden="true" size={17} />
          {actionError}
        </div>
      )}

      {isFormOpen && (
        <section aria-labelledby="availability-form-heading" className="availability-form-card">
          <div className="availability-form-card__heading">
            <div>
              <span className="faculty-directory-kicker">SLOT DETAILS</span>
              <h2 id="availability-form-heading">
                {editingSlotId === null ? 'Add availability' : 'Edit availability'}
              </h2>
            </div>
            <button
              aria-label="Close availability form"
              className="availability-icon-button"
              onClick={closeForm}
              type="button"
            >
              <X aria-hidden="true" size={18} />
            </button>
          </div>
          <form className="availability-form" onSubmit={saveSlot}>
            <label>
              <span>Date</span>
              <input
                max={to}
                min={from}
                onChange={(event) => setForm((current) => ({ ...current, slotDate: event.target.value }))}
                required
                type="date"
                value={form.slotDate}
              />
            </label>
            <label>
              <span>Start time</span>
              <input
                onChange={(event) => setForm((current) => ({ ...current, startTime: event.target.value }))}
                required
                type="time"
                value={form.startTime}
              />
            </label>
            <label>
              <span>End time</span>
              <input
                onChange={(event) => setForm((current) => ({ ...current, endTime: event.target.value }))}
                required
                type="time"
                value={form.endTime}
              />
            </label>
            <label className="availability-form__wide">
              <span>Location note <small>(optional)</small></span>
              <input
                maxLength={255}
                onChange={(event) => setForm((current) => ({ ...current, locationNote: event.target.value }))}
                placeholder="For example, North Hall, Room 204"
                type="text"
                value={form.locationNote}
              />
            </label>
            {formError && (
              <p className="availability-form__error" role="alert">{formError}</p>
            )}
            <div className="availability-form__actions availability-form__wide">
              <button
                className="faculty-button faculty-button--secondary"
                onClick={closeForm}
                type="button"
              >
                Cancel
              </button>
              <button className="faculty-button faculty-button--primary" disabled={isSaving} type="submit">
                {isSaving
                  ? <LoaderCircle aria-hidden="true" className="spinner" size={15} />
                  : <Save aria-hidden="true" size={15} />}
                {editingSlotId === null ? 'Save slot' : 'Update slot'}
              </button>
            </div>
          </form>
        </section>
      )}

      <section aria-label="Availability week navigation" className="availability-week-toolbar">
        <button
          aria-label="Previous week"
          className="faculty-page-button"
          onClick={() => setWeekOffset((current) => current - 1)}
          type="button"
        >
          <ChevronLeft aria-hidden="true" size={17} />
          Previous week
        </button>
        <div className="availability-week-toolbar__label">
          <CalendarDays aria-hidden="true" size={17} />
          <strong>{weekLabel}</strong>
        </div>
        <button
          aria-label="Next week"
          className="faculty-page-button"
          onClick={() => setWeekOffset((current) => current + 1)}
          type="button"
        >
          Next week
          <ChevronRight aria-hidden="true" size={17} />
        </button>
      </section>

      {loadError && (
        <div className="faculty-directory-error" role="alert">
          <AlertCircle aria-hidden="true" size={17} />
          <span>{loadError}</span>
          <button
            className="faculty-directory-retry"
            onClick={() => setRefreshKey((current) => current + 1)}
            type="button"
          >
            Retry
          </button>
        </div>
      )}

      {isLoading ? (
        <section aria-live="polite" className="faculty-directory-state">
          <LoaderCircle aria-hidden="true" className="spinner" size={22} />
          Loading your availability...
        </section>
      ) : !loadError && slots?.length === 0 ? (
        <section className="faculty-directory-state faculty-directory-empty">
          <span className="faculty-directory-empty__icon">
            <CalendarDays aria-hidden="true" size={25} />
          </span>
          <h2>No availability for this week</h2>
          <p>Add a slot to publish a time when students may meet with you.</p>
          <button className="faculty-button faculty-button--primary" onClick={openCreateForm} type="button">
            <Plus aria-hidden="true" size={15} />
            Add availability
          </button>
        </section>
      ) : !loadError && slots && (
        <section aria-label="Weekly faculty availability" className="availability-week-grid">
          {weekDates.map((date) => {
            const dateKey = toLocalDateString(date)
            const daySlots = slotsByDate.get(dateKey) ?? []
            return (
              <article className="availability-day" key={dateKey}>
                <header className="availability-day__header">
                  <div>
                    <span>{formatDay(date)}</span>
                    <strong>{formatDate(date)}</strong>
                  </div>
                  <button
                    aria-label={`Add slot for ${formatDate(date)}`}
                    className="availability-icon-button"
                    onClick={() => openCreateForm(dateKey)}
                    type="button"
                  >
                    <Plus aria-hidden="true" size={16} />
                  </button>
                </header>
                {daySlots.length === 0 ? (
                  <p className="availability-day__empty">No slots</p>
                ) : (
                  <div className="availability-day__slots">
                    {daySlots.map((slot) => (
                      <article className="availability-slot" key={slot.slotId}>
                        <div className="availability-slot__time">
                          <Clock3 aria-hidden="true" size={14} />
                          <strong>{formatTime(slot.startTime)} – {formatTime(slot.endTime)}</strong>
                        </div>
                        {slot.locationNote && (
                          <p className="availability-slot__location">
                            <MapPin aria-hidden="true" size={13} />
                            {slot.locationNote}
                          </p>
                        )}
                        <span className={`availability-status availability-status--${slot.status.toLowerCase()}`}>
                          {statusLabel(slot.status)}
                        </span>
                        <div className="availability-slot__actions">
                          <button
                            aria-label={`Edit slot ${formatTime(slot.startTime)}`}
                            className="availability-icon-button"
                            disabled={slot.booked}
                            onClick={() => openEditForm(slot)}
                            title={slot.booked ? 'Booked slots cannot be edited' : 'Edit slot'}
                            type="button"
                          >
                            <Pencil aria-hidden="true" size={14} />
                          </button>
                          <button
                            aria-label={`Delete slot ${formatTime(slot.startTime)}`}
                            className="availability-icon-button availability-icon-button--danger"
                            disabled={slot.booked}
                            onClick={() => removeSlot(slot)}
                            title={slot.booked ? 'Booked slots cannot be deleted' : 'Delete slot'}
                            type="button"
                          >
                            <Trash2 aria-hidden="true" size={14} />
                          </button>
                        </div>
                      </article>
                    ))}
                  </div>
                )}
              </article>
            )
          })}
        </section>
      )}
    </div>
  )
}
