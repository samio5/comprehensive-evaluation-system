import { BrowserRouter, Route, Routes } from 'react-router-dom'

import { AuthProvider } from '@/auth/AuthContext'
import RequireAuth from '@/auth/RequireAuth'
import { Toaster } from '@/components/ui/sonner'
import { MENU } from '@/config/menu'
import AppLayout from '@/layouts/AppLayout'
import HomePage from '@/pages/HomePage'
import LoginPage from '@/pages/LoginPage'
import NotFoundPage from '@/pages/NotFoundPage'
import PlaceholderPage from '@/pages/PlaceholderPage'

/** Pages that are already built. Every other menu entry shows a placeholder for now. */
const PAGES = {
  '/': HomePage,
}

/**
 * Routes: /login is public; everything else needs a login and uses the app layout.
 * Each menu page is guarded with the roles listed for it in config/menu.js.
 */
export default function App() {
  return (
    <BrowserRouter>
      <AuthProvider>
        <Routes>
          <Route path="/login" element={<LoginPage />} />
          <Route element={<RequireAuth />}>
            <Route element={<AppLayout />}>
              {MENU.map(({ path, label, description, roles }) => {
                const Page = PAGES[path]
                return (
                  <Route
                    key={path}
                    path={path}
                    element={
                      <RequireAuth roles={roles}>
                        {Page ? <Page /> : <PlaceholderPage title={label} description={description} />}
                      </RequireAuth>
                    }
                  />
                )
              })}
              <Route path="*" element={<NotFoundPage />} />
            </Route>
          </Route>
        </Routes>
        <Toaster position="top-center" richColors />
      </AuthProvider>
    </BrowserRouter>
  )
}
