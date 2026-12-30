import apiClient from './apiClient.js'

export async function listChatContacts(signal) {
  const response = await apiClient.get('/messages/contacts', { signal })
  return Array.isArray(response.data?.data) ? response.data.data : []
}

export async function getConversation(otherUserId, signal) {
  const response = await apiClient.get(
    `/messages/conversation/${encodeURIComponent(otherUserId)}`,
    { signal },
  )
  return Array.isArray(response.data?.data) ? response.data.data : []
}

export async function sendChatMessage(payload) {
  const response = await apiClient.post('/messages/send', payload)
  return response.data?.data
}

export async function sendHeartbeat() {
  await apiClient.post('/messages/heartbeat')
}

export async function listGroupMessages(departmentId, signal) {
  const response = await apiClient.get(
    `/messages/groups/${encodeURIComponent(departmentId)}`,
    { signal },
  )
  return Array.isArray(response.data?.data) ? response.data.data : []
}

export async function sendGroupMessage({ departmentId, body, announcement = false }) {
  const response = await apiClient.post('/messages/groups/send', {
    departmentId,
    body,
    announcement,
  })
  return response.data?.data
}
