import apiClient from './apiClient.js'

function requireDirectoryPage(value) {
  if (
    !value ||
    !Array.isArray(value.faculty) ||
    !Array.isArray(value.departments) ||
    !Array.isArray(value.designations) ||
    value.designations.some((designation) => typeof designation !== 'string') ||
    !Number.isInteger(value.page) ||
    !Number.isInteger(value.size) ||
    !Number.isInteger(value.totalPages) ||
    typeof value.totalElements !== 'number'
  ) {
    throw new Error('The server returned an invalid faculty directory.')
  }
  return value
}

function requireFacultyProfile(value) {
  if (
    !value ||
    value.facultyId === null ||
    value.facultyId === undefined ||
    typeof value.name !== 'string'
  ) {
    throw new Error('The server returned an invalid faculty profile.')
  }
  return value
}

export async function listFaculty({
  page,
  size,
  search,
  departmentId,
  designation,
  hasCabin,
}, signal) {
  const response = await apiClient.get('/student/faculty', {
    params: {
      page,
      size,
      search: search || undefined,
      departmentId: departmentId || undefined,
      designation: designation || undefined,
      hasCabin: hasCabin === null || hasCabin === undefined ? undefined : hasCabin,
    },
    signal,
  })
  return requireDirectoryPage(response.data?.data)
}

export async function getFacultyDirectoryPicture(facultyId, signal) {
  const response = await apiClient.get(
    `/student/faculty/${encodeURIComponent(facultyId)}/picture`,
    { responseType: 'blob', signal },
  )
  return response.data
}

export async function getFacultyProfile(facultyId, signal) {
  const response = await apiClient.get(`/student/faculty/${encodeURIComponent(facultyId)}`, {
    signal,
  })
  return requireFacultyProfile(response.data?.data)
}
