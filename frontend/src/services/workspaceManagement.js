import apiClient from './apiClient.js'

function requireArray(value, label) {
  if (!Array.isArray(value)) {
    throw new Error(`The server returned invalid ${label} data.`)
  }
  return value
}

export async function listOpportunityTypes(signal) {
  const response = await apiClient.get('/management/opportunities/types', { signal })
  return requireArray(response.data?.data, 'opportunity types')
}

export async function listManagedOpportunities(signal) {
  const response = await apiClient.get('/management/opportunities', { signal })
  return requireArray(response.data?.data, 'managed opportunities')
}

export async function createOpportunity(opportunity) {
  const response = await apiClient.post('/management/opportunities', opportunity)
  if (!response.data?.data?.opportunityId) {
    throw new Error('The server returned an invalid opportunity.')
  }
  return response.data.data
}

export async function updateOpportunity(opportunityId, opportunity) {
  const response = await apiClient.put(
    `/management/opportunities/${encodeURIComponent(opportunityId)}`,
    opportunity,
  )
  if (!response.data?.data?.opportunityId) {
    throw new Error('The server returned an invalid opportunity.')
  }
  return response.data.data
}

export async function updateOpportunityStatus(opportunityId, active) {
  const response = await apiClient.patch(
    `/management/opportunities/${encodeURIComponent(opportunityId)}/status`,
    { active },
  )
  if (!response.data?.data?.opportunityId) {
    throw new Error('The server returned an invalid opportunity.')
  }
  return response.data.data
}

export async function syncExternalInternships() {
  const response = await apiClient.post('/management/opportunities/sync')
  return response.data?.data
}

export async function listOpportunityApplications(opportunityId, signal) {
  const response = await apiClient.get(
    `/management/opportunities/${encodeURIComponent(opportunityId)}/applications`,
    { signal },
  )
  return requireArray(response.data?.data, 'opportunity applications')
}

export async function updateOpportunityApplication(
  opportunityId,
  applicationId,
  update,
) {
  const response = await apiClient.patch(
    `/management/opportunities/${encodeURIComponent(opportunityId)}/applications/${encodeURIComponent(applicationId)}`,
    update,
  )
  if (!response.data?.data?.applicationId) {
    throw new Error('The server returned an invalid application.')
  }
  return response.data.data
}
