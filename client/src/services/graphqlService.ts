import api from './api';
import type { ApiResponse } from '@/types';

export const graphqlService = {
  async executeQuery(query: string, variables?: Record<string, unknown>) {
    const { data } = await api.post('/graphql', { query, variables });
    return data;
  },

  async getSchema() {
    const { data } = await api.get<ApiResponse<string>>('/graphql/schema');
    return data.data;
  },

  async refreshSchema() {
    const { data } = await api.post<ApiResponse<string>>('/graphql/refresh-schema');
    return data.data;
  },
};
