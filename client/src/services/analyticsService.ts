import api from './api';
import { ApiResponse, AggregationRequest, AggregationResponse } from '../types';

export const analyticsService = {
  aggregate: (req: AggregationRequest) =>
    api.post<ApiResponse<AggregationResponse>>('/analytics/aggregate', req).then(r => r.data.data),
};
