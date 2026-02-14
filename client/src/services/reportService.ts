import api from './api';
import { ApiResponse, ReportRequest, ReportResponse, ReportExecutionResponse } from '../types';

const BASE = '/meta/reports';

export const reportService = {
  list: () =>
    api.get<ApiResponse<ReportResponse[]>>(BASE).then(r => r.data.data),

  get: (id: number) =>
    api.get<ApiResponse<ReportResponse>>(`${BASE}/${id}`).then(r => r.data.data),

  create: (req: ReportRequest) =>
    api.post<ApiResponse<ReportResponse>>(BASE, req).then(r => r.data.data),

  update: (id: number, req: ReportRequest) =>
    api.put<ApiResponse<ReportResponse>>(`${BASE}/${id}`, req).then(r => r.data.data),

  delete: (id: number) =>
    api.delete(`${BASE}/${id}`),

  execute: (id: number, page = 0, size = 50) =>
    api.post<ApiResponse<ReportExecutionResponse>>(`${BASE}/${id}/execute?page=${page}&size=${size}`)
      .then(r => r.data.data),

  exportCsv: (id: number) =>
    api.post(`${BASE}/${id}/export/csv`, null, { responseType: 'blob' })
      .then(r => {
        const url = window.URL.createObjectURL(new Blob([r.data]));
        const link = document.createElement('a');
        link.href = url;
        link.setAttribute('download', `report_${id}.csv`);
        document.body.appendChild(link);
        link.click();
        link.remove();
        window.URL.revokeObjectURL(url);
      }),
};
