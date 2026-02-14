import api from './api';
import {
  ApiResponse,
  InfrastructureConfigRequest,
  InfrastructureConfigResponse,
} from '../types';

const BASE = '/infrastructure/config';

export const infrastructureService = {
  create: (req: InfrastructureConfigRequest) =>
    api.post<ApiResponse<InfrastructureConfigResponse>>(BASE, req).then(r => r.data.data),

  list: () =>
    api.get<ApiResponse<InfrastructureConfigResponse[]>>(BASE).then(r => r.data.data),

  listByLayer: (layer: string) =>
    api.get<ApiResponse<InfrastructureConfigResponse[]>>(`${BASE}/layer/${layer}`).then(r => r.data.data),

  get: (id: number) =>
    api.get<ApiResponse<InfrastructureConfigResponse>>(`${BASE}/${id}`).then(r => r.data.data),

  update: (id: number, req: InfrastructureConfigRequest) =>
    api.put<ApiResponse<InfrastructureConfigResponse>>(`${BASE}/${id}`, req).then(r => r.data.data),

  remove: (id: number) =>
    api.delete(`${BASE}/${id}`),
};
