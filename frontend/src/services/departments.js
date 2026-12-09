import apiClient from './apiClient.js'

function requireDepartment(value) {
  if (
    !value ||
    !Number.isInteger(value.departmentId) ||
    typeof value.code !== 'string' ||
    typeof value.name !== 'string' ||
    typeof value.active !== 'boolean' ||
    (value.description !== null &&
      value.description !== undefined &&
      typeof value.description !== 'string')
  ) {
    throw new Error('The server returned an invalid department.')
  }
  return value
}

function requireDepartments(value) {
  const departments = value?.data
  if (!Array.isArray(departments)) {
    throw new Error('The server returned an invalid department list.')
  }
  return departments.map(requireDepartment)
}

export async function listManagedDepartments(signal) {
  const response = await apiClient.get('/admin/departments', { signal })
  return requireDepartments(response.data)
}

export async function createDepartment(department) {
  const response = await apiClient.post('/admin/departments', department)
  return requireDepartment(response.data?.data)
}

export async function updateDepartment(departmentId, department) {
  const response = await apiClient.put(
    `/admin/departments/${encodeURIComponent(departmentId)}`,
    department,
  )
  return requireDepartment(response.data?.data)
}

export async function setDepartmentActive(departmentId, active) {
  const response = await apiClient.patch(
    `/admin/departments/${encodeURIComponent(departmentId)}/status`,
    { active },
  )
  return requireDepartment(response.data?.data)
}
