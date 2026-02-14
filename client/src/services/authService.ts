import api from './api';
import type { ApiResponse, AuthResponse, LoginRequest, RegisterRequest, UserInfo } from '@/types';

const TOKEN_KEY = 'platform_token';
const REFRESH_TOKEN_KEY = 'platform_refresh_token';

export const authService = {
  async login(request: LoginRequest): Promise<AuthResponse> {
    const response = await api.post<ApiResponse<AuthResponse>>('/auth/login', request);
    const auth = response.data.data;
    // Don't store token if MFA is required (it's a challenge token)
    if (!auth.mfaRequired) {
      localStorage.setItem(TOKEN_KEY, auth.token);
      if (auth.refreshToken) {
        localStorage.setItem(REFRESH_TOKEN_KEY, auth.refreshToken);
      }
    }
    return auth;
  },

  async verifyMfa(mfaToken: string, code: string): Promise<AuthResponse> {
    const response = await api.post<ApiResponse<AuthResponse>>('/auth/mfa/verify', {
      mfaToken, code,
    });
    const auth = response.data.data;
    localStorage.setItem(TOKEN_KEY, auth.token);
    if (auth.refreshToken) {
      localStorage.setItem(REFRESH_TOKEN_KEY, auth.refreshToken);
    }
    return auth;
  },

  async register(request: RegisterRequest): Promise<AuthResponse> {
    const response = await api.post<ApiResponse<AuthResponse>>('/auth/register', request);
    const auth = response.data.data;
    localStorage.setItem(TOKEN_KEY, auth.token);
    if (auth.refreshToken) {
      localStorage.setItem(REFRESH_TOKEN_KEY, auth.refreshToken);
    }
    return auth;
  },

  async refreshToken(): Promise<AuthResponse> {
    const refreshToken = localStorage.getItem(REFRESH_TOKEN_KEY);
    if (!refreshToken) {
      throw new Error('No refresh token available');
    }
    const response = await api.post<ApiResponse<AuthResponse>>('/auth/refresh', { refreshToken });
    const auth = response.data.data;
    localStorage.setItem(TOKEN_KEY, auth.token);
    if (auth.refreshToken) {
      localStorage.setItem(REFRESH_TOKEN_KEY, auth.refreshToken);
    }
    return auth;
  },

  async changePassword(oldPassword: string, newPassword: string): Promise<void> {
    await api.post('/auth/change-password', { oldPassword, newPassword });
  },

  async getMe(): Promise<UserInfo> {
    const response = await api.get<ApiResponse<UserInfo>>('/auth/me');
    return response.data.data;
  },

  getToken(): string | null {
    return localStorage.getItem(TOKEN_KEY);
  },

  logout(): void {
    // Fire-and-forget server-side logout to revoke refresh tokens
    const refreshToken = localStorage.getItem(REFRESH_TOKEN_KEY);
    if (refreshToken) {
      api.post('/auth/logout').catch(() => {});
    }
    localStorage.removeItem(TOKEN_KEY);
    localStorage.removeItem(REFRESH_TOKEN_KEY);
  },
};
