import api from './api';
import type {
  ApiResponse, OrganizationResponse, OrganizationRequest,
  SiteResponse, SiteRequest,
} from '@/types';

export const organizationService = {
  // Organizations
  async list() {
    const { data } = await api.get<ApiResponse<OrganizationResponse[]>>('/organizations');
    return data.data;
  },

  async get(id: number) {
    const { data } = await api.get<ApiResponse<OrganizationResponse>>(`/organizations/${id}`);
    return data.data;
  },

  async create(request: OrganizationRequest) {
    const { data } = await api.post<ApiResponse<OrganizationResponse>>('/organizations', request);
    return data.data;
  },

  async update(id: number, request: OrganizationRequest) {
    const { data } = await api.put<ApiResponse<OrganizationResponse>>(`/organizations/${id}`, request);
    return data.data;
  },

  async remove(id: number) {
    await api.delete(`/organizations/${id}`);
  },

  // Sites
  async listSites(orgId: number) {
    const { data } = await api.get<ApiResponse<SiteResponse[]>>(`/organizations/${orgId}/sites`);
    return data.data;
  },

  async createSite(orgId: number, request: SiteRequest) {
    const { data } = await api.post<ApiResponse<SiteResponse>>(`/organizations/${orgId}/sites`, request);
    return data.data;
  },

  async updateSite(orgId: number, siteId: number, request: SiteRequest) {
    const { data } = await api.put<ApiResponse<SiteResponse>>(`/organizations/${orgId}/sites/${siteId}`, request);
    return data.data;
  },

  async removeSite(orgId: number, siteId: number) {
    await api.delete(`/organizations/${orgId}/sites/${siteId}`);
  },

  // Members
  async listMembers(orgId: number) {
    const { data } = await api.get<ApiResponse<unknown[]>>(`/organizations/${orgId}/members`);
    return data.data;
  },

  async addMember(orgId: number, userId: number, roleInOrg?: string, siteId?: number) {
    const { data } = await api.post<ApiResponse<unknown>>(`/organizations/${orgId}/members`, {
      userId, roleInOrg, siteId,
    });
    return data.data;
  },

  async removeMember(orgId: number, userId: number) {
    await api.delete(`/organizations/${orgId}/members/${userId}`);
  },
};
