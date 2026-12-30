import apiClient from './apiClient.js'

export async function askCampusAssistant({ question, language = 'en' }, signal) {
  const response = await apiClient.post(
    '/assistant/chat',
    { question, language },
    { signal },
  )
  const value = response.data?.data
  if (!value || typeof value.answer !== 'string' || !Array.isArray(value.sources)) {
    throw new Error('The server returned an invalid assistant response.')
  }
  return value
}
