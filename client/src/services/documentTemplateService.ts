import api from './api';
import {
  ApiResponse,
  DocumentTemplateRequest,
  DocumentTemplateResponse,
  TemplateFillRequest,
  TemplateFillResponse,
} from '../types';

const BASE = '/document-templates';

export const documentTemplateService = {
  list: () =>
    api.get<ApiResponse<DocumentTemplateResponse[]>>(BASE).then(r => r.data.data),

  get: (id: number) =>
    api.get<ApiResponse<DocumentTemplateResponse>>(`${BASE}/${id}`).then(r => r.data.data),

  create: (req: DocumentTemplateRequest) =>
    api.post<ApiResponse<DocumentTemplateResponse>>(BASE, req).then(r => r.data.data),

  update: (id: number, req: DocumentTemplateRequest) =>
    api.put<ApiResponse<DocumentTemplateResponse>>(`${BASE}/${id}`, req).then(r => r.data.data),

  delete: (id: number) =>
    api.delete(`${BASE}/${id}`),

  fill: (id: number, req: TemplateFillRequest) =>
    api.post<ApiResponse<TemplateFillResponse>>(`${BASE}/${id}/fill`, req).then(r => r.data.data),

  extractPlaceholders: (content: string) =>
    api.post<ApiResponse<string[]>>(`${BASE}/extract-placeholders`, content, {
      headers: { 'Content-Type': 'text/plain' },
    }).then(r => r.data.data),
};
