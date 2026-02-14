import api from './api';
import type {
  ApiResponse,
  WebhookEndpointRequest,
  WebhookEndpointResponse,
  WebhookDeliveryResponse,
} from '@/types';

export const webhookService = {
  async create(request: WebhookEndpointRequest) {
    const { data } = await api.post<ApiResponse<WebhookEndpointResponse>>('/webhooks', request);
    return data.data!;
  },

  async list() {
    const { data } = await api.get<ApiResponse<WebhookEndpointResponse[]>>('/webhooks');
    return data.data ?? [];
  },

  async getById(id: number) {
    const { data } = await api.get<ApiResponse<WebhookEndpointResponse>>(`/webhooks/${id}`);
    return data.data!;
  },

  async update(id: number, request: WebhookEndpointRequest) {
    const { data } = await api.put<ApiResponse<WebhookEndpointResponse>>(`/webhooks/${id}`, request);
    return data.data!;
  },

  async delete(id: number) {
    await api.delete(`/webhooks/${id}`);
  },

  async test(id: number) {
    const { data } = await api.post<ApiResponse<WebhookDeliveryResponse>>(`/webhooks/${id}/test`);
    return data.data!;
  },

  async getDeliveries(id: number, page = 0, size = 20) {
    const { data } = await api.get<ApiResponse<WebhookDeliveryResponse[]>>(
      `/webhooks/${id}/deliveries`,
      { params: { page, size } }
    );
    return data;
  },
};
