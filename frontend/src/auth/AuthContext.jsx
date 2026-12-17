import { createContext, useCallback, useContext, useEffect, useMemo, useState } from 'react'
import { toast } from 'sonner'

import { api, setUnauthorizedHandler, TOKEN_KEY } from '@/lib/api'

const AuthContext = createContext(null)

/**
 * Keeps track of the logged-in user for the whole app. On start it restores the session from the
 * saved token by asking the server who the token belongs to.
 */
export function AuthProvider({ children }) {
  const [user, setUser] = useState(null)
  // True until we know whether the saved token is still valid.
  const [loading, setLoading] = useState(() => Boolean(localStorage.getItem(TOKEN_KEY)))

  const logout = useCallback(() => {
    localStorage.removeItem(TOKEN_KEY)
    setUser(null)
  }, [])

  useEffect(() => {
    setUnauthorizedHandler(() => {
      logout()
      toast.error('Your session has expired. Please log in again.')
    })
    if (!localStorage.getItem(TOKEN_KEY)) return
    api
      .get('/auth/me')
      .then(setUser)
      .catch(() => localStorage.removeItem(TOKEN_KEY))
      .finally(() => setLoading(false))
  }, [logout])

  const login = useCallback(async (username, password) => {
    const result = await api.post('/auth/login', { username, password })
    localStorage.setItem(TOKEN_KEY, result.token)
    setUser(result.user)
    return result.user
  }, [])

  const value = useMemo(() => ({ user, loading, login, logout }), [user, loading, login, logout])
  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>
}

/** Returns { user, loading, login, logout } from the nearest AuthProvider. */
export function useAuth() {
  return useContext(AuthContext)
}
