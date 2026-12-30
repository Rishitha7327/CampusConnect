import assert from 'node:assert/strict'
import test from 'node:test'
import { DASHBOARD_CONFIG, getDashboardPath } from './dashboardConfig.js'
import { ROLE_HOME_PATHS } from './roleRoutes.js'

test('each role has a canonical dashboard home matching its dashboard route', () => {
  for (const role of ['ADMIN', 'FACULTY', 'STUDENT']) {
    assert.equal(ROLE_HOME_PATHS[role], getDashboardPath(role))
    assert.equal(ROLE_HOME_PATHS[role], `/${role.toLowerCase()}/dashboard`)
  }
})

test('faculty sidebar links to supported profile, availability, meetings, and announcements pages', () => {
  assert.deepEqual(
    DASHBOARD_CONFIG.FACULTY.sections.map(({ key }) => key),
    ['profile', 'availability', 'meetings', 'opportunities', 'announcements', 'assistant', 'messages', 'classroom'],
  )
  assert.equal(getDashboardPath('FACULTY', 'profile'), '/faculty/profile')
  assert.equal(getDashboardPath('FACULTY', 'availability'), '/faculty/availability')
  assert.equal(getDashboardPath('FACULTY', 'meetings'), '/faculty/meetings')
  assert.equal(getDashboardPath('FACULTY', 'opportunities'), '/faculty/opportunities')
  assert.equal(getDashboardPath('FACULTY', 'announcements'), '/faculty/announcements')
})

test('student and admin workspaces expose their connected modules', () => {
  assert.equal(getDashboardPath('STUDENT', 'announcements'), '/student/announcements')
  assert.equal(getDashboardPath('ADMIN', 'students'), '/admin/students')
  assert.equal(getDashboardPath('ADMIN', 'announcements'), '/admin/announcements')
})
