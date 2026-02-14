import api from './api';
import type { ApiResponse, ApiKeyCreateRequest, ApiKeyResponse } from '@/types';

export const apiKeyService = {
  async create(request: ApiKeyCreateRequest) {
    const { data } = await api.post<ApiResponse<ApiKeyResponse>>('/api-keys', request);
    return data.data;
  },

  async listMine() {
    const { data } = await api.get<ApiResponse<ApiKeyResponse[]>>('/api-keys');
    return data.data;
  },

  async getById(id: number) {
    const { data } = await api.get<ApiResponse<ApiKeyResponse>>(`/api-keys/${id}`);
    return data.data;
  },

  async revoke(id: number) {
    await api.delete(`/api-keys/${id}`);
  },

  async listAll() {
    const { data } = await api.get<ApiResponse<ApiKeyResponse[]>>('/admin/api-keys');
    return data.data;
  },

  async adminRevoke(id: number) {
    await api.delete(`/admin/api-keys/${id}`);
  },
};
