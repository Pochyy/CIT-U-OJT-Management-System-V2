/* eslint-disable react-refresh/only-export-components */
import { lazy } from 'react'
import { createBrowserRouter, Outlet } from 'react-router-dom'

const LoginPage = lazy(() =>
  import('@/features/auth/pages/LoginPage').then((module) => ({ default: module.LoginPage })),
)
const RegisterPage = lazy(() =>
  import('@/features/auth/pages/RegisterPage').then((module) => ({ default: module.RegisterPage })),
)
const ForgotPasswordPage = lazy(() =>
  import('@/features/auth/pages/ForgotPasswordPage').then((module) => ({
    default: module.ForgotPasswordPage,
  })),
)
const ResetPasswordPage = lazy(() =>
  import('@/features/auth/pages/ResetPasswordPage').then((module) => ({
    default: module.ResetPasswordPage,
  })),
)
const VerifyEmailPage = lazy(() =>
  import('@/features/auth/pages/VerifyEmailPage').then((module) => ({
    default: module.VerifyEmailPage,
  })),
)
const ProfilePage = lazy(() =>
  import('@/features/account/pages/ProfilePage').then((module) => ({
    default: module.ProfilePage,
  })),
)
const SecurityPage = lazy(() =>
  import('@/features/account/pages/SecurityPage').then((module) => ({
    default: module.SecurityPage,
  })),
)
const AnnouncementsPage = lazy(() =>
  import('@/features/announcements/pages/AnnouncementsPage').then((module) => ({
    default: module.AnnouncementsPage,
  })),
)
const CompanyApplicantsPage = lazy(() =>
  import('@/features/company/pages/CompanyApplicantsPage').then((module) => ({
    default: module.CompanyApplicantsPage,
  })),
)
const CompanyCertificatesPage = lazy(() =>
  import('@/features/company/pages/CompanyCertificatesPage').then((module) => ({
    default: module.CompanyCertificatesPage,
  })),
)
const CompanyDashboard = lazy(() =>
  import('@/features/company/pages/CompanyDashboard').then((module) => ({
    default: module.CompanyDashboard,
  })),
)
const CompanyPostingsPage = lazy(() =>
  import('@/features/company/pages/CompanyPostingsPage').then((module) => ({
    default: module.CompanyPostingsPage,
  })),
)
const CompanyVerificationPage = lazy(() =>
  import('@/features/company/pages/CompanyVerificationPage').then((module) => ({
    default: module.CompanyVerificationPage,
  })),
)
const CoordinatorDashboard = lazy(() =>
  import('@/features/coordinator/pages/CoordinatorDashboard').then((module) => ({
    default: module.CoordinatorDashboard,
  })),
)
const CoordinatorProgressPage = lazy(() =>
  import('@/features/coordinator/pages/CoordinatorProgressPage').then((module) => ({
    default: module.CoordinatorProgressPage,
  })),
)
const CoordinatorVerificationPage = lazy(() =>
  import('@/features/coordinator/pages/CoordinatorVerificationPage').then((module) => ({
    default: module.CoordinatorVerificationPage,
  })),
)
const MessagesPage = lazy(() =>
  import('@/features/messaging/pages/MessagesPage').then((module) => ({
    default: module.MessagesPage,
  })),
)
const NotFoundPage = lazy(() =>
  import('@/features/app/pages/NotFoundPage').then((module) => ({ default: module.NotFoundPage })),
)
const NotificationsPage = lazy(() =>
  import('@/features/notifications/pages/NotificationsPage').then((module) => ({
    default: module.NotificationsPage,
  })),
)
const StudentApplicationsPage = lazy(() =>
  import('@/features/student/pages/StudentApplicationsPage').then((module) => ({
    default: module.StudentApplicationsPage,
  })),
)
const StudentAttendancePage = lazy(() =>
  import('@/features/student/pages/StudentAttendancePage').then((module) => ({
    default: module.StudentAttendancePage,
  })),
)
const StudentCertificatesPage = lazy(() =>
  import('@/features/student/pages/StudentCertificatesPage').then((module) => ({
    default: module.StudentCertificatesPage,
  })),
)
const StudentDashboard = lazy(() =>
  import('@/features/student/pages/StudentDashboard').then((module) => ({
    default: module.StudentDashboard,
  })),
)
const StudentOpportunitiesPage = lazy(() =>
  import('@/features/student/pages/StudentOpportunitiesPage').then((module) => ({
    default: module.StudentOpportunitiesPage,
  })),
)
const StudentRequirementsPage = lazy(() =>
  import('@/features/student/pages/StudentRequirementsPage').then((module) => ({
    default: module.StudentRequirementsPage,
  })),
)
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
    path: '/forgot-password',
    element: <ForgotPasswordPage />,
  },
  {
    path: '/reset-password',
    element: <ResetPasswordPage />,
  },
  {
    path: '/verify-email',
    element: <VerifyEmailPage />,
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
            path: '/student/profile',
            element: (
              <RoleRoute allow="STUDENT">
                <ProfilePage />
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
            path: '/company/profile',
            element: (
              <RoleRoute allow="COMPANY">
                <ProfilePage />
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
            path: '/coordinator/profile',
            element: (
              <RoleRoute allow="COORDINATOR">
                <ProfilePage />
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
          {
            path: '/settings',
            element: <SecurityPage />,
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
