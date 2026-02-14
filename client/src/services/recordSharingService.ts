import api from './api';
import type { ApiResponse, RecordShare, RecordShareRequest } from '@/types';

export const recordSharingService = {
  async getShares(entityId: number, recordId: number): Promise<RecordShare[]> {
    const { data } = await api.get<ApiResponse<RecordShare[]>>(
      `/records/${entityId}/${recordId}/shares`
    );
    return data.data;
  },

  async shareRecord(
    entityId: number,
    recordId: number,
    request: RecordShareRequest
  ): Promise<RecordShare> {
    const { data } = await api.post<ApiResponse<RecordShare>>(
      `/records/${entityId}/${recordId}/shares`,
      request
    );
    return data.data;
  },

  async unshareRecord(
    entityId: number,
    recordId: number,
    shareId: number
  ): Promise<void> {
    await api.delete(`/records/${entityId}/${recordId}/shares/${shareId}`);
  },
};
