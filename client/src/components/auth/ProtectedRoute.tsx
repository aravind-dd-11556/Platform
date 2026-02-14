import { Navigate, Outlet, useLocation } from 'react-router-dom';
import { useAppSelector } from '@/store/hooks';

export default function ProtectedRoute() {
  const { isAuthenticated, passwordExpired } = useAppSelector((state) => state.auth);
  const location = useLocation();

  if (!isAuthenticated) {
    return <Navigate to="/login" replace />;
  }

  // If password is expired, only allow the change-password page
  if (passwordExpired && location.pathname !== '/settings/change-password') {
    return <Navigate to="/settings/change-password" replace />;
  }

  return <Outlet />;
}
