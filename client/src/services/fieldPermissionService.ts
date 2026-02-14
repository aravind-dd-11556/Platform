import api from './api';
import type { ApiResponse, FieldPermission, FieldPermissionRequest } from '@/types';

export const fieldPermissionService = {
  async getFieldPermissions(entityId: number): Promise<FieldPermission[]> {
    const { data } = await api.get<ApiResponse<FieldPermission[]>>(
      `/entities/${entityId}/field-permissions`
    );
    return data.data;
  },

  async updateFieldPermissions(
    entityId: number,
    permissions: FieldPermissionRequest[]
  ): Promise<FieldPermission[]> {
    const { data } = await api.put<ApiResponse<FieldPermission[]>>(
      `/entities/${entityId}/field-permissions`,
      permissions
    );
    return data.data;
  },

  async deleteFieldPermission(
    entityId: number,
    fieldId: number,
    roleId: number
  ): Promise<void> {
    await api.delete(`/entities/${entityId}/field-permissions/${fieldId}/${roleId}`);
  },
};
