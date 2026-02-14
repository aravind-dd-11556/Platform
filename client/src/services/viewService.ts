import api from './api';
import type { ApiResponse, ViewDefinition, ViewCreateRequest, ViewUpdateRequest } from '@/types';

export const viewService = {
  async getViews(entityDefinitionId: number) {
    const { data } = await api.get<ApiResponse<ViewDefinition[]>>('/meta/views', {
      params: { entityDefinitionId },
    });
    return data;
  },

  async getView(id: number) {
    const { data } = await api.get<ApiResponse<ViewDefinition>>(`/meta/views/${id}`);
    return data.data;
  },

  async createView(request: ViewCreateRequest) {
    const { data } = await api.post<ApiResponse<ViewDefinition>>('/meta/views', request);
    return data.data;
  },

  async updateView(id: number, request: ViewUpdateRequest) {
    const { data } = await api.put<ApiResponse<ViewDefinition>>(`/meta/views/${id}`, request);
    return data.data;
  },

  async deleteView(id: number) {
    await api.delete(`/meta/views/${id}`);
  },

  async setDefault(id: number) {
    const { data } = await api.put<ApiResponse<ViewDefinition>>(`/meta/views/${id}/default`);
    return data.data;
  },
};
