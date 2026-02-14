import api from './api';
import {
  ApiResponse,
  SignatureRequestCreateRequest,
  SignatureRequestResponse,
} from '../types';

const BASE = '/signatures';

export const signatureService = {
  createRequest: (req: SignatureRequestCreateRequest) =>
    api.post<ApiResponse<SignatureRequestResponse>>(`${BASE}/requests`, req).then(r => r.data.data),

  listMyRequests: () =>
    api.get<ApiResponse<SignatureRequestResponse[]>>(`${BASE}/requests`).then(r => r.data.data),

  listPending: () =>
    api.get<ApiResponse<SignatureRequestResponse[]>>(`${BASE}/pending`).then(r => r.data.data),

  getRequest: (id: number) =>
    api.get<ApiResponse<SignatureRequestResponse>>(`${BASE}/requests/${id}`).then(r => r.data.data),

  sign: (requestId: number, signatureData: string, signatureType: string) =>
    api.post<ApiResponse<SignatureRequestResponse>>(`${BASE}/requests/${requestId}/sign`, {
      signatureData,
      signatureType,
    }).then(r => r.data.data),

  decline: (requestId: number, reason?: string) =>
    api.post<ApiResponse<SignatureRequestResponse>>(`${BASE}/requests/${requestId}/decline`, {
      reason,
    }).then(r => r.data.data),

  cancel: (requestId: number) =>
    api.post<ApiResponse<void>>(`${BASE}/requests/${requestId}/cancel`).then(r => r.data.data),

  sendReminder: (requestId: number, signatureId: number) =>
    api.post<ApiResponse<void>>(`${BASE}/requests/${requestId}/signatures/${signatureId}/remind`)
      .then(r => r.data.data),
};
