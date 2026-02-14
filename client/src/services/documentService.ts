import api from './api';
import {
  ApiResponse,
  DocumentUploadResponse,
  DocumentUpdateRequest,
  DocumentActivityResponse,
} from '../types';

const BASE = '/documents';

export const documentService = {
  upload: (file: File, entityId?: number, recordId?: number, folderPath?: string, description?: string, tags?: string[]) => {
    const formData = new FormData();
    formData.append('file', file);
    if (entityId) formData.append('entityId', String(entityId));
    if (recordId) formData.append('recordId', String(recordId));
    if (folderPath) formData.append('folderPath', folderPath);
    if (description) formData.append('description', description);
    if (tags) tags.forEach(t => formData.append('tags', t));
    return api.post<ApiResponse<DocumentUploadResponse>>(BASE, formData, {
      headers: { 'Content-Type': 'multipart/form-data' },
    }).then(r => r.data.data);
  },

  list: () =>
    api.get<ApiResponse<DocumentUploadResponse[]>>(BASE).then(r => r.data.data),

  get: (id: number) =>
    api.get<ApiResponse<DocumentUploadResponse>>(`${BASE}/${id}`).then(r => r.data.data),

  download: (id: number) =>
    api.get(`${BASE}/${id}/download`, { responseType: 'blob' }).then(r => {
      const contentDisposition = r.headers['content-disposition'] || '';
      const match = contentDisposition.match(/filename\*?=(?:UTF-8'')?(.+)/i);
      const fileName = match ? decodeURIComponent(match[1]) : `document_${id}`;
      const url = window.URL.createObjectURL(new Blob([r.data]));
      const link = document.createElement('a');
      link.href = url;
      link.setAttribute('download', fileName);
      document.body.appendChild(link);
      link.click();
      link.remove();
      window.URL.revokeObjectURL(url);
    }),

  updateMetadata: (id: number, req: DocumentUpdateRequest) =>
    api.put<ApiResponse<DocumentUploadResponse>>(`${BASE}/${id}`, req).then(r => r.data.data),

  uploadVersion: (id: number, file: File) => {
    const formData = new FormData();
    formData.append('file', file);
    return api.post<ApiResponse<DocumentUploadResponse>>(`${BASE}/${id}/versions`, formData, {
      headers: { 'Content-Type': 'multipart/form-data' },
    }).then(r => r.data.data);
  },

  getVersions: (id: number) =>
    api.get<ApiResponse<DocumentUploadResponse[]>>(`${BASE}/${id}/versions`).then(r => r.data.data),

  delete: (id: number) =>
    api.delete(`${BASE}/${id}`),

  search: (query: string) =>
    api.get<ApiResponse<DocumentUploadResponse[]>>(`${BASE}/search?q=${encodeURIComponent(query)}`).then(r => r.data.data),

  listByFolder: (path: string) =>
    api.get<ApiResponse<DocumentUploadResponse[]>>(`${BASE}/folder?path=${encodeURIComponent(path)}`).then(r => r.data.data),

  listForRecord: (entityId: number, recordId: number) =>
    api.get<ApiResponse<DocumentUploadResponse[]>>(`${BASE}/record/${entityId}/${recordId}`).then(r => r.data.data),

  getActivity: (id: number) =>
    api.get<ApiResponse<DocumentActivityResponse[]>>(`${BASE}/${id}/activity`).then(r => r.data.data),
};
