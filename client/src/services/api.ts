import axios from 'axios';
import type { AxiosRequestConfig } from 'axios';

const TOKEN_KEY = 'platform_token';
const REFRESH_TOKEN_KEY = 'platform_refresh_token';

const api = axios.create({
  baseURL: '/api/v1',
  headers: {
    'Content-Type': 'application/json',
  },
});

// Inject Bearer token on every request
api.interceptors.request.use((config) => {
  const token = localStorage.getItem(TOKEN_KEY);
  if (token) {
    config.headers.Authorization = `Bearer ${token}`;
  }
  return config;
});

// --- Token refresh queue ---
let isRefreshing = false;
let failedQueue: { resolve: (token: string) => void; reject: (err: unknown) => void }[] = [];

function processQueue(error: unknown, token: string | null) {
  failedQueue.forEach((p) => {
    if (error) {
      p.reject(error);
    } else {
      p.resolve(token!);
    }
  });
  failedQueue = [];
}

api.interceptors.response.use(
  (response) => response,
  async (error) => {
    const originalRequest = error.config as AxiosRequestConfig & { _retry?: boolean };

    // Extract backend error messages first
    if (error.response?.data?.errors) {
      const messages = error.response.data.errors.map(
        (e: { message: string }) => e.message
      );
      const combined = messages.join('; ');
      console.error('API Error:', combined);
      error.message = combined;
    }

    // On 403 with PASSWORD_EXPIRED code, redirect to change-password
    if (error.response?.status === 403) {
      const errorCode = error.response?.data?.errors?.[0]?.code;
      if (errorCode === 'PASSWORD_EXPIRED') {
        if (window.location.pathname !== '/settings/change-password') {
          window.location.href = '/settings/change-password';
        }
        return Promise.reject(error);
      }
    }

    // On 401, attempt token refresh
    if (error.response?.status === 401 && !originalRequest._retry) {
      const refreshToken = localStorage.getItem(REFRESH_TOKEN_KEY);
      const requestUrl = originalRequest.url || '';

      // Don't attempt refresh for auth endpoints or if no refresh token
      if (!refreshToken || requestUrl.includes('/auth/refresh') || requestUrl.includes('/auth/login')) {
        localStorage.removeItem(TOKEN_KEY);
        localStorage.removeItem(REFRESH_TOKEN_KEY);
        if (window.location.pathname !== '/login') {
          window.location.href = '/login';
        }
        return Promise.reject(error);
      }

      if (isRefreshing) {
        // Queue this request until refresh completes
        return new Promise((resolve, reject) => {
          failedQueue.push({
            resolve: (token: string) => {
              originalRequest.headers = { ...originalRequest.headers, Authorization: `Bearer ${token}` };
              resolve(api(originalRequest));
            },
            reject: (err: unknown) => {
              reject(err);
            },
          });
        });
      }

      originalRequest._retry = true;
      isRefreshing = true;

      try {
        const response = await axios.post('/api/v1/auth/refresh', { refreshToken });
        const newToken = response.data.data.token;
        const newRefreshToken = response.data.data.refreshToken;

        localStorage.setItem(TOKEN_KEY, newToken);
        if (newRefreshToken) {
          localStorage.setItem(REFRESH_TOKEN_KEY, newRefreshToken);
        }

        processQueue(null, newToken);

        // Retry original request with new token
        originalRequest.headers = { ...originalRequest.headers, Authorization: `Bearer ${newToken}` };
        return api(originalRequest);
      } catch (refreshError) {
        processQueue(refreshError, null);
        localStorage.removeItem(TOKEN_KEY);
        localStorage.removeItem(REFRESH_TOKEN_KEY);
        if (window.location.pathname !== '/login') {
          window.location.href = '/login';
        }
        return Promise.reject(refreshError);
      } finally {
        isRefreshing = false;
      }
    }

    return Promise.reject(error);
  }
);

export default api;
