import api from './api';
import type { ApiResponse, InviteRequest, InvitationResponse, AuthResponse } from '@/types';

export const invitationService = {
  async invite(request: InviteRequest) {
    const { data } = await api.post<ApiResponse<InvitationResponse>>('/invitations', request);
    return data.data;
  },

  async bulkInvite(invitations: InviteRequest[]) {
    const { data } = await api.post<ApiResponse<InvitationResponse[]>>('/invitations/bulk', { invitations });
    return data.data;
  },

  async list() {
    const { data } = await api.get<ApiResponse<InvitationResponse[]>>('/invitations');
    return data.data;
  },

  async cancel(id: number) {
    await api.delete(`/invitations/${id}`);
  },

  async getByToken(token: string) {
    const { data } = await api.get<ApiResponse<InvitationResponse>>(`/auth/invitations/${token}`);
    return data.data;
  },

  async accept(token: string, request: { username: string; password: string; firstName?: string; lastName?: string }) {
    const { data } = await api.post<ApiResponse<AuthResponse>>(`/auth/invitations/${token}/accept`, request);
    return data.data;
  },
};
