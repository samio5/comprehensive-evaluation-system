import axios from 'axios'

/** Key under which the login token is kept in the browser's localStorage. */
export const TOKEN_KEY = 'token'

/** Error thrown by every API call, with the HTTP status and the server's message. */
export class ApiError extends Error {
  constructor(status, message) {
    super(message)
    this.status = status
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
  (response) => response.data.data,
  (error) => {
    const status = error.response?.status ?? 0
    const message = error.response?.data?.message ?? 'Cannot reach the server. Please try again.'
    // A 401 on a request that carried a token means the session has expired.
    // (A 401 from the login form itself just means a wrong password.)
    if (status === 401 && error.config?.headers?.Authorization && unauthorizedHandler) {
      unauthorizedHandler()
    }
    return Promise.reject(new ApiError(status, message))
  },
)
