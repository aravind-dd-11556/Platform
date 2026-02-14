import { useEffect, useState, useCallback } from 'react';
import {
  Box,
  Typography,
  Table,
  TableBody,
  TableCell,
  TableContainer,
  TableHead,
  TableRow,
  Checkbox,
  Button,
  Paper,
  CircularProgress,
  Alert,
} from '@mui/material';
import { Save as SaveIcon } from '@mui/icons-material';
import { fieldPermissionService } from '@/services/fieldPermissionService';
import type { FieldDefinition, FieldPermissionRequest } from '@/types';
import api from '@/services/api';
import type { ApiResponse } from '@/types';

interface Props {
  entityId: number;
  fields: FieldDefinition[];
}

interface RoleSummary {
  id: number;
  roleName: string;
}

interface PermState {
  canRead: boolean;
  canEdit: boolean;
}

export default function FieldPermissions({ entityId, fields }: Props) {
  const [roles, setRoles] = useState<RoleSummary[]>([]);
  const [permMap, setPermMap] = useState<Record<string, PermState>>({});
  const [loading, setLoading] = useState(true);
  const [saving, setSaving] = useState(false);
  const [error, setError] = useState('');
  const [success, setSuccess] = useState('');

  const key = (fieldId: number, roleId: number) => `${fieldId}:${roleId}`;

  const loadData = useCallback(async () => {
    setLoading(true);
    setError('');
    try {
      const [permsData, rolesResp] = await Promise.all([
        fieldPermissionService.getFieldPermissions(entityId),
        api.get<ApiResponse<RoleSummary[]>>('/roles?page=0&size=100'),
      ]);

      const rolesList = rolesResp.data.data;
      // Exclude ADMIN role from the matrix — admins always have full access
      setRoles(rolesList.filter((r) => r.roleName !== 'ADMIN'));

      const map: Record<string, PermState> = {};
      for (const p of permsData) {
        map[key(p.fieldId, p.roleId)] = { canRead: p.canRead, canEdit: p.canEdit };
      }
      setPermMap(map);
    } catch {
      setError('Failed to load field permissions');
    } finally {
      setLoading(false);
    }
  }, [entityId]);

  useEffect(() => {
    loadData();
  }, [loadData]);

  const toggle = (fieldId: number, roleId: number, prop: 'canRead' | 'canEdit') => {
    const k = key(fieldId, roleId);
    setPermMap((prev) => {
      const current = prev[k] || { canRead: true, canEdit: true };
      return { ...prev, [k]: { ...current, [prop]: !current[prop] } };
    });
    setSuccess('');
  };

  const handleSave = async () => {
    setSaving(true);
    setError('');
    setSuccess('');
    try {
      // Build requests only for entries that differ from default (true/true)
      const requests: FieldPermissionRequest[] = [];
      for (const field of fields) {
        for (const role of roles) {
          const k = key(field.id, role.id);
          const state = permMap[k];
          if (state && (!state.canRead || !state.canEdit)) {
            requests.push({
              fieldId: field.id,
              roleId: role.id,
              canRead: state.canRead,
              canEdit: state.canEdit,
            });
          }
        }
      }

      if (requests.length > 0) {
        await fieldPermissionService.updateFieldPermissions(entityId, requests);
      }
      setSuccess('Field permissions saved successfully');
    } catch {
      setError('Failed to save field permissions');
    } finally {
      setSaving(false);
    }
  };

  if (loading) {
    return (
      <Box sx={{ display: 'flex', justifyContent: 'center', py: 4 }}>
        <CircularProgress />
      </Box>
    );
  }

  if (roles.length === 0) {
    return (
      <Typography color="text.secondary" sx={{ py: 2 }}>
        No non-admin roles found. Field permissions apply to non-admin roles only.
      </Typography>
    );
  }

  const userFields = fields.filter(
    (f) => !['FORMULA', 'ROLLUP_SUMMARY', 'MIRROR'].includes(f.fieldType)
  );

  return (
    <Box>
      <Box sx={{ display: 'flex', alignItems: 'center', justifyContent: 'space-between', mb: 2 }}>
        <Typography variant="subtitle1" fontWeight={600}>
          Field-Level Permissions
        </Typography>
        <Button
          variant="contained"
          startIcon={saving ? <CircularProgress size={16} /> : <SaveIcon />}
          onClick={handleSave}
          disabled={saving}
        >
          Save Permissions
        </Button>
      </Box>

      <Typography variant="body2" color="text.secondary" sx={{ mb: 2 }}>
        Uncheck to restrict field visibility or editing for each role. Admins always have full access.
        If no rules are set, all fields are fully accessible (open by default).
      </Typography>

      {error && <Alert severity="error" sx={{ mb: 2 }}>{error}</Alert>}
      {success && <Alert severity="success" sx={{ mb: 2 }}>{success}</Alert>}

      <TableContainer component={Paper} variant="outlined">
        <Table size="small">
          <TableHead>
            <TableRow>
              <TableCell sx={{ fontWeight: 600, minWidth: 160 }}>Field</TableCell>
              {roles.map((role) => (
                <TableCell key={role.id} align="center" colSpan={2} sx={{ fontWeight: 600 }}>
                  {role.roleName}
                </TableCell>
              ))}
            </TableRow>
            <TableRow>
              <TableCell />
              {roles.map((role) => (
                <Box component="span" key={role.id} sx={{ display: 'contents' }}>
                  <TableCell align="center" sx={{ fontSize: '0.75rem', py: 0.5 }}>Read</TableCell>
                  <TableCell align="center" sx={{ fontSize: '0.75rem', py: 0.5 }}>Edit</TableCell>
                </Box>
              ))}
            </TableRow>
          </TableHead>
          <TableBody>
            {userFields.map((field) => (
              <TableRow key={field.id} hover>
                <TableCell>{field.label}</TableCell>
                {roles.map((role) => {
                  const k = key(field.id, role.id);
                  const state = permMap[k] || { canRead: true, canEdit: true };
                  return (
                    <Box component="span" key={role.id} sx={{ display: 'contents' }}>
                      <TableCell align="center" sx={{ py: 0 }}>
                        <Checkbox
                          size="small"
                          checked={state.canRead}
                          onChange={() => toggle(field.id, role.id, 'canRead')}
                        />
                      </TableCell>
                      <TableCell align="center" sx={{ py: 0 }}>
                        <Checkbox
                          size="small"
                          checked={state.canEdit}
                          onChange={() => toggle(field.id, role.id, 'canEdit')}
                        />
                      </TableCell>
                    </Box>
                  );
                })}
              </TableRow>
            ))}
          </TableBody>
        </Table>
      </TableContainer>
    </Box>
  );
}
