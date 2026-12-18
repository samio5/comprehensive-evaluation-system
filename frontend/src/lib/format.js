/** Formats points with at most two decimals: 3 → "3", 2.5 → "2.5". */
export function formatPoints(value) {
  if (value === null || value === undefined) return '–'
  return String(Number(Number(value).toFixed(2)))
}

/** "2026-12-18 09:15:00" from the server → "2026-12-18 09:15". */
export function formatDateTime(value) {
  return value ? value.replace('T', ' ').slice(0, 16) : ''
}

/** File size in KB or MB. */
export function formatSize(bytes) {
  if (bytes >= 1024 * 1024) return `${(bytes / 1024 / 1024).toFixed(1)} MB`
  return `${Math.max(1, Math.round(bytes / 1024))} KB`
}
