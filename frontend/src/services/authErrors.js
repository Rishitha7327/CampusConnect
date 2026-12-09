export function getApiErrorMessage(error, fallback) {
  const message = error.response?.data?.message
  if (typeof message === 'string' && message.trim()) {
    return message
  }
  if (error.request && !error.response) {
    return 'CampusConnect could not reach the server. Please try again.'
  }
  return fallback
}

export function getApiFieldErrors(error) {
  const details = error.response?.data?.details
  if (!details || typeof details !== 'object' || Array.isArray(details)) {
    return {}
  }
  return Object.fromEntries(
    Object.entries(details).filter(([, message]) => typeof message === 'string'),
  )
}
