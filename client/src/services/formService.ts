import api from './api';
import { ApiResponse, FormRequest, FormResponse, FormStatsResponse } from '../types';

const BASE = '/meta/forms';

export const formService = {
  list: () =>
    api.get<ApiResponse<FormResponse[]>>(BASE).then(r => r.data.data),

  get: (id: number) =>
    api.get<ApiResponse<FormResponse>>(`${BASE}/${id}`).then(r => r.data.data),

  create: (req: FormRequest) =>
    api.post<ApiResponse<FormResponse>>(BASE, req).then(r => r.data.data),

  update: (id: number, req: FormRequest) =>
    api.put<ApiResponse<FormResponse>>(`${BASE}/${id}`, req).then(r => r.data.data),

  delete: (id: number) =>
    api.delete(`${BASE}/${id}`),

  publish: (id: number) =>
    api.put<ApiResponse<FormResponse>>(`${BASE}/${id}/publish`).then(r => r.data.data),

  unpublish: (id: number) =>
    api.put<ApiResponse<FormResponse>>(`${BASE}/${id}/unpublish`).then(r => r.data.data),

  submit: (id: number, data: Record<string, unknown>) =>
    api.post<ApiResponse<Record<string, unknown>>>(`${BASE}/${id}/submit`, { data }).then(r => r.data.data),

  getResponses: (id: number, page = 0, size = 20) =>
    api.get<ApiResponse<{ content: Record<string, unknown>[]; totalElements: number }>>(`${BASE}/${id}/responses?page=${page}&size=${size}`)
      .then(r => r.data.data),

  getStats: (id: number) =>
    api.get<ApiResponse<FormStatsResponse>>(`${BASE}/${id}/responses/stats`).then(r => r.data.data),

  exportCsv: (id: number) =>
    api.post(`${BASE}/${id}/responses/export`, null, { responseType: 'blob' })
      .then(r => {
        const url = window.URL.createObjectURL(new Blob([r.data]));
        const link = document.createElement('a');
        link.href = url;
        link.setAttribute('download', `form_${id}_responses.csv`);
        document.body.appendChild(link);
        link.click();
        link.remove();
        window.URL.revokeObjectURL(url);
      }),
};
