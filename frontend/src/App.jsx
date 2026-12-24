import { lazy, Suspense } from 'react'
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
import CategoriesPage from '@/pages/admin/CategoriesPage'
import ClassesPage from '@/pages/admin/ClassesPage'
import MajorsPage from '@/pages/admin/MajorsPage'
import PeriodsPage from '@/pages/admin/PeriodsPage'
import UsersPage from '@/pages/admin/UsersPage'
import ReviewQueuePage from '@/pages/review/ReviewQueuePage'
import RankingsPage from '@/pages/results/RankingsPage'
import ScoreBreakdownPage from '@/pages/results/ScoreBreakdownPage'
import BaseScoresPage from '@/pages/score-entry/BaseScoresPage'
import DeductionsPage from '@/pages/score-entry/DeductionsPage'
import ApplicationDetailPage from '@/pages/student/ApplicationDetailPage'
import ApplicationFormPage from '@/pages/student/ApplicationFormPage'
import MyApplicationsPage from '@/pages/student/MyApplicationsPage'

const StatisticsPage = lazy(() => import('@/pages/results/StatisticsPage'))

/** Pages that are already built. Every other menu entry shows a placeholder for now. */
const PAGES = {
  '/': HomePage,
  '/applications': MyApplicationsPage,
  '/applications/new': ApplicationFormPage,
  '/review': ReviewQueuePage,
  '/base-scores': BaseScoresPage,
  '/deductions': DeductionsPage,
  '/my-score': ScoreBreakdownPage,
  '/ranking': RankingsPage,
  '/rankings': RankingsPage,
  '/statistics': StatisticsPage,
  '/export': () => <RankingsPage exportOnly />,
  '/admin/majors': MajorsPage,
  '/admin/classes': ClassesPage,
  '/admin/users': UsersPage,
  '/admin/categories': CategoriesPage,
  '/admin/periods': PeriodsPage,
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
                        <Suspense fallback={<p role="status" className="text-sm text-muted-foreground">Loading page…</p>}>
                          {Page ? <Page /> : <PlaceholderPage title={label} description={description} />}
                        </Suspense>
                      </RequireAuth>
                    }
                  />
                )
              })}
              {/* Pages reached from other pages, not from the menu. The server checks access to each application. */}
              <Route path="/applications/:id" element={<ApplicationDetailPage />} />
              <Route path="/rankings/:studentId" element={
                <RequireAuth roles={['ADVISOR', 'ADMIN']}><ScoreBreakdownPage /></RequireAuth>
              } />
              <Route
                path="/applications/:id/edit"
                element={
                  <RequireAuth roles={['STUDENT', 'CLASS_REP']}>
                    <ApplicationFormPage />
                  </RequireAuth>
                }
              />
              <Route path="*" element={<NotFoundPage />} />
            </Route>
          </Route>
        </Routes>
        <Toaster position="top-center" richColors />
      </AuthProvider>
    </BrowserRouter>
  )
}
