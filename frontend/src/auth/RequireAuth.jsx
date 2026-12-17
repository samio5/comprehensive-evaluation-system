import { Navigate, Outlet, useLocation } from 'react-router-dom'

import { useAuth } from '@/auth/AuthContext'
import { Spinner } from '@/components/ui/spinner'
import ForbiddenPage from '@/pages/ForbiddenPage'

/**
 * Route guard. Without a login it redirects to /login (remembering the page that was asked for);
 * with `roles` given, other roles see the 403 page. The server checks permissions again on every
 * request, so this only keeps the UI tidy.
 */
export default function RequireAuth({ roles, children }) {
  const { user, loading } = useAuth()
  const location = useLocation()

  if (loading) {
    return (
      <div className="flex min-h-svh items-center justify-center">
        <Spinner className="size-6" />
      </div>
    )
  }
  if (!user) {
    return <Navigate to="/login" replace state={{ from: location }} />
  }
  if (roles && !roles.includes(user.role)) {
    return <ForbiddenPage />
  }
  return children ?? <Outlet />
}
