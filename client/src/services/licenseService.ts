import api from './api';
import {
  ApiResponse,
  LicenseCreateRequest,
  LicenseUpdateRequest,
  LicenseResponse,
  LicenseUsageResponse,
  FeatureCheckResponse,
  LicenseFeatureRequest,
} from '../types';

const BASE = '/licenses';

export const licenseService = {
  // CRUD Operations
  create: (req: LicenseCreateRequest) =>
    api.post<ApiResponse<LicenseResponse>>(BASE, req).then(r => r.data.data),

  list: () =>
    api.get<ApiResponse<LicenseResponse[]>>(BASE).then(r => r.data.data),

  get: (id: number) =>
    api.get<ApiResponse<LicenseResponse>>(`${BASE}/${id}`).then(r => r.data.data),

  update: (id: number, req: LicenseUpdateRequest) =>
    api.put<ApiResponse<LicenseResponse>>(`${BASE}/${id}`, req).then(r => r.data.data),

  // License Operations
  activate: (id: number) =>
    api.post<ApiResponse<LicenseResponse>>(`${BASE}/${id}/activate`).then(r => r.data.data),

  suspend: (id: number) =>
    api.post<ApiResponse<LicenseResponse>>(`${BASE}/${id}/suspend`).then(r => r.data.data),

  cancel: (id: number) =>
    api.post<ApiResponse<LicenseResponse>>(`${BASE}/${id}/cancel`).then(r => r.data.data),

  // Usage Tracking
  getUsage: (id: number, startDate?: string, endDate?: string) => {
    const params = new URLSearchParams();
    if (startDate) params.append('start', startDate);
    if (endDate) params.append('end', endDate);
    const query = params.toString() ? `?${params.toString()}` : '';
    return api.get<ApiResponse<LicenseUsageResponse[]>>(`${BASE}/${id}/usage${query}`)
      .then(r => r.data.data);
  },

  // Current Tenant License
  getCurrent: () =>
    api.get<ApiResponse<LicenseResponse>>(`${BASE}/current`).then(r => r.data.data),

  // Feature Management
  listFeatures: () =>
    api.get<ApiResponse<FeatureCheckResponse[]>>(`${BASE}/features`).then(r => r.data.data),

  checkFeature: (featureCode: string) =>
    api.post<ApiResponse<FeatureCheckResponse>>(`${BASE}/features/${featureCode}/check`)
      .then(r => r.data.data),

  enableFeature: (id: number, req: LicenseFeatureRequest) =>
    api.post<ApiResponse<void>>(`${BASE}/${id}/features`, req).then(r => r.data.data),

  disableFeature: (id: number, featureCode: string) =>
    api.delete<ApiResponse<void>>(`${BASE}/${id}/features/${featureCode}`).then(r => r.data.data),
};
