import axios from 'axios'

/** Key under which the login token is kept in the browser's localStorage. */
export const TOKEN_KEY = 'token'

/** Error thrown by every API call, with the HTTP status and the server's message. */
export class ApiError extends Error {
  constructor(status, message, data) {
    super(message)
    this.status = status
    this.data = data
  }
}

let unauthorizedHandler = null

/** Lets the auth context decide what happens when a logged-in request gets 401 (token expired). */
export function setUnauthorizedHandler(handler) {
  unauthorizedHandler = handler
}

/**
 * Shared Axios instance. Requests go to /api (forwarded to Spring Boot by Vite in development).
 * A successful call resolves to the `data` field of the server's Result, so callers get the payload
 * directly; a failed call rejects with an ApiError.
 */
export const api = axios.create({ baseURL: '/api', timeout: 15000 })

api.interceptors.request.use((config) => {
  const token = localStorage.getItem(TOKEN_KEY)
  if (token) {
    config.headers.Authorization = `Bearer ${token}`
  }
  return config
})

api.interceptors.response.use(
  (response) => response.config.responseType === 'blob' ? response.data : response.data.data,
  async (error) => {
    const status = error.response?.status ?? 0
    // A 401 on a request that carried a token means the session has expired.
    // (A 401 from the login form itself just means a wrong password.)
    if (status === 401 && error.config?.headers?.Authorization && unauthorizedHandler) {
      unauthorizedHandler()
    }
    let payload = error.response?.data
    if (payload instanceof Blob && payload.type.includes('json')) {
      payload = await payload.text().then(JSON.parse).catch(() => null)
    }
    const fallback = status ? 'The request could not be completed.' : 'Cannot reach the server. Please try again.'
    throw new ApiError(status, payload?.message ?? fallback, payload?.data)
  },
)

/**
 * Opens a protected file (e.g. a proof PDF) in a new tab. The file is fetched with the login token
 * and shown from a temporary blob URL, because a plain link would not send the token.
 */
export async function openProtectedFile(url) {
  // Open the tab right away (inside the click), otherwise the browser may block it as a pop-up.
  const tab = window.open('', '_blank')
  try {
    const response = await axios.get(`/api${url}`, {
      responseType: 'blob',
      headers: { Authorization: `Bearer ${localStorage.getItem(TOKEN_KEY)}` },
    })
    const blobUrl = URL.createObjectURL(response.data)
    if (tab) tab.location.href = blobUrl
    // The tab has loaded the file by then; free the memory a minute later.
    setTimeout(() => URL.revokeObjectURL(blobUrl), 60_000)
  } catch (error) {
    tab?.close()
    const status = error.response?.status ?? 0
    throw new ApiError(status, status === 403 ? 'You do not have access to this file.' : 'The file could not be opened.')
  }
}
