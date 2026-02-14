import api from './api';
import type { ApiResponse, MetaWorkflow, MetaWorkflowCreateRequest, MetaWorkflowUpdateRequest } from '@/types';

export const workflowService = {
  async getWorkflows(page = 0, size = 100, sortBy = 'name', sortDir = 'asc') {
    const { data } = await api.get<ApiResponse<MetaWorkflow[]>>('/meta/workflows', {
      params: { page, size, sortBy, sortDir },
    });
    return data.data;
  },

  async getById(id: number) {
    const { data } = await api.get<ApiResponse<MetaWorkflow>>(`/meta/workflows/${id}`);
    return data.data;
  },

  async create(request: MetaWorkflowCreateRequest) {
    const { data } = await api.post<ApiResponse<MetaWorkflow>>('/meta/workflows', request);
    return data.data;
  },

  async update(id: number, request: MetaWorkflowUpdateRequest) {
    const { data } = await api.put<ApiResponse<MetaWorkflow>>(`/meta/workflows/${id}`, request);
    return data.data;
  },

  async delete(id: number) {
    await api.delete(`/meta/workflows/${id}`);
  },

  async activate(id: number) {
    const { data } = await api.post<ApiResponse<MetaWorkflow>>(`/meta/workflows/${id}/activate`);
    return data.data;
  },

  async deactivate(id: number) {
    const { data } = await api.post<ApiResponse<MetaWorkflow>>(`/meta/workflows/${id}/deactivate`);
    return data.data;
  },

  async createFromTemplate(templateJson: any) {
    const { data} = await api.post<ApiResponse<MetaWorkflow>>('/meta/workflows/from-template', {
      stepsJson: templateJson,
    });
    return data.data;
  },
};
