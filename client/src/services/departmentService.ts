import api from './api';
import type { ApiResponse } from '@/types';

export interface DepartmentRequest {
  name: string;
  description?: string;
  parentDepartmentId?: number;
  managerUserId?: number;
  departmentCode?: string;
}

export interface DepartmentResponse {
  id: number;
  tenantId: number;
  name: string;
  description?: string;
  parentDepartmentId?: number;
  parentDepartmentName?: string;
  managerUserId?: number;
  managerUsername?: string;
  departmentCode?: string;
  status: string;
  memberCount?: number;
  children?: DepartmentResponse[];
  createdAt: string;
  updatedAt: string;
}

export interface DepartmentMemberRequest {
  userId: number;
  roleInDept?: string;
  isPrimary?: boolean;
}

export interface DepartmentMemberResponse {
  id: number;
  userId: number;
  username?: string;
  email?: string;
  departmentId: number;
  departmentName?: string;
  roleInDept: string;
  isPrimary: boolean;
  assignedAt: string;
}

export const departmentService = {
  async list() {
    const { data } = await api.get<ApiResponse<DepartmentResponse[]>>('/departments');
    return data.data ?? [];
  },
  async listRoots() {
    const { data } = await api.get<ApiResponse<DepartmentResponse[]>>('/departments/roots');
    return data.data ?? [];
  },
  async getById(id: number) {
    const { data } = await api.get<ApiResponse<DepartmentResponse>>(`/departments/${id}`);
    return data.data!;
  },
  async create(req: DepartmentRequest) {
    const { data } = await api.post<ApiResponse<DepartmentResponse>>('/departments', req);
    return data.data!;
  },
  async update(id: number, req: DepartmentRequest) {
    const { data } = await api.put<ApiResponse<DepartmentResponse>>(`/departments/${id}`, req);
    return data.data!;
  },
  async delete(id: number) {
    await api.delete(`/departments/${id}`);
  },
  async getMembers(id: number) {
    const { data } = await api.get<ApiResponse<DepartmentMemberResponse[]>>(`/departments/${id}/members`);
    return data.data ?? [];
  },
  async addMember(id: number, req: DepartmentMemberRequest) {
    const { data } = await api.post<ApiResponse<DepartmentMemberResponse>>(`/departments/${id}/members`, req);
    return data.data!;
  },
  async removeMember(deptId: number, userId: number) {
    await api.delete(`/departments/${deptId}/members/${userId}`);
  },
};
