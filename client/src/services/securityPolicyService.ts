import api from './api';
import type { ApiResponse, SecurityPolicy, SecurityPolicyUpdateRequest } from '@/types';

export const securityPolicyService = {
  async getPolicy() {
    const { data } = await api.get<ApiResponse<SecurityPolicy>>('/security-policy');
    return data.data;
  },

  async updatePolicy(request: SecurityPolicyUpdateRequest) {
    const { data } = await api.put<ApiResponse<SecurityPolicy>>('/security-policy', request);
    return data.data;
  },

  async getLoginAttempts(page = 0, size = 50) {
    const { data } = await api.get<ApiResponse<unknown[]>>('/security-policy/login-attempts', {
      params: { page, size },
    });
    return data;
  },
};
