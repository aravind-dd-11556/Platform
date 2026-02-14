import api from './api';
import { ApiResponse } from '../types';

export interface ImportJobStatus {
  id: number;
  entityId: number;
  fileName: string;
  status: string;
  totalRows: number;
  processedRows: number;
  successRows: number;
  errorRows: number;
  errorDetails?: { row: number; error: string }[];
  createdAt: string;
  completedAt?: string;
}

export const csvService = {
  importCsv: (entityId: number, file: File) => {
    const formData = new FormData();
    formData.append('file', file);
    return api.post<ApiResponse<{ jobId: number; status: string }>>(
      `/entities/${entityId}/import`,
      formData,
      { headers: { 'Content-Type': 'multipart/form-data' } }
    ).then(r => r.data.data);
  },

  getImportStatus: (entityId: number, jobId: number) =>
    api.get<ApiResponse<ImportJobStatus>>(
      `/entities/${entityId}/import/${jobId}`
    ).then(r => r.data.data),

  exportCsv: (entityId: number) =>
    api.get(`/entities/${entityId}/export`, { responseType: 'blob' }).then(r => {
      const url = window.URL.createObjectURL(new Blob([r.data]));
      const link = document.createElement('a');
      link.href = url;
      link.setAttribute('download', `entity_${entityId}_export.csv`);
      document.body.appendChild(link);
      link.click();
      link.remove();
      window.URL.revokeObjectURL(url);
    }),

  downloadTemplate: (entityId: number) =>
    api.get(`/entities/${entityId}/export/template`, { responseType: 'blob' }).then(r => {
      const url = window.URL.createObjectURL(new Blob([r.data]));
      const link = document.createElement('a');
      link.href = url;
      link.setAttribute('download', `entity_${entityId}_template.csv`);
      document.body.appendChild(link);
      link.click();
      link.remove();
      window.URL.revokeObjectURL(url);
    }),
};
