import { createBrowserRouter, Outlet } from 'react-router-dom'

import { LoginPage } from '@/features/auth/pages/LoginPage'
import { RegisterPage } from '@/features/auth/pages/RegisterPage'
import { CompanyDashboard } from '@/features/company/pages/CompanyDashboard'
import { CompanyVerificationPage } from '@/features/company/pages/CompanyVerificationPage'
import { CoordinatorDashboard } from '@/features/coordinator/pages/CoordinatorDashboard'
import { CoordinatorVerificationPage } from '@/features/coordinator/pages/CoordinatorVerificationPage'
import { NotFoundPage } from '@/features/app/pages/NotFoundPage'
import { StudentDashboard } from '@/features/student/pages/StudentDashboard'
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
        ],
      },
    ],
  },
  {
    path: '*',
    element: <NotFoundPage />,
  },
])
