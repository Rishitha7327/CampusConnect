import apiClient from './apiClient.js'

export async function analyzePlacementProfile(
  { resumeText, skills, cgpa, fileBase64, fileMimeType, fileName },
  signal,
) {
  const response = await apiClient.post(
    '/student/placement/analyze',
    {
      resumeText: resumeText || '',
      skills: skills || '',
      cgpa: cgpa === '' || cgpa == null ? null : Number(cgpa),
      fileBase64: fileBase64 || null,
      fileMimeType: fileMimeType || null,
      fileName: fileName || null,
    },
    { signal },
  )
  const value = response.data?.data
  if (!value || !Array.isArray(value.recommendations)) {
    throw new Error('The server returned invalid placement analysis results.')
  }
  return value
}
