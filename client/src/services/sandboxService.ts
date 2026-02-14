import api from './api';
import {
  ApiResponse,
  SandboxCreateRequest,
  SandboxUpdateRequest,
  SandboxResponse,
  SandboxPromotionRequest,
  SandboxPromotionResponse,
  SandboxCopyRequest,
  SandboxSeedRequest,
  SandboxConfigRequest,
} from '../types';

const BASE = '/sandboxes';

export const sandboxService = {
  // CRUD Operations
  create: (req: SandboxCreateRequest) =>
    api.post<ApiResponse<SandboxResponse>>(BASE, req).then(r => r.data.data),

  list: () =>
    api.get<ApiResponse<SandboxResponse[]>>(BASE).then(r => r.data.data),

  get: (id: number) =>
    api.get<ApiResponse<SandboxResponse>>(`${BASE}/${id}`).then(r => r.data.data),

  update: (id: number, req: SandboxUpdateRequest) =>
    api.put<ApiResponse<SandboxResponse>>(`${BASE}/${id}`, req).then(r => r.data.data),

  delete: (id: number) =>
    api.delete(`${BASE}/${id}`),

  // Sandbox Operations
  copy: (id: number, req: SandboxCopyRequest) =>
    api.post<ApiResponse<SandboxResponse>>(`${BASE}/${id}/copy`, req)
      .then(r => r.data.data),

  seed: (id: number, req: SandboxSeedRequest) =>
    api.post<ApiResponse<void>>(`${BASE}/${id}/seed`, req)
      .then(r => r.data.data),

  reset: (id: number) =>
    api.post<ApiResponse<void>>(`${BASE}/${id}/reset`)
      .then(r => r.data.data),

  // Context Switching
  switchToSandbox: (id: number) =>
    api.post<ApiResponse<void>>(`${BASE}/${id}/switch`)
      .then(r => r.data.data),

  switchToProduction: () =>
    api.post<ApiResponse<void>>(`${BASE}/switch-to-production`)
      .then(r => r.data.data),

  // Promotion
  promote: (id: number, req: SandboxPromotionRequest) =>
    api.post<ApiResponse<SandboxPromotionResponse>>(`${BASE}/${id}/promote`, req)
      .then(r => r.data.data),

  getPromotionHistory: (id: number) =>
    api.get<ApiResponse<SandboxPromotionResponse[]>>(`${BASE}/${id}/promotions`)
      .then(r => r.data.data),

  // Configuration
  getConfig: (id: number) =>
    api.get<ApiResponse<Record<string, string>>>(`${BASE}/${id}/config`)
      .then(r => r.data.data),

  setConfig: (id: number, key: string, req: SandboxConfigRequest) =>
    api.put<ApiResponse<void>>(`${BASE}/${id}/config/${key}`, req)
      .then(r => r.data.data),
};
