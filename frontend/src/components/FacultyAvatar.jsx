import { useEffect, useState } from 'react'
import { UserRound } from 'lucide-react'
import {
  getFacultyDirectoryPicture,
} from '../services/facultyDirectory.js'
import { getMyFacultyProfilePicture } from '../services/facultyProfiles.js'

function safePictureSource(value) {
  if (
    typeof value !== 'string' ||
    !value.trim() ||
    value.startsWith('//') ||
    value.includes('\\')
  ) {
    return null
  }
  try {
    const url = new URL(value, window.location.origin)
    return url.protocol === 'http:' || url.protocol === 'https:' ? url.href : null
  } catch {
    return null
  }
}

function nameInitials(name) {
  return name
    .split(/\s+/)
    .filter(Boolean)
    .slice(0, 2)
    .map((part) => part[0])
    .join('')
    .toUpperCase()
}

export default function FacultyAvatar({ faculty, large = false, ownProfile = false }) {
  const [loadedPicture, setLoadedPicture] = useState({ value: null, source: null })
  const [failedPicture, setFailedPicture] = useState(null)
  const picture = faculty.profilePicture
  const className = `faculty-avatar${large ? ' faculty-avatar--large' : ''}`
  const pictureEndpoint = ownProfile
    ? '/api/v1/faculty/profile/picture'
    : `/api/v1/student/faculty/${faculty.facultyId}/picture`
  const needsAuthenticatedFetch = picture === pictureEndpoint
  const source = needsAuthenticatedFetch
    ? loadedPicture.value === picture ? loadedPicture.source : null
    : safePictureSource(picture)

  useEffect(() => {
    if (!needsAuthenticatedFetch) return undefined

    const controller = new AbortController()
    let active = true
    let objectUrl = null
    const getPicture = ownProfile
      ? getMyFacultyProfilePicture
      : (signal) => getFacultyDirectoryPicture(faculty.facultyId, signal)

    getPicture(controller.signal)
      .then((image) => {
        objectUrl = URL.createObjectURL(image)
        if (active) {
          setLoadedPicture({ value: picture, source: objectUrl })
        } else {
          URL.revokeObjectURL(objectUrl)
        }
      })
      .catch(() => {
        if (active) setFailedPicture(picture)
      })

    return () => {
      active = false
      controller.abort()
      if (objectUrl) URL.revokeObjectURL(objectUrl)
    }
  }, [faculty.facultyId, needsAuthenticatedFetch, ownProfile, picture])

  if (!source || failedPicture === picture) {
    return (
      <span aria-hidden="true" className={`${className} faculty-avatar--fallback`}>
        {nameInitials(faculty.name) || <UserRound size={large ? 34 : 24} />}
      </span>
    )
  }

  return (
    <img
      alt={`${faculty.name}'s profile`}
      className={className}
      onError={() => setFailedPicture(picture)}
      src={source}
    />
  )
}
