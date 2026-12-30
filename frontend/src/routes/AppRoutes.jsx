import { lazy, Suspense } from 'react'
import { createBrowserRouter, Navigate, RouterProvider } from 'react-router-dom'
import AppLayout from '../layouts/AppLayout.jsx'
import DashboardLayout from '../layouts/DashboardLayout.jsx'
import AdminApprovalsPage from '../pages/AdminApprovalsPage.jsx'
import AdminAnnouncementsPage from '../pages/AdminAnnouncementsPage.jsx'
import AdminDashboardPage from '../pages/AdminDashboardPage.jsx'
import AdminDepartmentManagementPage from '../pages/AdminDepartmentManagementPage.jsx'
import AdminFacultyManagementPage from '../pages/AdminFacultyManagementPage.jsx'
import AdminStudentManagementPage from '../pages/AdminStudentManagementPage.jsx'
import AnnouncementsPage from '../pages/AnnouncementsPage.jsx'
import DashboardOverviewPage from '../pages/DashboardOverviewPage.jsx'
import DashboardSectionPage from '../pages/DashboardSectionPage.jsx'
import AdminUserManagementPage from '../pages/AdminUserManagementPage.jsx'
import EmailVerificationPage from '../pages/EmailVerificationPage.jsx'
import ForgotPasswordPage from '../pages/ForgotPasswordPage.jsx'
import FacultyAvailabilityPage from '../pages/FacultyAvailabilityPage.jsx'
import FacultyCabinLocationsPage from '../pages/FacultyCabinLocationsPage.jsx'
import FacultyDirectoryPage from '../pages/FacultyDirectoryPage.jsx'
import FacultyProfilePage from '../pages/FacultyProfilePage.jsx'
import FacultyDashboardPage from '../pages/FacultyDashboardPage.jsx'
import HomePage from '../pages/HomePage.jsx'
import LoginPage from '../pages/LoginPage.jsx'
import NotFoundPage from '../pages/NotFoundPage.jsx'
import NotificationsPage from '../pages/NotificationsPage.jsx'
import NotificationPreferencesPage from '../pages/NotificationPreferencesPage.jsx'
import RegistrationPage from '../pages/RegistrationPage.jsx'
import ResetPasswordPage from '../pages/ResetPasswordPage.jsx'
import StudentProfilePage from '../pages/StudentProfilePage.jsx'
import StudentFacultyAvailabilityPage from '../pages/StudentFacultyAvailabilityPage.jsx'
import StudentDashboardPage from '../pages/StudentDashboardPage.jsx'
import OpportunitiesPage from '../pages/OpportunitiesPage.jsx'
import OpportunityManagementPage from '../pages/OpportunityManagementPage.jsx'
import ApplicationsPage from '../pages/ApplicationsPage.jsx'
import MeetingsPage from '../pages/MeetingsPage.jsx'
import { DASHBOARD_CONFIG } from './dashboardConfig.js'
import { GuestOnly, RequireRole } from './RouteGuards.jsx'

const CampusAssistantPage = lazy(() => import('../pages/CampusAssistantPage.jsx'))
const PlacementPortalPage = lazy(() => import('../pages/PlacementPortalPage.jsx'))
const MessagingPage = lazy(() => import('../pages/MessagingPage.jsx'))
const ClassroomPage = lazy(() => import('../pages/ClassroomPage.jsx'))

function withSuspense(element) {
  return <Suspense fallback={<div className="dashboard-page">Loading...</div>}>{element}</Suspense>
}

function dashboardSectionElement(role, key) {
  if (key === 'assistant') return withSuspense(<CampusAssistantPage />)
  if (key === 'messages') return withSuspense(<MessagingPage />)
  if (key === 'classroom') return withSuspense(<ClassroomPage />)
  if (role === 'STUDENT' && key === 'placement') return withSuspense(<PlacementPortalPage />)
  if (role === 'ADMIN' && key === 'users') return <AdminUserManagementPage />
  if (role === 'ADMIN' && key === 'students') return <AdminStudentManagementPage />
  if (role === 'ADMIN' && key === 'announcements') return <AdminAnnouncementsPage />
  if (role === 'ADMIN' && key === 'faculty') return <AdminFacultyManagementPage />
  if (role === 'ADMIN' && key === 'departments') return <AdminDepartmentManagementPage />
  if (role === 'ADMIN' && key === 'approvals') return <AdminApprovalsPage />
  if ((role === 'ADMIN' || role === 'FACULTY') && key === 'opportunities') {
    return <OpportunityManagementPage />
  }
  if (role === 'STUDENT' && key === 'profile') return <StudentProfilePage />
  if (role === 'FACULTY' && key === 'profile') return <FacultyProfilePage />
  if (role === 'FACULTY' && key === 'availability') return <FacultyAvailabilityPage />
  if (role === 'STUDENT' && key === 'faculty') return <FacultyDirectoryPage />
  if (role === 'STUDENT' && key === 'cabins') return <FacultyCabinLocationsPage />
  if (role === 'STUDENT' && key === 'availability') return <StudentFacultyAvailabilityPage />
  if (role === 'STUDENT' && key === 'opportunities') return <OpportunitiesPage />
  if (role === 'STUDENT' && key === 'placement') return <PlacementPortalPage />
  if (role === 'STUDENT' && key === 'applications') return <ApplicationsPage />
  if ((role === 'STUDENT' && key === 'communication') || (role === 'FACULTY' && key === 'meetings')) {
    return <MeetingsPage />
  }
  if ((role === 'STUDENT' || role === 'FACULTY') && key === 'announcements') {
    return <AnnouncementsPage />
  }
  return <DashboardSectionPage role={role} sectionKey={key} />
}

function dashboardRoute(role) {
  return {
    path: role.toLowerCase(),
    element: (
      <RequireRole role={role}>
        <DashboardLayout role={role} />
      </RequireRole>
    ),
    children: [
      { index: true, element: <Navigate replace to="dashboard" /> },
      {
        path: 'dashboard',
        element: role === 'ADMIN'
          ? <AdminDashboardPage />
          : role === 'FACULTY'
            ? <FacultyDashboardPage />
            : role === 'STUDENT'
              ? <StudentDashboardPage />
              : <DashboardOverviewPage role={role} />,
      },
      { path: 'notifications', element: <NotificationsPage /> },
      { path: 'notification-preferences', element: <NotificationPreferencesPage /> },
      { path: 'assistant', element: withSuspense(<CampusAssistantPage />) },
      ...(role === 'STUDENT'
        ? [
            { path: 'profile', element: <StudentProfilePage /> },
            { path: 'applications', element: <ApplicationsPage /> },
            { path: 'placement', element: withSuspense(<PlacementPortalPage />) },
          ]
        : []),
      ...DASHBOARD_CONFIG[role].sections.map(({ key }) => ({
        path: key,
        element: dashboardSectionElement(role, key),
      })),
    ],
  }
}

const router = createBrowserRouter([
  {
    path: '/verify-email',
    element: <EmailVerificationPage />,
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
    path: '/login',
    element: (
      <GuestOnly>
        <LoginPage />
      </GuestOnly>
    ),
  },
  {
    path: '/register',
    element: (
      <GuestOnly>
        <RegistrationPage />
      </GuestOnly>
    ),
  },
  {
    ...dashboardRoute('ADMIN'),
  },
  {
    ...dashboardRoute('FACULTY'),
  },
  {
    ...dashboardRoute('STUDENT'),
  },
  {
    path: '/',
    element: <AppLayout />,
    children: [
      { index: true, element: <HomePage /> },
      { path: '*', element: <NotFoundPage /> },
    ],
  },
])

export default function AppRoutes() {
  return <RouterProvider router={router} />
}
