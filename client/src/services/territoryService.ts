import api from './api';
import type { ApiResponse } from '@/types';

export interface TerritoryRequest {
  name: string;
  description?: string;
  parentTerritoryId?: number;
  territoryType?: string;
  territoryCode?: string;
}

export interface TerritoryResponse {
  id: number;
  tenantId: number;
  name: string;
  description?: string;
  parentTerritoryId?: number;
  parentTerritoryName?: string;
  territoryType: string;
  territoryCode?: string;
  status: string;
  assignedUserCount?: number;
  createdAt: string;
  updatedAt: string;
}

export interface TerritoryUserRequest {
  userId: number;
  roleInTerritory?: string;
}

export interface TerritoryUserResponse {
  id: number;
  userId: number;
  username?: string;
  email?: string;
  territoryId: number;
  territoryName?: string;
  roleInTerritory: string;
  assignedAt: string;
}

export const territoryService = {
  async list() {
    const { data } = await api.get<ApiResponse<TerritoryResponse[]>>('/territories');
    return data.data ?? [];
  },
  async listRoots() {
    const { data } = await api.get<ApiResponse<TerritoryResponse[]>>('/territories/roots');
    return data.data ?? [];
  },
  async getById(id: number) {
    const { data } = await api.get<ApiResponse<TerritoryResponse>>(`/territories/${id}`);
    return data.data!;
  },
  async create(req: TerritoryRequest) {
    const { data } = await api.post<ApiResponse<TerritoryResponse>>('/territories', req);
    return data.data!;
  },
  async update(id: number, req: TerritoryRequest) {
    const { data } = await api.put<ApiResponse<TerritoryResponse>>(`/territories/${id}`, req);
    return data.data!;
  },
  async delete(id: number) {
    await api.delete(`/territories/${id}`);
  },
  async getUsers(id: number) {
    const { data } = await api.get<ApiResponse<TerritoryUserResponse[]>>(`/territories/${id}/users`);
    return data.data ?? [];
  },
  async assignUser(id: number, req: TerritoryUserRequest) {
    const { data } = await api.post<ApiResponse<TerritoryUserResponse>>(`/territories/${id}/users`, req);
    return data.data!;
  },
  async removeUser(territoryId: number, userId: number) {
    await api.delete(`/territories/${territoryId}/users/${userId}`);
  },
};
