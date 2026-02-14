import api from './api';
import type { ApiResponse, SearchResultPage } from '@/types';

export const searchService = {
  async search(query: string, page = 0, size = 20, entityId?: number) {
    const { data } = await api.get<ApiResponse<SearchResultPage>>('/search', {
      params: { q: query, page, size, ...(entityId ? { entityId } : {}) },
    });
    return data.data;
  },

  async reindexEntity(entityId: number) {
    const { data } = await api.post<ApiResponse<number>>(`/search/reindex/${entityId}`);
    return data.data;
  },
};
