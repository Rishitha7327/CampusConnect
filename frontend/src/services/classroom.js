import apiClient from './apiClient.js'

export async function listAssignments(signal) {
  const response = await apiClient.get('/classroom/assignments', { signal })
  return Array.isArray(response.data?.data) ? response.data.data : []
}

export async function createAssignment(payload) {
  const response = await apiClient.post('/classroom/assignments', payload)
  return response.data?.data
}

export async function submitAssignment(assignmentId, payload) {
  const response = await apiClient.post(
    `/classroom/assignments/${encodeURIComponent(assignmentId)}/submit`,
    payload,
  )
  return response.data?.data
}

export async function listSubmissions(assignmentId, signal) {
  const response = await apiClient.get(
    `/classroom/assignments/${encodeURIComponent(assignmentId)}/submissions`,
    { signal },
  )
  return Array.isArray(response.data?.data) ? response.data.data : []
}

export async function gradeSubmission(submissionId, { marks, feedback }) {
  const response = await apiClient.post(
    `/classroom/submissions/${encodeURIComponent(submissionId)}/grade`,
    { marks: Number(marks), feedback },
  )
  return response.data?.data
}
