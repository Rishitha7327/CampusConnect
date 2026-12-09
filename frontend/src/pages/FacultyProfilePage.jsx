import { useEffect, useRef, useState } from 'react'
import {
  AlertCircle,
  Eye,
  LoaderCircle,
  Pencil,
  Save,
  Upload,
  X,
} from 'lucide-react'
import FacultyAvatar from '../components/FacultyAvatar.jsx'
import { getApiErrorMessage, getApiFieldErrors } from '../services/authErrors.js'
import {
  getMyFacultyProfile,
  listMyFacultyDepartments,
  updateMyFacultyProfile,
  uploadMyFacultyProfilePicture,
} from '../services/facultyProfiles.js'

function profileDraft(profile) {
  return {
    departmentId: String(profile.departmentId),
    designation: profile.designation ?? '',
    qualification: profile.qualification ?? '',
    researchInterests: profile.researchInterests ?? '',
    biography: profile.biography ?? '',
    professionalExperience: profile.professionalExperience ?? '',
    listedInDirectory: profile.listedInDirectory,
  }
}

function ProfileField({ label, value, fallback = 'Not provided' }) {
  return (
    <div className="faculty-profile-field">
      <dt>{label}</dt>
      <dd>{value || fallback}</dd>
    </div>
  )
}

function ProfileDetails({ profile, departmentName }) {
  return (
    <div className="faculty-profile-grid">
      <section aria-labelledby="faculty-profile-account-heading" className="faculty-profile-card">
        <div className="faculty-profile-card__heading">
          <div>
            <span className="faculty-profile-kicker">ACCOUNT DETAILS</span>
            <h2 id="faculty-profile-account-heading">Faculty information</h2>
          </div>
          <span className="faculty-profile-readonly">Account managed by administration</span>
        </div>
        <dl className="faculty-profile-details">
          <ProfileField label="Full name" value={profile.name} />
          <ProfileField label="Office email" value={profile.email} />
          <ProfileField label="Office phone" value={profile.phone} />
          <ProfileField label="Faculty number" value={profile.facultyNumber} />
          <ProfileField label="Designation" value={profile.designation} />
          <ProfileField label="Department" value={departmentName} />
          <ProfileField label="Qualification" value={profile.qualification} />
          <ProfileField
            label="Joined on"
            value={profile.joinedOn
              ? new Intl.DateTimeFormat(undefined, { dateStyle: 'medium' })
                .format(new Date(`${profile.joinedOn}T00:00:00`))
              : null}
          />
          <ProfileField
            label="Directory status"
            value={profile.listedInDirectory ? 'Published' : 'Unpublished'}
          />
          <ProfileField
            label="Profile status"
            value={profile.active ? 'Active' : 'Inactive'}
          />
        </dl>
      </section>

      <section aria-labelledby="faculty-profile-about-heading" className="faculty-profile-card">
        <div className="faculty-profile-card__heading">
          <div>
            <span className="faculty-profile-kicker">PROFESSIONAL INFORMATION</span>
            <h2 id="faculty-profile-about-heading">About</h2>
          </div>
        </div>
        <dl className="faculty-profile-details faculty-profile-details--single">
          <ProfileField label="Qualifications" value={profile.qualification} />
          <ProfileField label="Specialization" value={profile.researchInterests} />
          <ProfileField label="Biography" value={profile.biography} />
          <ProfileField label="Professional experience" value={profile.professionalExperience} />
          <ProfileField
            label="Cabin location"
            value={[profile.cabinBuilding, profile.cabinFloor, profile.cabinRoom]
              .filter(Boolean)
              .join(' · ')}
          />
          <ProfileField label="Cabin directions" value={profile.cabinDescription} />
        </dl>
      </section>
    </div>
  )
}

export default function FacultyProfilePage() {
  const [refreshKey, setRefreshKey] = useState(0)
  const [loadState, setLoadState] = useState({
    key: null,
    status: 'loading',
    profile: null,
    error: '',
    code: '',
  })
  const [departments, setDepartments] = useState([])
  const [departmentsError, setDepartmentsError] = useState('')
  const [draft, setDraft] = useState(null)
  const [fieldErrors, setFieldErrors] = useState({})
  const [isEditing, setIsEditing] = useState(false)
  const [isPreviewing, setIsPreviewing] = useState(false)
  const [isSaving, setIsSaving] = useState(false)
  const [isUploadingPicture, setIsUploadingPicture] = useState(false)
  const [pictureError, setPictureError] = useState('')
  const [saveError, setSaveError] = useState('')
  const [notice, setNotice] = useState('')
  const pictureInput = useRef(null)

  useEffect(() => {
    const controller = new AbortController()
    getMyFacultyProfile(controller.signal)
      .then((profile) => {
        setDraft(profileDraft(profile))
        setLoadState({ key: refreshKey, status: 'ready', profile, error: '', code: '' })
      })
      .catch((error) => {
        if (!controller.signal.aborted) {
          setLoadState({
            key: refreshKey,
            status: 'error',
            profile: null,
            error: getApiErrorMessage(
              error,
              error instanceof Error ? error.message : 'Your faculty profile could not be loaded.',
            ),
            code: error.response?.data?.code ?? '',
          })
        }
      })
    return () => controller.abort()
  }, [refreshKey])

  useEffect(() => {
    const controller = new AbortController()
    listMyFacultyDepartments(controller.signal)
      .then(setDepartments)
      .catch((error) => {
        if (!controller.signal.aborted) {
          setDepartmentsError(getApiErrorMessage(
            error,
            error instanceof Error ? error.message : 'Departments could not be loaded.',
          ))
        }
      })
    return () => controller.abort()
  }, [])

  const status = loadState.key === refreshKey ? loadState.status : 'loading'
  const profile = status === 'ready' ? loadState.profile : null
  const error = status === 'error' ? loadState.error : ''
  const missingProfile = loadState.code === 'FACULTY_PROFILE_NOT_FOUND'
  const selectedDepartment = departments.find(
    (department) => String(department.departmentId) === draft?.departmentId,
  )
  const displayedProfile = profile && draft
    ? {
      ...profile,
      ...draft,
      departmentName: selectedDepartment?.name ?? profile.departmentName,
      departmentCode: selectedDepartment?.code ?? profile.departmentCode,
    }
    : profile

  function updateField(field, value) {
    setDraft((current) => ({ ...current, [field]: value }))
    setFieldErrors((current) => ({ ...current, [field]: '' }))
    setSaveError('')
    setNotice('')
  }

  function beginEditing() {
    setDraft(profileDraft(profile))
    setFieldErrors({})
    setSaveError('')
    setNotice('')
    setIsEditing(true)
    setIsPreviewing(false)
  }

  function cancelEditing() {
    setDraft(profileDraft(profile))
    setFieldErrors({})
    setSaveError('')
    setIsEditing(false)
    setIsPreviewing(false)
  }

  async function saveProfile(event) {
    event.preventDefault()
    setFieldErrors({})
    setSaveError('')
    setNotice('')
    setIsSaving(true)
    try {
      const savedProfile = await updateMyFacultyProfile({
        ...draft,
        departmentId: Number(draft.departmentId),
      })
      setDraft(profileDraft(savedProfile))
      setLoadState({
        key: refreshKey,
        status: 'ready',
        profile: savedProfile,
        error: '',
        code: '',
      })
      setIsEditing(false)
      setIsPreviewing(false)
      setNotice('Your faculty profile was saved.')
    } catch (requestError) {
      setFieldErrors(getApiFieldErrors(requestError))
      setSaveError(getApiErrorMessage(
        requestError,
        requestError instanceof Error ? requestError.message : 'Your profile could not be saved.',
      ))
    } finally {
      setIsSaving(false)
    }
  }

  async function uploadPicture(event) {
    const file = event.target.files?.[0]
    event.target.value = ''
    if (!file) return

    setPictureError('')
    setNotice('')
    if (!['image/jpeg', 'image/png'].includes(file.type) || file.size > 5 * 1024 * 1024) {
      setPictureError('Choose a JPEG or PNG image no larger than 5 MB.')
      return
    }

    setIsUploadingPicture(true)
    try {
      const updatedProfile = await uploadMyFacultyProfilePicture(file)
      setLoadState({
        key: refreshKey,
        status: 'ready',
        profile: updatedProfile,
        error: '',
        code: '',
      })
      setNotice('Your profile picture was updated.')
    } catch (requestError) {
      setPictureError(getApiErrorMessage(
        requestError,
        requestError instanceof Error ? requestError.message : 'The picture could not be uploaded.',
      ))
    } finally {
      setIsUploadingPicture(false)
    }
  }

  return (
    <div className="dashboard-page faculty-profile-page">
      <header className="dashboard-page-heading">
        <div>
          <span className="dashboard-overline">FACULTY WORKSPACE</span>
          <h1>Faculty profile</h1>
          <p>Manage your professional information and student-directory visibility.</p>
        </div>
      </header>

      {status === 'loading' && (
        <section aria-live="polite" className="faculty-profile-state">
          <LoaderCircle aria-hidden="true" className="spinner" size={22} />
          <span>Loading your faculty profile...</span>
        </section>
      )}

      {status === 'error' && (
        <section className="faculty-profile-state faculty-profile-state--error" role="alert">
          <AlertCircle aria-hidden="true" size={22} />
          <h2>{missingProfile ? 'Faculty profile not provisioned' : 'Profile unavailable'}</h2>
          <p>
            {missingProfile
              ? 'An administrator must create your faculty profile before you can manage or publish it.'
              : error}
          </p>
          <button
            className="faculty-profile-retry"
            onClick={() => setRefreshKey((current) => current + 1)}
            type="button"
          >
            Try again
          </button>
        </section>
      )}

      {status === 'ready' && profile && displayedProfile && (
        <>
          <section aria-label="Faculty profile header" className="faculty-profile-header">
            <FacultyAvatar faculty={profile} large ownProfile />
            <div className="faculty-profile-header__identity">
              <span className="faculty-profile-kicker">
                {isPreviewing ? 'PROFILE PREVIEW' : 'FACULTY PROFILE'}
              </span>
              <h2>{profile.name}</h2>
              <p>{displayedProfile.designation} · {displayedProfile.departmentName}</p>
            </div>
            <span className="faculty-profile-readonly">
              {displayedProfile.listedInDirectory ? 'Published' : 'Not published'}
            </span>
            {!isEditing && !isPreviewing && (
              <button
                className="admin-user-button admin-user-button--secondary"
                onClick={() => pictureInput.current?.click()}
                type="button"
                disabled={isUploadingPicture}
              >
                {isUploadingPicture
                  ? <LoaderCircle aria-hidden="true" className="spinner" size={15} />
                  : <Upload aria-hidden="true" size={15} />}
                {isUploadingPicture ? 'Uploading...' : 'Update picture'}
              </button>
            )}
            {isPreviewing ? (
              <button
                className="admin-user-button admin-user-button--secondary"
                onClick={() => setIsPreviewing(false)}
                type="button"
              >
                <Pencil aria-hidden="true" size={15} />
                Back to editing
              </button>
            ) : !isEditing ? (
              <button
                className="admin-user-button admin-user-button--primary"
                onClick={beginEditing}
                type="button"
              >
                <Pencil aria-hidden="true" size={15} />
                Edit profile
              </button>
            ) : null}
            <input
              accept="image/jpeg,image/png"
              aria-label="Upload profile picture"
              className="faculty-profile-file-input"
              onChange={uploadPicture}
              ref={pictureInput}
              tabIndex={-1}
              type="file"
            />
          </section>

          {pictureError && (
            <div className="faculty-profile-state faculty-profile-state--error" role="alert">
              <AlertCircle aria-hidden="true" size={17} />
              <span>{pictureError}</span>
            </div>
          )}
          {saveError && (
            <div className="admin-user-alert" role="alert">
              <AlertCircle aria-hidden="true" size={17} />
              {saveError}
            </div>
          )}
          {notice && <div className="admin-user-notice" role="status">{notice}</div>}

          {isPreviewing ? (
            <ProfileDetails
              profile={displayedProfile}
              departmentName={displayedProfile.departmentName}
            />
          ) : isEditing ? (
            <form className="faculty-profile-form faculty-profile-edit-form" onSubmit={saveProfile}>
              {departmentsError && (
                <div className="admin-user-alert faculty-profile-form__wide" role="alert">
                  <AlertCircle aria-hidden="true" size={17} />
                  {departmentsError}
                </div>
              )}
              <label className="faculty-profile-input">
                Department
                <select
                  aria-invalid={Boolean(fieldErrors.departmentId)}
                  onChange={(event) => updateField('departmentId', event.target.value)}
                  required
                  value={draft.departmentId}
                >
                  <option value="">Select department</option>
                  {departments.map((department) => (
                    <option key={department.departmentId} value={department.departmentId}>
                      {department.name} ({department.code})
                    </option>
                  ))}
                </select>
                {fieldErrors.departmentId && <span role="alert">{fieldErrors.departmentId}</span>}
              </label>

              <label className="faculty-profile-input">
                Designation
                <input
                  aria-invalid={Boolean(fieldErrors.designation)}
                  maxLength={100}
                  onChange={(event) => updateField('designation', event.target.value)}
                  required
                  value={draft.designation}
                />
                {fieldErrors.designation && <span role="alert">{fieldErrors.designation}</span>}
              </label>

              <label className="faculty-profile-input">
                Qualifications
                <input
                  aria-invalid={Boolean(fieldErrors.qualification)}
                  maxLength={255}
                  onChange={(event) => updateField('qualification', event.target.value)}
                  value={draft.qualification}
                />
                {fieldErrors.qualification && <span role="alert">{fieldErrors.qualification}</span>}
              </label>

              <label className="faculty-profile-input faculty-profile-form__wide">
                Specialization
                <input
                  aria-invalid={Boolean(fieldErrors.researchInterests)}
                  maxLength={500}
                  onChange={(event) => updateField('researchInterests', event.target.value)}
                  value={draft.researchInterests}
                />
                {fieldErrors.researchInterests && (
                  <span role="alert">{fieldErrors.researchInterests}</span>
                )}
              </label>

              <label className="faculty-profile-input faculty-profile-form__wide">
                Biography
                <textarea
                  aria-invalid={Boolean(fieldErrors.biography)}
                  maxLength={16000}
                  onChange={(event) => updateField('biography', event.target.value)}
                  rows={5}
                  value={draft.biography}
                />
                {fieldErrors.biography && <span role="alert">{fieldErrors.biography}</span>}
              </label>

              <label className="faculty-profile-input faculty-profile-form__wide">
                Professional experience
                <textarea
                  aria-invalid={Boolean(fieldErrors.professionalExperience)}
                  maxLength={16000}
                  onChange={(event) => updateField('professionalExperience', event.target.value)}
                  rows={5}
                  value={draft.professionalExperience}
                />
                {fieldErrors.professionalExperience && (
                  <span role="alert">{fieldErrors.professionalExperience}</span>
                )}
              </label>

              <label className="faculty-profile-checkbox faculty-profile-form__wide">
                <input
                  checked={draft.listedInDirectory}
                  onChange={(event) => updateField('listedInDirectory', event.target.checked)}
                  type="checkbox"
                />
                Publish this profile in the student faculty directory
              </label>
              <p className="faculty-profile-form__wide faculty-profile-publish-help">
                Unpublishing hides your profile from student directory and cabin searches.
              </p>

              <div className="admin-user-dialog__actions faculty-profile-form__wide">
                <button
                  className="admin-user-button admin-user-button--secondary"
                  disabled={isSaving}
                  onClick={cancelEditing}
                  type="button"
                >
                  <X aria-hidden="true" size={15} />
                  Cancel
                </button>
                <button
                  className="admin-user-button admin-user-button--secondary"
                  disabled={isSaving}
                  onClick={() => setIsPreviewing(true)}
                  type="button"
                >
                  <Eye aria-hidden="true" size={15} />
                  Preview profile
                </button>
                <button
                  className="admin-user-button admin-user-button--primary"
                  disabled={isSaving || departments.length === 0 || Boolean(departmentsError)}
                  type="submit"
                >
                  {isSaving
                    ? <LoaderCircle aria-hidden="true" className="spinner" size={15} />
                    : <Save aria-hidden="true" size={15} />}
                  {isSaving ? 'Saving...' : 'Save profile'}
                </button>
              </div>
            </form>
          ) : (
            <ProfileDetails profile={profile} departmentName={profile.departmentName} />
          )}
        </>
      )}
    </div>
  )
}
