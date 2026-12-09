export function unreadBadgeLabel(count) {
  if (!Number.isFinite(count) || count <= 0) return ''
  return count > 99 ? '99+' : String(count)
}

export function notificationActionTarget(actionUrl) {
  if (typeof actionUrl !== 'string' || !actionUrl.startsWith('/') || actionUrl.startsWith('//')
      || actionUrl.includes('\\')) {
    return null
  }
  return actionUrl
}

export function notificationDate(createdAt) {
  const value = new Date(createdAt)
  if (Number.isNaN(value.getTime())) return 'Date unavailable'
  return new Intl.DateTimeFormat(undefined, {
    dateStyle: 'medium',
    timeStyle: 'short',
  }).format(value)
}
