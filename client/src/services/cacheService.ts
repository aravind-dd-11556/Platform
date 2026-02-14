import api from './api';
import type { ApiResponse } from '@/types';
import type { CacheStats } from '@/types';

export const cacheService = {
  async getStats() {
    const { data } = await api.get<ApiResponse<CacheStats>>('/admin/cache/stats');
    return data.data;
  },

  async evictCache(cacheName: string) {
    const { data } = await api.post<ApiResponse<string>>(`/admin/cache/evict/${cacheName}`);
    return data.data;
  },

  async evictAll() {
    const { data } = await api.post<ApiResponse<string>>('/admin/cache/evict-all');
    return data.data;
  },
};
