import { useEffect, useRef, useState } from 'react'
import {
  AlertCircle,
  Camera,
  Check,
  LoaderCircle,
  Pencil,
  UserRound,
  X,
} from 'lucide-react'
import { getApiErrorMessage, getApiFieldErrors } from '../services/authErrors.js'
import {
  getStudentProfile,
  getStudentProfilePicture,
  updateStudentProfile,
  uploadStudentProfilePicture,
} from '../services/studentProfile.js'

const PROFILE_PICTURE_ENDPOINT = '/api/v1/student/profile/picture'

function safePictureSource(value) {
  if (typeof value !== 'string' || !value.trim() || value.startsWith('//') || value.includes('\\')) {
    return null
  }
  try {
    const url = new URL(value, window.location.origin)
    return url.protocol === 'http:' || url.protocol === 'https:' ? url.href : null
  } catch {
    return null
  }
}

function initials(name) {
  return name
    .split(/\s+/)
    .filter(Boolean)
    .slice(0, 2)
    .map((part) => part[0])
    .join('')
    .toUpperCase()
}

function ProfileAvatar({ name, picture }) {
  const [failedPicture, setFailedPicture] = useState(null)
  const [uploadedPicture, setUploadedPicture] = useState({ picture: null, source: null })
  const source = picture === PROFILE_PICTURE_ENDPOINT
    ? uploadedPicture.picture === picture ? uploadedPicture.source : null
    : safePictureSource(picture)

  useEffect(() => {
    if (picture !== PROFILE_PICTURE_ENDPOINT) return undefined

    let active = true
    let objectUrl = null

    getStudentProfilePicture()
      .then((image) => {
        objectUrl = URL.createObjectURL(image)
        if (active) {
          setUploadedPicture({ picture, source: objectUrl })
        } else {
          URL.revokeObjectURL(objectUrl)
        }
      })
      .catch(() => {
        if (active) {
          setFailedPicture(picture)
        }
      })

    return () => {
      active = false
      if (objectUrl) URL.revokeObjectURL(objectUrl)
    }
  }, [picture])

  if (!source || (picture !== null && failedPicture === picture)) {
    return (
      <span aria-hidden="true" className="student-profile-avatar student-profile-avatar--fallback">
        {initials(name) || <UserRound size={32} />}
      </span>
    )
  }

  return (
    <img
      alt={`${name}'s profile`}
      className="student-profile-avatar"
      onError={() => setFailedPicture(picture)}
      src={source}
    />
  )
}

function InfoField({ label, value }) {
  return (
    <div className="student-profile-field">
      <dt>{label}</dt>
      <dd>{value || 'Not provided'}</dd>
    </div>
  )
}

function AcademicField({ label, value }) {
  return (
    <div className="student-profile-field">
      <dt>{label}</dt>
      <dd>{value || 'Not assigned'}</dd>
    </div>
  )
}

export default function StudentProfilePage() {
  const [today] = useState(() => {
    const date = new Date()
    return `${date.getFullYear()}-${String(date.getMonth() + 1).padStart(2, '0')}-${String(date.getDate()).padStart(2, '0')}`
  })
  const [loadState, setLoadState] = useState({
    key: null,
    status: 'loading',
    profile: null,
    error: '',
  })
  const [refreshKey, setRefreshKey] = useState(0)
  const [isEditing, setIsEditing] = useState(false)
  const [draft, setDraft] = useState(null)
  const [isSaving, setIsSaving] = useState(false)
  const [saveError, setSaveError] = useState('')
  const [fieldErrors, setFieldErrors] = useState({})
  const [notice, setNotice] = useState('')
  const [pictureError, setPictureError] = useState('')
  const [isUploadingPicture, setIsUploadingPicture] = useState(false)
  const [pictureVersion, setPictureVersion] = useState(0)
  const pictureInputRef = useRef(null)

  useEffect(() => {
    const controller = new AbortController()
    getStudentProfile(controller.signal)
      .then((profile) => {
        setLoadState({ key: refreshKey, status: 'ready', profile, error: '' })
      })
      .catch((error) => {
        if (!controller.signal.aborted) {
          setLoadState({
            key: refreshKey,
            status: 'error',
            profile: null,
            error: getApiErrorMessage(
              error,
              error instanceof Error ? error.message : 'Your profile could not be loaded.',
            ),
          })
        }
      })
    return () => controller.abort()
  }, [refreshKey])

  function startEditing() {
    const { profile } = loadState
    setDraft({
      fullName: profile.fullName,
      phone: profile.phone ?? '',
      dateOfBirth: profile.dateOfBirth ?? '',
      address: profile.address ?? '',
      profilePicture: profile.profilePicture ?? '',
    })
    setSaveError('')
    setFieldErrors({})
    setIsEditing(true)
  }

  function cancelEditing() {
    setIsEditing(false)
    setDraft(null)
    setSaveError('')
    setFieldErrors({})
  }

  function updateDraft(field, value) {
    setDraft((current) => ({ ...current, [field]: value }))
    setFieldErrors((current) => ({ ...current, [field]: '' }))
  }

  async function uploadPicture(event) {
    const file = event.target.files?.[0]
    event.target.value = ''
    if (!file) return

    setPictureError('')
    if (!['image/jpeg', 'image/png'].includes(file.type) || file.size > 5 * 1024 * 1024) {
      setPictureError('Choose a JPEG or PNG image no larger than 5 MB.')
      return
    }

    setIsUploadingPicture(true)
    try {
      const profile = await uploadStudentProfilePicture(file)
      setLoadState({ key: refreshKey, status: 'ready', profile, error: '' })
      setDraft((current) => current
        ? { ...current, profilePicture: profile.profilePicture ?? '' }
        : current)
      setPictureVersion((current) => current + 1)
      setNotice('Your profile photo was updated.')
    } catch (error) {
      setPictureError(getApiErrorMessage(
        error,
        error instanceof Error ? error.message : 'Your profile photo could not be uploaded.',
      ))
    } finally {
      setIsUploadingPicture(false)
    }
  }

  async function saveProfile(event) {
    event.preventDefault()
    setIsSaving(true)
    setSaveError('')
    setFieldErrors({})
    try {
      const profile = await updateStudentProfile({
        fullName: draft.fullName,
        phone: draft.phone,
        dateOfBirth: draft.dateOfBirth || null,
        address: draft.address,
        profilePicture: draft.profilePicture,
      })
      setLoadState({ key: refreshKey, status: 'ready', profile, error: '' })
      setIsEditing(false)
      setDraft(null)
      setNotice('Your profile was saved.')
    } catch (error) {
      setSaveError(getApiErrorMessage(
        error,
        error instanceof Error ? error.message : 'Your changes could not be saved.',
      ))
      setFieldErrors(getApiFieldErrors(error))
    } finally {
      setIsSaving(false)
    }
  }

  const status = loadState.key === refreshKey ? loadState.status : 'loading'
  const profile = status === 'ready' ? loadState.profile : null
  const error = status === 'error' ? loadState.error : ''

  return (
    <div className="dashboard-page student-profile-page">
      <header className="dashboard-page-heading">
        <div>
          <span className="dashboard-overline">STUDENT WORKSPACE</span>
          <h1>My profile</h1>
          <p>Manage your personal information and review your academic details.</p>
        </div>
      </header>

      {notice && (
        <div aria-live="polite" className="student-profile-notice" role="status">
          <Check aria-hidden="true" size={17} />
          <span>{notice}</span>
          <button aria-label="Dismiss success message" onClick={() => setNotice('')} type="button">
            <X aria-hidden="true" size={16} />
          </button>
        </div>
      )}

      {status === 'loading' && (
        <section aria-live="polite" className="student-profile-state">
          <LoaderCircle aria-hidden="true" className="spinner" size={22} />
          <span>Loading your profile...</span>
        </section>
      )}

      {status === 'error' && (
        <section className="student-profile-state student-profile-state--error" role="alert">
          <AlertCircle aria-hidden="true" size={22} />
          <h2>Profile unavailable</h2>
          <p>{error}</p>
          <button
            className="student-profile-button student-profile-button--primary"
            onClick={() => setRefreshKey((current) => current + 1)}
            type="button"
          >
            Try again
          </button>
        </section>
      )}

      {status === 'ready' && profile && (
        <>
          <section aria-label="Student profile header" className="student-profile-header">
            <ProfileAvatar
              key={`${profile.profilePicture ?? ''}-${pictureVersion}`}
              name={profile.fullName}
              picture={profile.profilePicture}
            />
            <div className="student-profile-header__identity">
              <span className="student-profile-kicker">STUDENT PROFILE</span>
              <h2>{profile.fullName}</h2>
              <p>{profile.email}</p>
              <span className={`student-profile-status student-profile-status--${profile.accountStatus?.toLowerCase()}`}>
                {profile.accountStatus || 'Status unavailable'}
              </span>
            </div>
            <div className="student-profile-header__actions">
              <input
                accept="image/jpeg,image/png"
                aria-hidden="true"
                className="student-profile-file-input"
                onChange={uploadPicture}
                ref={pictureInputRef}
                tabIndex={-1}
                type="file"
              />
              <button
                className="student-profile-button student-profile-button--secondary"
                disabled={isUploadingPicture || isSaving}
                onClick={() => pictureInputRef.current?.click()}
                type="button"
              >
                {isUploadingPicture
                  ? <LoaderCircle aria-hidden="true" className="spinner" size={16} />
                  : <Camera aria-hidden="true" size={16} />}
                {isUploadingPicture ? 'Uploading...' : 'Upload photo'}
              </button>
              {!isEditing && (
                <button
                  className="student-profile-button student-profile-button--primary"
                  onClick={startEditing}
                  type="button"
                >
                  <Pencil aria-hidden="true" size={16} />
                  Edit profile
                </button>
              )}
            </div>
          </section>

          {pictureError && (
            <div className="student-profile-error" role="alert">
              <AlertCircle aria-hidden="true" size={17} />
              {pictureError}
            </div>
          )}

          <section aria-label="Profile overview" className="student-profile-overview">
            <div className="student-profile-overview__completion">
              <div>
                <span className="student-profile-kicker">PROFILE COMPLETION</span>
                <strong>{profile.profileCompletionPercentage}%</strong>
              </div>
              <div
                aria-label={`Profile ${profile.profileCompletionPercentage}% complete`}
                aria-valuemax="100"
                aria-valuemin="0"
                aria-valuenow={profile.profileCompletionPercentage}
                className="student-profile-progress"
                role="progressbar"
              >
                <span style={{ width: `${profile.profileCompletionPercentage}%` }} />
              </div>
              <small>Based on the personal and academic information available for your account.</small>
            </div>
            <div className="student-profile-overview__facts">
              <InfoField label="Student ID" value={profile.studentNumber} />
              <InfoField label="Department" value={profile.departmentName} />
              <InfoField label="Program / branch" value={profile.programName} />
              <InfoField
                label="Semester · academic year"
                value={[
                  profile.currentSemesterNumber && `Semester ${profile.currentSemesterNumber}`,
                  profile.academicYearLabel,
                ].filter(Boolean).join(' · ')}
              />
            </div>
          </section>

          <div className="student-profile-grid">
            <section aria-labelledby="student-personal-heading" className="student-profile-card">
              <div className="student-profile-card__heading">
                <div>
                  <span className="student-profile-kicker">PERSONAL DETAILS</span>
                  <h2 id="student-personal-heading">Personal information</h2>
                </div>
              </div>

              {isEditing ? (
                <form className="student-profile-form" onSubmit={saveProfile}>
                  {saveError && (
                    <div className="student-profile-error" role="alert">
                      <AlertCircle aria-hidden="true" size={17} />
                      {saveError}
                    </div>
                  )}
                  <label className="student-profile-input">
                    Full name
                    <input
                      aria-invalid={Boolean(fieldErrors.fullName)}
                      autoComplete="name"
                      maxLength={150}
                      onChange={(event) => updateDraft('fullName', event.target.value)}
                      required
                      value={draft.fullName}
                    />
                    {fieldErrors.fullName && <span role="alert">{fieldErrors.fullName}</span>}
                  </label>
                  <div className="student-profile-input">
                    <span>Email address</span>
                    <div className="student-profile-readonly">{profile.email}</div>
                    <small>Email address is managed by your account and cannot be changed here.</small>
                  </div>
                  <label className="student-profile-input">
                    Phone number
                    <input
                      aria-invalid={Boolean(fieldErrors.phone)}
                      autoComplete="tel"
                      maxLength={20}
                      onChange={(event) => updateDraft('phone', event.target.value)}
                      type="tel"
                      value={draft.phone}
                    />
                    {fieldErrors.phone && <span role="alert">{fieldErrors.phone}</span>}
                  </label>
                  <label className="student-profile-input">
                    Date of birth
                    <input
                      aria-invalid={Boolean(fieldErrors.dateOfBirth)}
                      autoComplete="bday"
                      max={today}
                      onChange={(event) => updateDraft('dateOfBirth', event.target.value)}
                      type="date"
                      value={draft.dateOfBirth}
                    />
                    {fieldErrors.dateOfBirth && (
                      <span role="alert">{fieldErrors.dateOfBirth}</span>
                    )}
                  </label>
                  <label className="student-profile-input student-profile-input--wide">
                    Address
                    <textarea
                      aria-invalid={Boolean(fieldErrors.address)}
                      autoComplete="street-address"
                      maxLength={500}
                      onChange={(event) => updateDraft('address', event.target.value)}
                      rows={3}
                      value={draft.address}
                    />
                    {fieldErrors.address && <span role="alert">{fieldErrors.address}</span>}
                  </label>
                  <label className="student-profile-input student-profile-input--wide">
                    Profile picture URL or path
                    <input
                      aria-invalid={Boolean(fieldErrors.profilePicture)}
                      maxLength={512}
                      onChange={(event) => updateDraft('profilePicture', event.target.value)}
                      placeholder="https://... or /images/profile.jpg"
                      type="text"
                      value={draft.profilePicture}
                    />
                    <small>Use an HTTP(S) image URL or a path served by CampusConnect.</small>
                    {fieldErrors.profilePicture && (
                      <span role="alert">{fieldErrors.profilePicture}</span>
                    )}
                  </label>
                  <div className="student-profile-form__actions student-profile-input--wide">
                    <button
                      className="student-profile-button student-profile-button--secondary"
                      disabled={isSaving || isUploadingPicture}
                      onClick={cancelEditing}
                      type="button"
                    >
                      Cancel
                    </button>
                    <button
                      className="student-profile-button student-profile-button--primary"
                      disabled={isSaving || isUploadingPicture}
                      type="submit"
                    >
                      {isSaving ? (
                        <>
                          <LoaderCircle aria-hidden="true" className="spinner" size={16} />
                          Saving...
                        </>
                      ) : (
                        'Save changes'
                      )}
                    </button>
                  </div>
                </form>
              ) : (
                <dl className="student-profile-details">
                  <InfoField label="Full name" value={profile.fullName} />
                  <InfoField label="Email address" value={profile.email} />
                  <InfoField label="Phone number" value={profile.phone} />
                  <InfoField label="Date of birth" value={profile.dateOfBirth} />
                  <InfoField label="Address" value={profile.address} />
                  <div className="student-profile-field">
                    <dt>Profile picture</dt>
                    <dd>{profile.profilePicture ? 'Image set' : 'Not set'}</dd>
                  </div>
                </dl>
              )}
            </section>

            <section aria-labelledby="student-academic-heading" className="student-profile-card">
              <div className="student-profile-card__heading">
                <div>
                  <span className="student-profile-kicker">ACADEMIC RECORD</span>
                  <h2 id="student-academic-heading">Academic information</h2>
                </div>
                <span className="student-profile-readonly-badge">Read only</span>
              </div>
              {profile.studentNumber ? (
                <dl className="student-profile-details">
                  <AcademicField label="Registration number" value={profile.studentNumber} />
                  <AcademicField
                    label="Department"
                    value={profile.departmentName
                      ? `${profile.departmentName}${profile.departmentCode
                        ? ` (${profile.departmentCode})`
                        : ''}`
                      : null}
                  />
                  <AcademicField
                    label="Program"
                    value={profile.programName
                      ? `${profile.programName}${profile.programCode
                        ? ` (${profile.programCode})`
                        : ''}`
                      : null}
                  />
                  <AcademicField label="Program level" value={profile.programLevel} />
                  <AcademicField
                    label="Current semester"
                    value={profile.currentSemesterNumber
                      ? `Semester ${profile.currentSemesterNumber}`
                      : null}
                  />
                  <AcademicField label="Section" value={profile.sectionName} />
                  <AcademicField label="Admission year" value={profile.admissionYear} />
                  <AcademicField label="Academic year" value={profile.academicYearLabel} />
                  <AcademicField
                    label="Term"
                    value={profile.semesterName || profile.termTypeName}
                  />
                </dl>
              ) : (
                <div className="student-profile-academic-empty">
                  <UserRound aria-hidden="true" size={22} />
                  <strong>Academic details are not assigned yet</strong>
                  <span>Your department, program, and registration details will appear here when available.</span>
                </div>
              )}
            </section>
          </div>
        </>
      )}
    </div>
  )
}
