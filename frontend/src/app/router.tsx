import { createBrowserRouter, Outlet } from 'react-router-dom'

import { LoginPage } from '@/features/auth/pages/LoginPage'
import { RegisterPage } from '@/features/auth/pages/RegisterPage'
import { CompanyApplicantsPage } from '@/features/company/pages/CompanyApplicantsPage'
import { CompanyDashboard } from '@/features/company/pages/CompanyDashboard'
import { CompanyPostingsPage } from '@/features/company/pages/CompanyPostingsPage'
import { CompanyVerificationPage } from '@/features/company/pages/CompanyVerificationPage'
import { CoordinatorDashboard } from '@/features/coordinator/pages/CoordinatorDashboard'
import { CoordinatorProgressPage } from '@/features/coordinator/pages/CoordinatorProgressPage'
import { CoordinatorVerificationPage } from '@/features/coordinator/pages/CoordinatorVerificationPage'
import { NotFoundPage } from '@/features/app/pages/NotFoundPage'
import { NotificationsPage } from '@/features/notifications/pages/NotificationsPage'
import { StudentApplicationsPage } from '@/features/student/pages/StudentApplicationsPage'
import { StudentAttendancePage } from '@/features/student/pages/StudentAttendancePage'
import { StudentDashboard } from '@/features/student/pages/StudentDashboard'
import { StudentOpportunitiesPage } from '@/features/student/pages/StudentOpportunitiesPage'
import { StudentRequirementsPage } from '@/features/student/pages/StudentRequirementsPage'
import { HomeRedirect } from '@/routes/HomeRedirect'
import { ProtectedRoute } from '@/routes/ProtectedRoute'
import { PublicOnly } from '@/routes/PublicOnly'
import { RoleRoute } from '@/routes/RoleRoute'

export const router = createBrowserRouter([
  {
    path: '/',
    element: <HomeRedirect />,
  },
  {
    path: '/login',
    element: (
      <PublicOnly>
        <LoginPage />
      </PublicOnly>
    ),
  },
  {
    path: '/register',
    element: (
      <PublicOnly>
        <RegisterPage />
      </PublicOnly>
    ),
  },
  {
    element: <ProtectedRoute />,
    children: [
      {
        element: <Outlet />,
        children: [
          {
            path: '/student',
            element: (
              <RoleRoute allow="STUDENT">
                <StudentDashboard />
              </RoleRoute>
            ),
          },
          {
            path: '/student/requirements',
            element: (
              <RoleRoute allow="STUDENT">
                <StudentRequirementsPage />
              </RoleRoute>
            ),
          },
          {
            path: '/student/opportunities',
            element: (
              <RoleRoute allow="STUDENT">
                <StudentOpportunitiesPage />
              </RoleRoute>
            ),
          },
          {
            path: '/student/applications',
            element: (
              <RoleRoute allow="STUDENT">
                <StudentApplicationsPage />
              </RoleRoute>
            ),
          },
          {
            path: '/student/notifications',
            element: (
              <RoleRoute allow="STUDENT">
                <NotificationsPage />
              </RoleRoute>
            ),
          },
          {
            path: '/student/attendance',
            element: (
              <RoleRoute allow="STUDENT">
                <StudentAttendancePage />
              </RoleRoute>
            ),
          },
          {
            path: '/company',
            element: (
              <RoleRoute allow="COMPANY">
                <CompanyDashboard />
              </RoleRoute>
            ),
          },
          {
            path: '/company/verification',
            element: (
              <RoleRoute allow="COMPANY">
                <CompanyVerificationPage />
              </RoleRoute>
            ),
          },
          {
            path: '/company/postings',
            element: (
              <RoleRoute allow="COMPANY">
                <CompanyPostingsPage />
              </RoleRoute>
            ),
          },
          {
            path: '/company/applicants',
            element: (
              <RoleRoute allow="COMPANY">
                <CompanyApplicantsPage />
              </RoleRoute>
            ),
          },
          {
            path: '/company/notifications',
            element: (
              <RoleRoute allow="COMPANY">
                <NotificationsPage />
              </RoleRoute>
            ),
          },
          {
            path: '/coordinator',
            element: (
              <RoleRoute allow="COORDINATOR">
                <CoordinatorDashboard />
              </RoleRoute>
            ),
          },
          {
            path: '/coordinator/verification',
            element: (
              <RoleRoute allow="COORDINATOR">
                <CoordinatorVerificationPage />
              </RoleRoute>
            ),
          },
          {
            path: '/coordinator/progress',
            element: (
              <RoleRoute allow="COORDINATOR">
                <CoordinatorProgressPage />
              </RoleRoute>
            ),
          },
        ],
      },
    ],
  },
  {
    path: '*',
    element: <NotFoundPage />,
  },
])
