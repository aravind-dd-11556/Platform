import api from './api';
import type { ApiResponse, EntityDefinition, EntityCreateRequest, EntityUpdateRequest } from '@/types';

export const entityService = {
  async getEntities(page = 0, size = 100, sortBy = 'name', sortDir = 'asc') {
    const { data } = await api.get<ApiResponse<EntityDefinition[]>>('/meta/entities', {
      params: { page, size, sortBy, sortDir },
    });
    return data;
  },

  async getEntity(id: number) {
    const { data } = await api.get<ApiResponse<EntityDefinition>>(`/meta/entities/${id}`);
    return data.data;
  },

  async createEntity(request: EntityCreateRequest) {
    const { data } = await api.post<ApiResponse<EntityDefinition>>('/meta/entities', request);
    return data.data;
  },

  async updateEntity(id: number, request: EntityUpdateRequest) {
    const { data } = await api.put<ApiResponse<EntityDefinition>>(`/meta/entities/${id}`, request);
    return data.data;
  },

  async deleteEntity(id: number) {
    await api.delete(`/meta/entities/${id}`);
  },
};
