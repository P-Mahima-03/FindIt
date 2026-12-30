import React from 'react';
import { BrowserRouter, Routes, Route, Navigate } from 'react-router-dom';
import { AuthProvider, useAuth } from './context/AuthContext';
import { ToastProvider } from './context/ToastContext';
import { getRoleHome } from './api';
import Layout from './components/Layout';
import LandingPage from './pages/LandingPage';
import { LoginPage, RegisterPage } from './pages/AuthPages';
import DashboardPage from './pages/DashboardPage';
import StaffDashboardPage from './pages/StaffDashboardPage';
import ModeratorDashboardPage from './pages/ModeratorDashboardPage';
import AdminPage from './pages/AdminPage';
import ItemsPage from './pages/ItemsPage';
import ReportItemPage from './pages/ReportItemPage';
import ClaimsPage from './pages/ClaimsPage';
import ProfilePage from './pages/ProfilePage';
import SavedReportsPage from './pages/SavedReportsPage';
import MatchesPage from './pages/MatchesPage';
import RecoveryPage from './pages/RecoveryPage';
import NotificationsPage from './pages/NotificationsPage';

function LoadingScreen() {
  return (
    <div className="loading-screen">
      <div className="brand-mark">F</div>
      <span>Loading FindIt...</span>
    </div>
  );
}

function RoleRedirect() {
  const { user, loading } = useAuth();
  if (loading) return <LoadingScreen />;
  if (!user) return <Navigate to="/login" replace />;
  return <Navigate to={getRoleHome(user.role)} replace />;
}

function RoleRoute({ allowedRoles, children }) {
  const { user, loading } = useAuth();
  if (loading) return <LoadingScreen />;
  if (!user) return <Navigate to="/login" replace />;
  if (allowedRoles && !allowedRoles.includes(user.role)) {
    return <Navigate to={getRoleHome(user.role)} replace />;
  }
  return <Layout>{children}</Layout>;
}

function ProtectedRoute({ children }) {
  const { user, loading } = useAuth();
  if (loading) return <LoadingScreen />;
  if (!user) return <Navigate to="/login" replace />;
  return <Layout>{children}</Layout>;
}

function PublicOnlyRoute({ children }) {
  const { user, loading } = useAuth();
  if (loading) return <LoadingScreen />;
  if (user) return <Navigate to={getRoleHome(user.role)} replace />;
  return children;
}

export default function App() {
  return (
    <BrowserRouter>
      <ToastProvider>
        <AuthProvider>
          <Routes>
            <Route path="/" element={<LandingPage />} />
            <Route path="/login" element={<PublicOnlyRoute><LoginPage /></PublicOnlyRoute>} />
            <Route path="/register" element={<PublicOnlyRoute><RegisterPage /></PublicOnlyRoute>} />

            <Route path="/dashboard" element={<RoleRedirect />} />

            {/* 4 Role-Based Dashboards */}
            <Route
              path="/student"
              element={
                <RoleRoute allowedRoles={['STUDENT', 'ADMIN']}>
                  <DashboardPage />
                </RoleRoute>
              }
            />
            <Route
              path="/staff"
              element={
                <RoleRoute allowedRoles={['STAFF', 'ADMIN']}>
                  <StaffDashboardPage />
                </RoleRoute>
              }
            />
            <Route
              path="/moderator"
              element={
                <RoleRoute allowedRoles={['MODERATOR', 'ADMIN']}>
                  <ModeratorDashboardPage />
                </RoleRoute>
              }
            />
            <Route
              path="/admin"
              element={
                <RoleRoute allowedRoles={['ADMIN']}>
                  <AdminPage />
                </RoleRoute>
              }
            />

            {/* Shared Feature Pages */}
            <Route path="/items" element={<ProtectedRoute><ItemsPage /></ProtectedRoute>} />
            <Route path="/notifications" element={<ProtectedRoute><NotificationsPage /></ProtectedRoute>} />
            <Route path="/recovery" element={<ProtectedRoute><RecoveryPage /></ProtectedRoute>} />
            <Route path="/matches" element={<ProtectedRoute><MatchesPage /></ProtectedRoute>} />
            <Route path="/saved" element={<ProtectedRoute><SavedReportsPage /></ProtectedRoute>} />
            <Route path="/my-reports" element={<ProtectedRoute><ItemsPage myOnly /></ProtectedRoute>} />
            <Route
              path="/report"
              element={
                <RoleRoute allowedRoles={['STUDENT', 'STAFF', 'ADMIN']}>
                  <ReportItemPage />
                </RoleRoute>
              }
            />
            <Route path="/claims" element={<ProtectedRoute><ClaimsPage /></ProtectedRoute>} />
            <Route path="/profile" element={<ProtectedRoute><ProfilePage /></ProtectedRoute>} />

            <Route path="*" element={<Navigate to="/" replace />} />
          </Routes>
        </AuthProvider>
      </ToastProvider>
    </BrowserRouter>
  );
}
