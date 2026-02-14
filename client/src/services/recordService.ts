import api from './api';
import type { ApiResponse, RecordData } from '@/types';

export const recordService = {
  async getRecords(
    entityId: number,
    page = 0,
    size = 20,
    sortBy = 'id',
    sortDir = 'asc',
    filter?: string,
    viewId?: number,
    q?: string
  ) {
    const { data } = await api.get<ApiResponse<RecordData[]>>(`/records/${entityId}`, {
      params: {
        page, size, sortBy, sortDir,
        ...(filter ? { filter } : {}),
        ...(viewId ? { viewId } : {}),
        ...(q ? { q } : {}),
      },
    });
    return data;
  },

  async getRecord(entityId: number, recordId: number) {
    const { data } = await api.get<ApiResponse<RecordData>>(`/records/${entityId}/${recordId}`);
    return data.data;
  },

  async createRecord(entityId: number, fields: Record<string, unknown>) {
    const { data } = await api.post<ApiResponse<RecordData>>(`/records/${entityId}`, fields);
    return data.data;
  },

  async updateRecord(entityId: number, recordId: number, fields: Record<string, unknown>) {
    const { data } = await api.put<ApiResponse<RecordData>>(
      `/records/${entityId}/${recordId}`,
      fields
    );
    return data.data;
  },

  async deleteRecord(entityId: number, recordId: number) {
    await api.delete(`/records/${entityId}/${recordId}`);
  },
};
