import apiClient from './apiClient.js'

function requirePage(value, collectionName) {
  if (
    !value ||
    !Array.isArray(value[collectionName]) ||
    !Number.isInteger(value.page) ||
    !Number.isInteger(value.size) ||
    !Number.isInteger(value.totalPages) ||
    typeof value.totalElements !== 'number'
  ) {
    throw new Error('The server returned an invalid faculty profile list.')
  }
  return value
}

function requireProfile(value) {
  if (
    !value ||
    typeof value.userId !== 'number' ||
    typeof value.name !== 'string' ||
    typeof value.email !== 'string' ||
    typeof value.facultyNumber !== 'string' ||
    typeof value.departmentId !== 'number' ||
    typeof value.designation !== 'string' ||
    typeof value.listedInDirectory !== 'boolean' ||
    typeof value.active !== 'boolean' ||
    (value.phone !== null && value.phone !== undefined && typeof value.phone !== 'string') ||
    ['cabinBuilding', 'cabinFloor', 'cabinRoom', 'cabinDescription'].some((field) => (
      value[field] !== null && value[field] !== undefined && typeof value[field] !== 'string'
    )) ||
    (value.professionalExperience !== null &&
      value.professionalExperience !== undefined &&
      typeof value.professionalExperience !== 'string') ||
    (value.profilePicture !== null &&
      value.profilePicture !== undefined &&
      typeof value.profilePicture !== 'string')
  ) {
    throw new Error('The server returned an invalid faculty profile.')
  }
  return value
}

function requireCandidate(value) {
  if (
    !value ||
    typeof value.userId !== 'number' ||
    typeof value.name !== 'string' ||
    typeof value.email !== 'string' ||
    (value.phone !== null && value.phone !== undefined && typeof value.phone !== 'string')
  ) {
    throw new Error('The server returned an invalid faculty account.')
  }
  return value
}

export async function listFacultyProfilesNeedingProvisioning({ page, size, search }, signal) {
  const response = await apiClient.get('/admin/faculty-profiles/pending', {
    params: { page, size, search },
    signal,
  })
  const result = requirePage(response.data?.data, 'candidates')
  return { ...result, candidates: result.candidates.map(requireCandidate) }
}

export async function listProvisionedFacultyProfiles({ page, size, search }, signal) {
  const response = await apiClient.get('/admin/faculty-profiles', {
    params: { page, size, search },
    signal,
  })
  const result = requirePage(response.data?.data, 'profiles')
  return { ...result, profiles: result.profiles.map(requireProfile) }
}

export async function listFacultyDepartments(signal) {
  const response = await apiClient.get('/admin/faculty-profiles/departments', { signal })
  const departments = response.data?.data
  if (!Array.isArray(departments) || departments.some((department) => (
    !department ||
    typeof department.departmentId !== 'number' ||
    typeof department.code !== 'string' ||
    typeof department.name !== 'string'
  ))) {
    throw new Error('The server returned an invalid department list.')
  }
  return departments
}

export async function getAdminFacultyProfile(userId) {
  const response = await apiClient.get(
    `/admin/faculty-profiles/${encodeURIComponent(userId)}`,
  )
  return requireProfile(response.data?.data)
}

export async function createFacultyProfile(userId, profile) {
  const response = await apiClient.post(
    `/admin/faculty-profiles/${encodeURIComponent(userId)}`,
    profile,
  )
  return requireProfile(response.data?.data)
}

export async function updateFacultyProfile(userId, profile) {
  const response = await apiClient.put(
    `/admin/faculty-profiles/${encodeURIComponent(userId)}`,
    profile,
  )
  return requireProfile(response.data?.data)
}

export async function setFacultyProfileActive(userId, active) {
  const response = await apiClient.patch(
    `/admin/faculty-profiles/${encodeURIComponent(userId)}/status`,
    { active },
  )
  return requireProfile(response.data?.data)
}

export async function getMyFacultyProfile(signal) {
  const response = await apiClient.get('/faculty/profile', { signal })
  return requireProfile(response.data?.data)
}

export async function updateMyFacultyProfile(profile) {
  const response = await apiClient.put('/faculty/profile', profile)
  return requireProfile(response.data?.data)
}

export async function listMyFacultyDepartments(signal) {
  const response = await apiClient.get('/faculty/profile/departments', { signal })
  const departments = response.data?.data
  if (!Array.isArray(departments) || departments.some((department) => (
    !department ||
    typeof department.departmentId !== 'number' ||
    typeof department.code !== 'string' ||
    typeof department.name !== 'string'
  ))) {
    throw new Error('The server returned an invalid department list.')
  }
  return departments
}

export async function uploadMyFacultyProfilePicture(file) {
  const formData = new FormData()
  formData.append('file', file)
  const response = await apiClient.post('/faculty/profile/picture', formData, {
    headers: { 'Content-Type': 'multipart/form-data' },
  })
  return requireProfile(response.data?.data)
}

export async function getMyFacultyProfilePicture(signal) {
  const response = await apiClient.get('/faculty/profile/picture', {
    responseType: 'blob',
    signal,
  })
  return response.data
}
