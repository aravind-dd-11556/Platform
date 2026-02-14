import api from './api';
import type { ApiResponse } from '@/types';

export interface OqlQueryResponse {
  data: Record<string, unknown>[];
  entityId: number;
  entityName: string;
  page: number;
  pageSize: number;
  total: number;
  hasMore: boolean;
}

export interface OqlValidationResult {
  valid: boolean;
  errors: string[];
}

export interface OqlExplainResult {
  entityId: number;
  entityName: string;
  resolvedFilter: unknown;
  sortBy: string;
  sortDir: string;
  selectedFields: string[];
  page: number;
  size: number;
}

export const oqlService = {
  async executeQuery(query: string) {
    const { data } = await api.post<ApiResponse<OqlQueryResponse>>('/query', { query });
    return data.data;
  },

  async executeBatch(queries: string[]) {
    const { data } = await api.post<ApiResponse<OqlQueryResponse[]>>('/query/batch', { queries });
    return data.data;
  },

  async validateQuery(query: string) {
    const { data } = await api.post<ApiResponse<OqlValidationResult>>('/query/validate', { query });
    return data.data;
  },

  async explainQuery(query: string) {
    const { data } = await api.post<ApiResponse<OqlExplainResult>>('/query/explain', { query });
    return data.data;
  },
};
