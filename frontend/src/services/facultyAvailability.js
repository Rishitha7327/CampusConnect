import apiClient from './apiClient.js'

function requireAvailabilitySlots(value) {
  if (!Array.isArray(value)) {
    throw new Error('The server returned invalid availability data.')
  }
  return value
}

function requireAvailabilitySlot(value) {
  if (!value || value.slotId === null || value.slotId === undefined) {
    throw new Error('The server returned an invalid availability slot.')
  }
  return value
}

export async function listMyAvailability({ from, to }, signal) {
  const response = await apiClient.get('/faculty/availability', {
    params: { from: from || undefined, to: to || undefined },
    signal,
  })
  return requireAvailabilitySlots(response.data?.data)
}

export async function createAvailabilitySlot(slot) {
  const response = await apiClient.post('/faculty/availability', slot)
  return requireAvailabilitySlot(response.data?.data)
}

export async function updateAvailabilitySlot(slotId, slot) {
  const response = await apiClient.put(
    `/faculty/availability/${encodeURIComponent(slotId)}`,
    slot,
  )
  return requireAvailabilitySlot(response.data?.data)
}

export async function deleteAvailabilitySlot(slotId) {
  await apiClient.delete(`/faculty/availability/${encodeURIComponent(slotId)}`)
}

export async function listFacultyAvailability(facultyId, date, signal) {
  const response = await apiClient.get(
    `/student/faculty/${encodeURIComponent(facultyId)}/availability`,
    { params: { date }, signal },
  )
  return requireAvailabilitySlots(response.data?.data)
}
