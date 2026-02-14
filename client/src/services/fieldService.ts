import api from './api';
import type { ApiResponse, FieldDefinition, FieldCreateRequest, FieldUpdateRequest } from '@/types';

export const fieldService = {
  async getFields(entityId: number, page = 0, size = 100, sortBy = 'name', sortDir = 'asc') {
    const { data } = await api.get<ApiResponse<FieldDefinition[]>>(
      `/meta/entities/${entityId}/fields`,
      { params: { page, size, sortBy, sortDir } }
    );
    return data;
  },

  async createField(entityId: number, request: FieldCreateRequest) {
    const { data } = await api.post<ApiResponse<FieldDefinition>>(
      `/meta/entities/${entityId}/fields`,
      request
    );
    return data.data;
  },

  async updateField(entityId: number, fieldId: number, request: FieldUpdateRequest) {
    const { data } = await api.put<ApiResponse<FieldDefinition>>(
      `/meta/entities/${entityId}/fields/${fieldId}`,
      request
    );
    return data.data;
  },

  async deleteField(entityId: number, fieldId: number) {
    await api.delete(`/meta/entities/${entityId}/fields/${fieldId}`);
  },
};
