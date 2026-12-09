import apiClient from './apiClient.js'

const PREFERENCE_FIELDS = [
  'inAppEnabled',
  'emailEnabled',
  'meetingEmailsEnabled',
  'announcementEmailsEnabled',
  'internshipEmailsEnabled',
  'academicEmailsEnabled',
  'accountEmailsEnabled',
]

function getData(response, label) {
  const value = response.data?.data
  if (value === undefined || value === null) {
    throw new Error(`The server returned invalid ${label} data.`)
  }
  return value
}

function validatePreferences(value) {
  if (!value || PREFERENCE_FIELDS.some((field) => typeof value[field] !== 'boolean')) {
    throw new Error('The server returned invalid notification preferences.')
  }
  return value
}

export function createNotificationService(client) {
  return {
    async list({ page = 0, size = 20 } = {}, signal) {
      const value = getData(
        await client.get('/notifications', { params: { page, size }, signal }),
        'notification list',
      )
      if (!Array.isArray(value.notifications) || typeof value.totalPages !== 'number') {
        throw new Error('The server returned invalid notification list data.')
      }
      return value
    },

    async unreadCount(signal) {
      const value = getData(await client.get('/notifications/unread-count', { signal }), 'unread count')
      if (!Number.isInteger(value) || value < 0) {
        throw new Error('The server returned an invalid unread notification count.')
      }
      return value
    },

    async markRead(notificationId) {
      await client.patch(`/notifications/${encodeURIComponent(notificationId)}/read`)
    },

    async markAllRead() {
      const value = getData(await client.patch('/notifications/read-all'), 'mark-read result')
      if (!Number.isInteger(value) || value < 0) {
        throw new Error('The server returned an invalid mark-read result.')
      }
      return value
    },

    async remove(notificationId) {
      await client.delete(`/notifications/${encodeURIComponent(notificationId)}`)
    },

    async preferences(signal) {
      return validatePreferences(
        getData(await client.get('/notifications/preferences', { signal }), 'notification preferences'),
      )
    },

    async savePreferences(preferences) {
      validatePreferences(preferences)
      return validatePreferences(
        getData(
          await client.put('/notifications/preferences', preferences),
          'notification preferences',
        ),
      )
    },
  }
}

export default createNotificationService(apiClient)
