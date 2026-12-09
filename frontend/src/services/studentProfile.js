import apiClient from './apiClient.js'

function requireProfileResponse(value) {
  if (
    !value ||
    typeof value.fullName !== 'string' ||
    typeof value.email !== 'string'
  ) {
    throw new Error('The server returned an invalid student profile.')
  }
  return value
}

export async function getStudentProfile(signal) {
  const response = await apiClient.get('/student/profile', { signal })
  return requireProfileResponse(response.data?.data)
}

export async function updateStudentProfile(profile) {
  const response = await apiClient.put('/student/profile', profile)
  return requireProfileResponse(response.data?.data)
}

export async function uploadStudentProfilePicture(file) {
  const formData = new FormData()
  formData.append('file', file)
  const response = await apiClient.post('/student/profile/picture', formData, {
    headers: { 'Content-Type': 'multipart/form-data' },
  })
  return requireProfileResponse(response.data?.data)
}

export async function getStudentProfilePicture() {
  const response = await apiClient.get('/student/profile/picture', {
    responseType: 'blob',
  })
  return response.data
}
