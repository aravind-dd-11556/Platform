import api from './api';
import {
  ApiResponse,
  PortalCreateRequest,
  PortalUpdateRequest,
  PortalResponse,
  PortalUserRequest,
  PortalUserResponse,
  PortalFeatureRequest,
  PortalFeatureResponse,
} from '../types';

const BASE = '/portals';

export const portalService = {
  // CRUD Operations
  create: (req: PortalCreateRequest) =>
    api.post<ApiResponse<PortalResponse>>(BASE, req).then(r => r.data.data),

  list: () =>
    api.get<ApiResponse<PortalResponse[]>>(BASE).then(r => r.data.data),

  get: (id: number) =>
    api.get<ApiResponse<PortalResponse>>(`${BASE}/${id}`).then(r => r.data.data),

  update: (id: number, req: PortalUpdateRequest) =>
    api.put<ApiResponse<PortalResponse>>(`${BASE}/${id}`, req).then(r => r.data.data),

  delete: (id: number) =>
    api.delete(`${BASE}/${id}`),

  // User Access Management
  grantAccess: (portalId: number, req: PortalUserRequest) =>
    api.post<ApiResponse<PortalUserResponse>>(`${BASE}/${portalId}/users`, req)
      .then(r => r.data.data),

  revokeAccess: (portalId: number, userId: number) =>
    api.delete(`${BASE}/${portalId}/users/${userId}`),

  listUsers: (portalId: number) =>
    api.get<ApiResponse<PortalUserResponse[]>>(`${BASE}/${portalId}/users`)
      .then(r => r.data.data),

  // Feature Management
  enableFeature: (portalId: number, req: PortalFeatureRequest) =>
    api.post<ApiResponse<void>>(`${BASE}/${portalId}/features`, req)
      .then(r => r.data.data),

  disableFeature: (portalId: number, featureCode: string) =>
    api.delete(`${BASE}/${portalId}/features/${featureCode}`),

  listFeatures: (portalId: number) =>
    api.get<ApiResponse<PortalFeatureResponse[]>>(`${BASE}/${portalId}/features`)
      .then(r => r.data.data),
};
