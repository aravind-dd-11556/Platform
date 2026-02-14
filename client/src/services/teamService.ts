import api from './api';
import type { ApiResponse } from '@/types';

export interface TeamRequest {
  name: string;
  description?: string;
  teamType?: string;
  ownerUserId?: number;
}

export interface TeamResponse {
  id: number;
  tenantId: number;
  name: string;
  description?: string;
  teamType: string;
  ownerUserId?: number;
  ownerUsername?: string;
  status: string;
  memberCount?: number;
  createdAt: string;
  updatedAt: string;
}

export interface TeamMemberRequest {
  userId: number;
  roleInTeam?: string;
}

export interface TeamMemberResponse {
  id: number;
  userId: number;
  username?: string;
  email?: string;
  teamId: number;
  roleInTeam: string;
  joinedAt: string;
}

export const teamService = {
  async list() {
    const { data } = await api.get<ApiResponse<TeamResponse[]>>('/teams');
    return data.data ?? [];
  },
  async getById(id: number) {
    const { data } = await api.get<ApiResponse<TeamResponse>>(`/teams/${id}`);
    return data.data!;
  },
  async create(req: TeamRequest) {
    const { data } = await api.post<ApiResponse<TeamResponse>>('/teams', req);
    return data.data!;
  },
  async update(id: number, req: TeamRequest) {
    const { data } = await api.put<ApiResponse<TeamResponse>>(`/teams/${id}`, req);
    return data.data!;
  },
  async delete(id: number) {
    await api.delete(`/teams/${id}`);
  },
  async getMembers(id: number) {
    const { data } = await api.get<ApiResponse<TeamMemberResponse[]>>(`/teams/${id}/members`);
    return data.data ?? [];
  },
  async addMember(id: number, req: TeamMemberRequest) {
    const { data } = await api.post<ApiResponse<TeamMemberResponse>>(`/teams/${id}/members`, req);
    return data.data!;
  },
  async removeMember(teamId: number, userId: number) {
    await api.delete(`/teams/${teamId}/members/${userId}`);
  },
};
