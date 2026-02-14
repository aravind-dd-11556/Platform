import api from './api';
import type { ApiResponse, PlatformEventResponse } from '@/types';

export interface EventQueryParams {
  page?: number;
  size?: number;
  eventType?: string;
  entityId?: number;
  eventStatus?: string;
  startDate?: string;
  endDate?: string;
  sortBy?: string;
  sortDir?: string;
}

export const eventService = {
  async listEvents(params: EventQueryParams = {}) {
    const { data } = await api.get<ApiResponse<PlatformEventResponse[]>>(
      '/admin/events',
      { params },
    );
    return data;
  },

  async getEvent(eventId: string) {
    const { data } = await api.get<ApiResponse<PlatformEventResponse>>(
      `/admin/events/${eventId}`,
    );
    return data.data;
  },

  async getSummary() {
    const { data } = await api.get<ApiResponse<Record<string, number>>>(
      '/admin/events/summary',
    );
    return data.data;
  },
};
