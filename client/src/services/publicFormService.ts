import axios from 'axios';
import { FormResponse } from '../types';

// Use raw axios (no auth interceptor) for public form endpoints
const publicApi = axios.create({
  baseURL: '/api/v1',
});

interface PublicApiResponse<T> {
  data: T;
}

export const publicFormService = {
  getForm: (slug: string) =>
    publicApi.get<PublicApiResponse<FormResponse>>(`/public/forms/${slug}`)
      .then(r => r.data.data),

  submitForm: (slug: string, data: Record<string, unknown>) =>
    publicApi.post<PublicApiResponse<Record<string, unknown>>>(`/public/forms/${slug}/submit`, { data })
      .then(r => r.data.data),
};
