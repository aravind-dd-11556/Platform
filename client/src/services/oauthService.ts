import api from './api';
import type {
  ApiResponse, AuthConfig, AuthResponse, OAuthProviderConfig,
  OAuthProviderConfigRequest, OAuthLinkedAccount,
} from '@/types';

export const oauthService = {
  async getAuthConfig() {
    const { data } = await api.get<ApiResponse<AuthConfig>>('/auth/config');
    return data.data;
  },

  async getAuthorizationUrl(provider: string, redirectUri: string) {
    const { data } = await api.get<ApiResponse<{ authorizationUrl: string }>>(
      `/auth/oauth/${provider}/authorize`, { params: { redirectUri } }
    );
    return data.data.authorizationUrl;
  },

  async handleCallback(provider: string, code: string, redirectUri: string, state?: string) {
    const { data } = await api.post<ApiResponse<AuthResponse>>(
      `/auth/oauth/${provider}/callback`, { code, redirectUri, state }
    );
    return data.data;
  },

  async getLinkedAccounts() {
    const { data } = await api.get<ApiResponse<OAuthLinkedAccount[]>>('/oauth/linked-accounts');
    return data.data;
  },

  async linkAccount(provider: string, code: string, redirectUri: string) {
    await api.post(`/oauth/link/${provider}`, { code, redirectUri });
  },

  async unlinkAccount(provider: string) {
    await api.delete(`/oauth/link/${provider}`);
  },

  // Admin
  async listProviders() {
    const { data } = await api.get<ApiResponse<OAuthProviderConfig[]>>('/admin/oauth-providers');
    return data.data;
  },

  async createProvider(request: OAuthProviderConfigRequest) {
    const { data } = await api.post<ApiResponse<OAuthProviderConfig>>('/admin/oauth-providers', request);
    return data.data;
  },

  async updateProvider(id: number, request: OAuthProviderConfigRequest) {
    const { data } = await api.put<ApiResponse<OAuthProviderConfig>>(`/admin/oauth-providers/${id}`, request);
    return data.data;
  },

  async deleteProvider(id: number) {
    await api.delete(`/admin/oauth-providers/${id}`);
  },
};
