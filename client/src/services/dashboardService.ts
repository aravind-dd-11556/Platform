import api from './api';
import { ApiResponse, DashboardRequest, DashboardResponse, WidgetData } from '../types';

const BASE = '/meta/dashboards';

export const dashboardService = {
  list: () =>
    api.get<ApiResponse<DashboardResponse[]>>(BASE).then(r => r.data.data),

  get: (id: number) =>
    api.get<ApiResponse<DashboardResponse>>(`${BASE}/${id}`).then(r => r.data.data),

  create: (req: DashboardRequest) =>
    api.post<ApiResponse<DashboardResponse>>(BASE, req).then(r => r.data.data),

  update: (id: number, req: DashboardRequest) =>
    api.put<ApiResponse<DashboardResponse>>(`${BASE}/${id}`, req).then(r => r.data.data),

  delete: (id: number) =>
    api.delete(`${BASE}/${id}`),

  getData: (id: number) =>
    api.post<ApiResponse<WidgetData[]>>(`${BASE}/${id}/data`).then(r => r.data.data),
};
