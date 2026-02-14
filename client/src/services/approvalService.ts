import api from './api';
import type { ApiResponse, ApprovalResponse } from '@/types';

export const approvalService = {
  async getPendingApprovals() {
    const { data } = await api.get<ApiResponse<ApprovalResponse[]>>('/approvals/pending');
    return data.data;
  },

  async approve(id: number, comments?: string) {
    const { data } = await api.post<ApiResponse<ApprovalResponse>>(
      `/approvals/${id}/approve`,
      comments ? { comments } : {},
    );
    return data.data;
  },

  async reject(id: number, comments?: string) {
    const { data } = await api.post<ApiResponse<ApprovalResponse>>(
      `/approvals/${id}/reject`,
      comments ? { comments } : {},
    );
    return data.data;
  },
};
