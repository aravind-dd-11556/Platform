import { useEffect, useRef } from 'react';
import { useAppDispatch, useAppSelector } from '@/store/hooks';
import { logout, setTokens } from '@/store/authSlice';
import { authService } from '@/services/authService';

/**
 * Parses the JWT payload and returns the `exp` claim (seconds since epoch).
 */
function getTokenExpiry(token: string): number | null {
  try {
    const payload = token.split('.')[1];
    const decoded = JSON.parse(atob(payload));
    return decoded.exp ?? null;
  } catch {
    return null;
  }
}

/**
 * Schedules a token refresh 60 seconds before the access token expires.
 * On failure, dispatches logout.
 */
export function useTokenRefresh() {
  const dispatch = useAppDispatch();
  const { token, isAuthenticated } = useAppSelector((state) => state.auth);
  const timerRef = useRef<ReturnType<typeof setTimeout> | null>(null);

  useEffect(() => {
    if (!isAuthenticated || !token) {
      if (timerRef.current) {
        clearTimeout(timerRef.current);
        timerRef.current = null;
      }
      return;
    }

    const exp = getTokenExpiry(token);
    if (!exp) return;

    const nowSec = Math.floor(Date.now() / 1000);
    // Refresh 60 seconds before expiry, minimum 5 seconds from now
    const refreshInSec = Math.max(exp - nowSec - 60, 5);

    timerRef.current = setTimeout(async () => {
      try {
        const auth = await authService.refreshToken();
        dispatch(setTokens({ token: auth.token }));
      } catch {
        dispatch(logout());
      }
    }, refreshInSec * 1000);

    return () => {
      if (timerRef.current) {
        clearTimeout(timerRef.current);
        timerRef.current = null;
      }
    };
  }, [token, isAuthenticated, dispatch]);
}
