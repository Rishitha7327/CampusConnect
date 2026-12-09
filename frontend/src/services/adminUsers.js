import apiClient from './apiClient.js'

const STATUS_ACTIONS = Object.freeze({
  approval: 'ACTIVE',
  rejection: 'REJECTED',
  suspension: 'SUSPENDED',
  reactivation: 'ACTIVE',
})

function requirePageResponse(value) {
  if (
    !value ||
    !Array.isArray(value.users) ||
    !Number.isInteger(value.page) ||
    !Number.isInteger(value.size) ||
    !Number.isInteger(value.totalPages) ||
    typeof value.totalElements !== 'number'
  ) {
    throw new Error('The server returned an invalid user list.')
  }
  return value
}

function requireUserResponse(value) {
  if (
    !value ||
    value.userId === null ||
    value.userId === undefined ||
    typeof value.name !== 'string' ||
    typeof value.email !== 'string' ||
    typeof value.role !== 'string' ||
    typeof value.accountStatus !== 'string'
  ) {
    throw new Error('The server returned an invalid user record.')
  }
  return value
}

export async function listAdminUsers({ page, size, role, accountStatus, search }, signal) {
  const response = await apiClient.get('/admin/users', {
    params: { page, size, role, accountStatus, search },
    signal,
  })
  return requirePageResponse(response.data?.data)
}

export async function getAdminUser(userId) {
  const response = await apiClient.get(`/admin/users/${encodeURIComponent(userId)}`)
  return requireUserResponse(response.data?.data)
}

export async function changeAdminUserStatus(userId, action, reason) {
  const expectedStatus = STATUS_ACTIONS[action]
  if (!expectedStatus) {
    throw new Error('This account action is not supported.')
  }

  const response = await apiClient.post(
    `/admin/users/${encodeURIComponent(userId)}/${action}`,
    { reason: reason?.trim() || null },
  )
  const user = requireUserResponse(response.data?.data)
  if (user.accountStatus !== expectedStatus) {
    throw new Error('The server did not confirm the requested account status.')
  }
  return user
}
