import api from './api';
import type { ApiResponse, MfaSetupResponse } from '@/types';

export const mfaService = {
  async setup() {
    const { data } = await api.post<ApiResponse<MfaSetupResponse>>('/mfa/setup');
    return data.data;
  },

  async enable(code: string) {
    await api.post('/mfa/enable', { code });
  },

  async disable(code: string) {
    await api.post('/mfa/disable', { code });
  },

  async regenerateBackupCodes(code: string) {
    const { data } = await api.post<ApiResponse<string[]>>('/mfa/backup-codes/regenerate', { code });
    return data.data;
  },
};
