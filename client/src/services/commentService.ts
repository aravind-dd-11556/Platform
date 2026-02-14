import api from './api';
import { ApiResponse, CommentResponse, CommentCreateRequest, CommentUpdateRequest } from '../types';

export const commentService = {
  create: (entityId: number, recordId: number, req: CommentCreateRequest) =>
    api.post<ApiResponse<CommentResponse>>(
      `/entities/${entityId}/records/${recordId}/comments`,
      req
    ).then(r => r.data.data),

  list: (entityId: number, recordId: number, page = 0, size = 20) =>
    api.get<ApiResponse<{
      content: CommentResponse[];
      totalElements: number;
      totalPages: number;
      number: number;
    }>>(
      `/entities/${entityId}/records/${recordId}/comments?page=${page}&size=${size}`
    ).then(r => r.data.data),

  update: (entityId: number, recordId: number, commentId: number, req: CommentUpdateRequest) =>
    api.put<ApiResponse<CommentResponse>>(
      `/entities/${entityId}/records/${recordId}/comments/${commentId}`,
      req
    ).then(r => r.data.data),

  delete: (entityId: number, recordId: number, commentId: number) =>
    api.delete(`/entities/${entityId}/records/${recordId}/comments/${commentId}`),
};
