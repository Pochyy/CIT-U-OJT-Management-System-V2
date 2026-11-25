import { createBrowserRouter, Outlet } from 'react-router-dom'

import { LoginPage } from '@/features/auth/pages/LoginPage'
import { RegisterPage } from '@/features/auth/pages/RegisterPage'
import { AnnouncementsPage } from '@/features/announcements/pages/AnnouncementsPage'
import { CompanyApplicantsPage } from '@/features/company/pages/CompanyApplicantsPage'
import { CompanyCertificatesPage } from '@/features/company/pages/CompanyCertificatesPage'
import { CompanyDashboard } from '@/features/company/pages/CompanyDashboard'
import { CompanyPostingsPage } from '@/features/company/pages/CompanyPostingsPage'
import { CompanyVerificationPage } from '@/features/company/pages/CompanyVerificationPage'
import { CoordinatorDashboard } from '@/features/coordinator/pages/CoordinatorDashboard'
import { CoordinatorProgressPage } from '@/features/coordinator/pages/CoordinatorProgressPage'
import { CoordinatorVerificationPage } from '@/features/coordinator/pages/CoordinatorVerificationPage'
import { MessagesPage } from '@/features/messaging/pages/MessagesPage'
import { NotFoundPage } from '@/features/app/pages/NotFoundPage'
import { NotificationsPage } from '@/features/notifications/pages/NotificationsPage'
import { StudentApplicationsPage } from '@/features/student/pages/StudentApplicationsPage'
import { StudentAttendancePage } from '@/features/student/pages/StudentAttendancePage'
import { StudentCertificatesPage } from '@/features/student/pages/StudentCertificatesPage'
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
            path: '/student/messages',
            element: (
              <RoleRoute allow="STUDENT">
                <MessagesPage />
              </RoleRoute>
            ),
          },
          {
            path: '/student/announcements',
            element: (
              <RoleRoute allow="STUDENT">
                <AnnouncementsPage />
              </RoleRoute>
            ),
          },
          {
            path: '/student/certificates',
            element: (
              <RoleRoute allow="STUDENT">
                <StudentCertificatesPage />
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
            path: '/company/certificates',
            element: (
              <RoleRoute allow="COMPANY">
                <CompanyCertificatesPage />
              </RoleRoute>
            ),
          },
          {
            path: '/company/messages',
            element: (
              <RoleRoute allow="COMPANY">
                <MessagesPage />
              </RoleRoute>
            ),
          },
          {
            path: '/company/announcements',
            element: (
              <RoleRoute allow="COMPANY">
                <AnnouncementsPage />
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
          {
            path: '/coordinator/messages',
            element: (
              <RoleRoute allow="COORDINATOR">
                <MessagesPage />
              </RoleRoute>
            ),
          },
          {
            path: '/coordinator/announcements',
            element: (
              <RoleRoute allow="COORDINATOR">
                <AnnouncementsPage />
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
