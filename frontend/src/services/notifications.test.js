import assert from 'node:assert/strict'
import test from 'node:test'
import { createNotificationService } from './notifications.js'
import { notificationActionTarget, unreadBadgeLabel } from './notificationView.js'

function response(data) {
  return { data: { data } }
}

test('notification API keeps authenticated-user endpoints and validated pagination', async () => {
  const calls = []
  const service = createNotificationService({
    get: async (...args) => {
      calls.push(args)
      return response({ notifications: [], page: 2, size: 20, totalElements: 0, totalPages: 0 })
    },
  })

  const result = await service.list({ page: 2, size: 20 }, 'abort-signal')

  assert.equal(result.page, 2)
  assert.deepEqual(calls, [['/notifications', {
    params: { page: 2, size: 20 },
    signal: 'abort-signal',
  }]])
  assert.equal(JSON.stringify(calls).includes('userId'), false)
})

test('notification actions use IDs and update preference data without accepting incomplete settings', async () => {
  const calls = []
  const preferences = {
    inAppEnabled: true,
    emailEnabled: false,
    meetingEmailsEnabled: true,
    announcementEmailsEnabled: true,
    internshipEmailsEnabled: true,
    academicEmailsEnabled: true,
    accountEmailsEnabled: true,
  }
  const service = createNotificationService({
    patch: async (...args) => {
      calls.push(args)
      return response(2)
    },
    put: async (...args) => {
      calls.push(args)
      return response(preferences)
    },
  })

  await service.markRead(15)
  assert.equal(await service.markAllRead(), 2)
  assert.deepEqual(await service.savePreferences(preferences), preferences)
  await assert.rejects(() => service.savePreferences({ emailEnabled: true }), /invalid notification preferences/)
  assert.deepEqual(calls.slice(0, 2), [
    ['/notifications/15/read'],
    ['/notifications/read-all'],
  ])
  assert.equal(calls[2][0], '/notifications/preferences')
})

test('notification badge and action links handle bounds and reject external destinations', () => {
  assert.equal(unreadBadgeLabel(0), '')
  assert.equal(unreadBadgeLabel(7), '7')
  assert.equal(unreadBadgeLabel(100), '99+')
  assert.equal(notificationActionTarget('/student/meetings/15'), '/student/meetings/15')
  assert.equal(notificationActionTarget('//attacker.example/path'), null)
  assert.equal(notificationActionTarget('https://attacker.example/path'), null)
  assert.equal(notificationActionTarget('/\\attacker.example/path'), null)
})
