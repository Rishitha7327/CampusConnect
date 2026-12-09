import apiClient from './apiClient.js'

function requireAnnouncement(value) {
  if (
    !value ||
    typeof value.announcementId !== 'number' ||
    typeof value.title !== 'string' ||
    typeof value.body !== 'string' ||
    typeof value.priority !== 'string' ||
    typeof value.status !== 'string' ||
    !Array.isArray(value.targetRoles) ||
    !Array.isArray(value.targetDepartmentIds)
  ) {
    throw new Error('The server returned an invalid announcement.')
  }
  return value
}

function requirePage(value) {
  if (
    !value ||
    !Array.isArray(value.announcements) ||
    !Number.isInteger(value.page) ||
    !Number.isInteger(value.size) ||
    !Number.isInteger(value.totalPages) ||
    typeof value.totalElements !== 'number'
  ) {
    throw new Error('The server returned an invalid announcement list.')
  }
  return { ...value, announcements: value.announcements.map(requireAnnouncement) }
}

export async function listAdminAnnouncements(filters, signal) {
  const response = await apiClient.get('/admin/announcements', {
    params: filters,
    signal,
  })
  return requirePage(response.data?.data)
}

export async function listVisibleAnnouncements({ page = 0, size = 20 } = {}, signal) {
  const response = await apiClient.get('/announcements', {
    params: { page, size },
    signal,
  })
  return requirePage(response.data?.data)
}

export async function createAnnouncement(announcement) {
  const response = await apiClient.post('/admin/announcements', announcement)
  return requireAnnouncement(response.data?.data)
}

export async function updateAnnouncement(announcementId, announcement) {
  const response = await apiClient.put(
    `/admin/announcements/${encodeURIComponent(announcementId)}`,
    announcement,
  )
  return requireAnnouncement(response.data?.data)
}

export async function publishAnnouncement(announcementId) {
  const response = await apiClient.post(
    `/admin/announcements/${encodeURIComponent(announcementId)}/publish`,
  )
  return requireAnnouncement(response.data?.data)
}

export async function archiveAnnouncement(announcementId) {
  const response = await apiClient.post(
    `/admin/announcements/${encodeURIComponent(announcementId)}/archive`,
  )
  return requireAnnouncement(response.data?.data)
}
