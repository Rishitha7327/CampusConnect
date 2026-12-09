import apiClient from './apiClient.js'

function requirePage(value) {
  if (
    !value ||
    !Array.isArray(value.students) ||
    !Number.isInteger(value.page) ||
    !Number.isInteger(value.size) ||
    !Number.isInteger(value.totalPages) ||
    typeof value.totalElements !== 'number'
  ) {
    throw new Error('The server returned an invalid student list.')
  }
  return value
}

function requireStudentSummary(value) {
  if (
    !value ||
    typeof value.userId !== 'number' ||
    typeof value.fullName !== 'string' ||
    typeof value.email !== 'string' ||
    typeof value.accountStatus !== 'string'
  ) {
    throw new Error('The server returned an invalid student record.')
  }
  return value
}

function requireStudentDetails(value) {
  if (
    !value ||
    typeof value.userId !== 'number' ||
    !value.profile ||
    typeof value.profile.fullName !== 'string' ||
    typeof value.profile.email !== 'string'
  ) {
    throw new Error('The server returned invalid student details.')
  }
  return value
}

function requireAcademicProgram(value) {
  if (
    !value ||
    !Number.isInteger(value.programId) ||
    typeof value.name !== 'string' ||
    typeof value.code !== 'string'
  ) {
    throw new Error('The server returned an invalid academic program.')
  }
  return value
}

export async function listAdminStudents(filters, signal) {
  const response = await apiClient.get('/admin/students', { params: filters, signal })
  const page = requirePage(response.data?.data)
  return { ...page, students: page.students.map(requireStudentSummary) }
}

export async function getAdminStudent(userId) {
  const response = await apiClient.get(`/admin/students/${encodeURIComponent(userId)}`)
  return requireStudentDetails(response.data?.data)
}

export async function updateAdminStudent(userId, profile) {
  const response = await apiClient.put(
    `/admin/students/${encodeURIComponent(userId)}`,
    profile,
  )
  return requireStudentDetails(response.data?.data)
}

export async function listStudentAcademicPrograms(departmentId, signal) {
  const response = await apiClient.get('/admin/students/academic-programs', {
    params: { departmentId },
    signal,
  })
  const programs = response.data?.data
  if (!Array.isArray(programs)) {
    throw new Error('The server returned an invalid academic program list.')
  }
  return programs.map(requireAcademicProgram)
}

export async function provisionStudentAcademicProfile(userId, profile) {
  const response = await apiClient.post(
    `/admin/students/${encodeURIComponent(userId)}/academic-profile`,
    profile,
  )
  return requireStudentDetails(response.data?.data)
}
