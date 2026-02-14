import api from './api';
import type { ApiResponse, AutomationRule, RuleExecutionResult } from '@/types';

export interface RuleCreateRequest {
  name: string;
  description?: string;
  entityDefinitionId: number;
  triggerType: string;
  fieldChangedName?: string;
  cronExpression?: string;
  conditionLogic?: string;
  errorHandling?: string;
  conditions?: { field: string; operator: string; value: string; value2?: string }[];
  actions: { type: string; field?: string; value?: unknown; [key: string]: unknown }[];
  active?: boolean;
  maxExecutionsPerHour?: number;
}

export const automationService = {
  async listRules() {
    const { data } = await api.get<ApiResponse<AutomationRule[]>>('/meta/rules');
    return data.data;
  },

  async getRule(id: number) {
    const { data } = await api.get<ApiResponse<AutomationRule>>(`/meta/rules/${id}`);
    return data.data;
  },

  async createRule(request: RuleCreateRequest) {
    const { data } = await api.post<ApiResponse<AutomationRule>>('/meta/rules', request);
    return data.data;
  },

  async updateRule(id: number, request: Partial<RuleCreateRequest>) {
    const { data } = await api.put<ApiResponse<AutomationRule>>(`/meta/rules/${id}`, request);
    return data.data;
  },

  async deleteRule(id: number) {
    await api.delete(`/meta/rules/${id}`);
  },

  async activateRule(id: number) {
    const { data } = await api.post<ApiResponse<AutomationRule>>(`/meta/rules/${id}/activate`);
    return data.data;
  },

  async deactivateRule(id: number) {
    const { data } = await api.post<ApiResponse<AutomationRule>>(`/meta/rules/${id}/deactivate`);
    return data.data;
  },

  async executeRule(id: number, recordId: number) {
    const { data } = await api.post<ApiResponse<RuleExecutionResult>>(
      `/meta/rules/${id}/execute`,
      null,
      { params: { recordId } },
    );
    return data.data;
  },

  async getRuleExecutions(id: number, page = 0, size = 20) {
    const { data } = await api.get<ApiResponse<RuleExecutionResult[]>>(
      `/meta/rules/${id}/executions`,
      { params: { page, size } },
    );
    return data;
  },

  async getRulesForEntity(entityId: number) {
    const { data } = await api.get<ApiResponse<AutomationRule[]>>(
      `/meta/entities/${entityId}/rules`,
    );
    return data.data;
  },
};
