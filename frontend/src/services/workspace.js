import apiClient from './apiClient.js'

function requireArray(value, label) {
  if (!Array.isArray(value)) {
    throw new Error(`The server returned invalid ${label} data.`)
  }
  return value
}

export async function getAdminDashboard(signal) {
  const response = await apiClient.get('/admin/dashboard', { signal })
  const value = response.data?.data
  if (
    !value ||
    typeof value.totalUsers !== 'number' ||
    typeof value.pendingApprovals !== 'number' ||
    typeof value.activeStudents !== 'number' ||
    typeof value.activeFaculty !== 'number' ||
    typeof value.activeDepartments !== 'number' ||
    typeof value.activeOpportunities !== 'number' ||
    typeof value.publishedAnnouncements !== 'number'
  ) {
    throw new Error('The server returned invalid admin dashboard data.')
  }
  return value
}

export async function getStudentDashboard(signal) {
  const response = await apiClient.get('/student/dashboard', { signal })
  const value = response.data?.data
  if (!value || typeof value.activeFacultyCount !== 'number'
      || typeof value.profileCompletionPercentage !== 'number'
      || typeof value.applicationsByStatus !== 'object') {
    throw new Error('The server returned invalid dashboard data.')
  }
  return value
}

export async function listOpportunities(signal) {
  const response = await apiClient.get('/student/opportunities', { signal })
  return requireArray(response.data?.data, 'opportunity list')
}

export async function searchOpportunities(params = {}, signal) {
  const response = await apiClient.get('/student/opportunities/search', {
    params: {
      search: params.search || undefined,
      category: params.category || undefined,
      departmentId: params.departmentId || undefined,
      location: params.location || undefined,
      workMode: params.workMode || undefined,
      skill: params.skill || undefined,
      paid: params.paid || undefined,
      deadlineStatus: params.deadlineStatus || 'OPEN',
      page: params.page ?? 0,
      size: params.size ?? 12,
    },
    signal,
  })
  const value = response.data?.data
  if (!value || !Array.isArray(value.opportunities)) {
    throw new Error('The server returned invalid opportunity search results.')
  }
  return value
}

export async function applyToOpportunity(opportunityId, coverLetter = '', externalConfirmed = false) {
  await apiClient.post(
    `/student/opportunities/${encodeURIComponent(opportunityId)}/applications`,
    { coverLetter, externalConfirmed },
  )
}

export async function listApplications(signal) {
  const response = await apiClient.get('/student/applications', { signal })
  return requireArray(response.data?.data, 'application list')
}

export async function listMeetings(role, signal) {
  const path = role === 'FACULTY' ? '/faculty/meetings' : '/student/meetings'
  const response = await apiClient.get(path, { signal })
  return requireArray(response.data?.data, 'meeting list')
}

export async function requestMeeting({ slotId, purpose, details }) {
  const response = await apiClient.post('/student/meetings', { slotId, purpose, details })
  if (!response.data?.data?.meetingId) {
    throw new Error('The server returned an invalid meeting request.')
  }
  return response.data.data
}

export async function acceptMeeting(meetingId) {
  const response = await apiClient.post(
    `/faculty/meetings/${encodeURIComponent(meetingId)}/accept`,
  )
  return response.data?.data
}

export async function rejectMeeting(meetingId, responseNote = '') {
  const response = await apiClient.post(
    `/faculty/meetings/${encodeURIComponent(meetingId)}/reject`,
    { responseNote },
  )
  return response.data?.data
}

export async function cancelMeeting(meetingId, role = 'STUDENT', responseNote = '') {
  const path = role === 'FACULTY'
    ? `/faculty/meetings/${encodeURIComponent(meetingId)}/cancel`
    : `/student/meetings/${encodeURIComponent(meetingId)}/cancel`
  const response = await apiClient.post(path, { responseNote })
  return response.data?.data
}

export async function rescheduleMeeting(meetingId, role, { newSlotId, reason = '' }) {
  const path = role === 'FACULTY'
    ? `/faculty/meetings/${encodeURIComponent(meetingId)}/reschedule`
    : `/student/meetings/${encodeURIComponent(meetingId)}/reschedule`
  const response = await apiClient.post(path, { newSlotId, reason })
  return response.data?.data
}
