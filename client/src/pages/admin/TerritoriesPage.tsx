import { useState, useEffect, useCallback } from 'react';
import {
  Alert,
  Box,
  Button,
  Chip,
  Collapse,
  Dialog,
  DialogActions,
  DialogContent,
  DialogTitle,
  FormControl,
  IconButton,
  InputLabel,
  MenuItem,
  Paper,
  Select,
  Stack,
  Table,
  TableBody,
  TableCell,
  TableContainer,
  TableHead,
  TableRow,
  TextField,
  Tooltip,
  Typography,
} from '@mui/material';
import AddIcon from '@mui/icons-material/Add';
import DeleteIcon from '@mui/icons-material/Delete';
import EditIcon from '@mui/icons-material/Edit';
import ExpandLessIcon from '@mui/icons-material/ExpandLess';
import ExpandMoreIcon from '@mui/icons-material/ExpandMore';
import MapIcon from '@mui/icons-material/Map';
import {
  territoryService,
  type TerritoryRequest,
  type TerritoryResponse,
  type TerritoryUserResponse,
} from '@/services/territoryService';

type ChipColor = 'default' | 'primary' | 'secondary' | 'success' | 'error' | 'info' | 'warning';

const TERRITORY_TYPES = ['REGION', 'COUNTRY', 'STATE', 'CITY', 'ZONE', 'DISTRICT', 'CUSTOM'];
const TERRITORY_ROLE_OPTIONS = ['ASSIGNED', 'OWNER', 'COLLABORATOR'];

const typeColorMap: Record<string, ChipColor> = {
  REGION: 'primary',
  COUNTRY: 'success',
  STATE: 'info',
  CITY: 'warning',
  ZONE: 'secondary',
  DISTRICT: 'default',
  CUSTOM: 'default',
};

const emptyForm = (): TerritoryRequest => ({
  name: '',
  description: '',
  parentTerritoryId: undefined,
  territoryType: 'REGION',
  territoryCode: '',
});

export default function TerritoriesPage() {
  const [territories, setTerritories] = useState<TerritoryResponse[]>([]);
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState('');

  const [dialogOpen, setDialogOpen] = useState(false);
  const [editTarget, setEditTarget] = useState<TerritoryResponse | null>(null);
  const [form, setForm] = useState<TerritoryRequest>(emptyForm());
  const [saving, setSaving] = useState(false);
  const [formError, setFormError] = useState('');

  const [expandedRow, setExpandedRow] = useState<number | null>(null);
  const [usersMap, setUsersMap] = useState<Record<number, TerritoryUserResponse[]>>({});
  const [usersLoading, setUsersLoading] = useState<Record<number, boolean>>({});

  const [addUserTerritoryId, setAddUserTerritoryId] = useState<number | null>(null);
  const [newUserId, setNewUserId] = useState('');
  const [newUserRole, setNewUserRole] = useState('ASSIGNED');
  const [addUserError, setAddUserError] = useState('');

  const load = useCallback(async () => {
    setLoading(true);
    setError('');
    try {
      const list = await territoryService.list();
      setTerritories(list);
    } catch {
      setError('Failed to load territories.');
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => { load(); }, [load]);

  const openCreate = () => {
    setEditTarget(null);
    setForm(emptyForm());
    setFormError('');
    setDialogOpen(true);
  };

  const openEdit = (t: TerritoryResponse) => {
    setEditTarget(t);
    setForm({
      name: t.name,
      description: t.description ?? '',
      parentTerritoryId: t.parentTerritoryId,
      territoryType: t.territoryType,
      territoryCode: t.territoryCode ?? '',
    });
    setFormError('');
    setDialogOpen(true);
  };

  const handleSave = async () => {
    if (!form.name.trim()) { setFormError('Name is required.'); return; }
    setSaving(true);
    setFormError('');
    try {
      const payload: TerritoryRequest = {
        ...form,
        parentTerritoryId: form.parentTerritoryId || undefined,
      };
      if (editTarget) {
        await territoryService.update(editTarget.id, payload);
      } else {
        await territoryService.create(payload);
      }
      setDialogOpen(false);
      load();
    } catch {
      setFormError('Save failed. Please try again.');
    } finally {
      setSaving(false);
    }
  };

  const handleDelete = async (id: number) => {
    if (!window.confirm('Delete this territory?')) return;
    try {
      await territoryService.delete(id);
      if (expandedRow === id) setExpandedRow(null);
      load();
    } catch {
      setError('Delete failed.');
    }
  };

  const loadUsers = async (territoryId: number) => {
    setUsersLoading(prev => ({ ...prev, [territoryId]: true }));
    try {
      const users = await territoryService.getUsers(territoryId);
      setUsersMap(prev => ({ ...prev, [territoryId]: users }));
    } catch {
      setUsersMap(prev => ({ ...prev, [territoryId]: [] }));
    } finally {
      setUsersLoading(prev => ({ ...prev, [territoryId]: false }));
    }
  };

  const toggleExpand = async (territoryId: number) => {
    if (expandedRow === territoryId) { setExpandedRow(null); return; }
    setExpandedRow(territoryId);
    if (!usersMap[territoryId]) {
      await loadUsers(territoryId);
    }
  };

  const handleAssignUser = async (territoryId: number) => {
    if (!newUserId.trim()) { setAddUserError('User ID is required.'); return; }
    setAddUserError('');
    try {
      await territoryService.assignUser(territoryId, {
        userId: Number(newUserId),
        roleInTerritory: newUserRole,
      });
      await loadUsers(territoryId);
      setNewUserId('');
      setNewUserRole('ASSIGNED');
      setAddUserTerritoryId(null);
    } catch {
      setAddUserError('Failed to assign user.');
    }
  };

  const handleRemoveUser = async (territoryId: number, userId: number) => {
    try {
      await territoryService.removeUser(territoryId, userId);
      await loadUsers(territoryId);
    } catch {
      setError('Failed to remove user.');
    }
  };

  return (
    <Box p={3}>
      <Stack direction="row" alignItems="center" justifyContent="space-between" mb={2}>
        <Stack direction="row" alignItems="center" spacing={1}>
          <MapIcon color="primary" />
          <Typography variant="h5" fontWeight={600}>Territories</Typography>
        </Stack>
        <Button variant="contained" startIcon={<AddIcon />} onClick={openCreate}>
          Create Territory
        </Button>
      </Stack>

      {error && <Alert severity="error" sx={{ mb: 2 }}>{error}</Alert>}

      <TableContainer component={Paper} variant="outlined">
        <Table size="small">
          <TableHead>
            <TableRow>
              <TableCell />
              <TableCell><strong>Name</strong></TableCell>
              <TableCell><strong>Type</strong></TableCell>
              <TableCell><strong>Code</strong></TableCell>
              <TableCell><strong>Parent</strong></TableCell>
              <TableCell align="center"><strong>Users</strong></TableCell>
              <TableCell><strong>Status</strong></TableCell>
              <TableCell align="right"><strong>Actions</strong></TableCell>
            </TableRow>
          </TableHead>
          <TableBody>
            {loading && (
              <TableRow>
                <TableCell colSpan={8} align="center">Loading...</TableCell>
              </TableRow>
            )}
            {!loading && territories.length === 0 && (
              <TableRow>
                <TableCell colSpan={8} align="center">No territories found.</TableCell>
              </TableRow>
            )}
            {territories.map(t => (
              <>
                <TableRow key={t.id} hover>
                  <TableCell padding="checkbox">
                    <IconButton size="small" onClick={() => toggleExpand(t.id)}>
                      {expandedRow === t.id ? <ExpandLessIcon /> : <ExpandMoreIcon />}
                    </IconButton>
                  </TableCell>
                  <TableCell>
                    <Typography variant="body2" fontWeight={500}>{t.name}</Typography>
                  </TableCell>
                  <TableCell>
                    <Chip
                      label={t.territoryType}
                      size="small"
                      color={typeColorMap[t.territoryType] ?? 'default'}
                    />
                  </TableCell>
                  <TableCell>
                    {t.territoryCode ? <Chip label={t.territoryCode} size="small" variant="outlined" /> : '—'}
                  </TableCell>
                  <TableCell>{t.parentTerritoryName ?? '—'}</TableCell>
                  <TableCell align="center">
                    <Chip label={t.assignedUserCount ?? 0} size="small" color="primary" variant="outlined" />
                  </TableCell>
                  <TableCell>
                    <Chip
                      label={t.status}
                      size="small"
                      color={t.status === 'ACTIVE' ? 'success' : 'default'}
                    />
                  </TableCell>
                  <TableCell align="right">
                    <Tooltip title="Edit">
                      <IconButton size="small" onClick={() => openEdit(t)}>
                        <EditIcon fontSize="small" />
                      </IconButton>
                    </Tooltip>
                    <Tooltip title="Delete">
                      <IconButton size="small" color="error" onClick={() => handleDelete(t.id)}>
                        <DeleteIcon fontSize="small" />
                      </IconButton>
                    </Tooltip>
                  </TableCell>
                </TableRow>

                <TableRow key={`${t.id}-expand`}>
                  <TableCell colSpan={8} sx={{ py: 0, bgcolor: 'grey.50' }}>
                    <Collapse in={expandedRow === t.id} unmountOnExit>
                      <Box p={2}>
                        <Stack direction="row" alignItems="center" justifyContent="space-between" mb={1}>
                          <Typography variant="subtitle2" fontWeight={600}>Assigned Users</Typography>
                          <Button
                            size="small"
                            startIcon={<AddIcon />}
                            onClick={() => {
                              setAddUserTerritoryId(addUserTerritoryId === t.id ? null : t.id);
                              setAddUserError('');
                              setNewUserId('');
                              setNewUserRole('ASSIGNED');
                            }}
                          >
                            Add User
                          </Button>
                        </Stack>

                        {addUserTerritoryId === t.id && (
                          <Box mb={2}>
                            {addUserError && <Alert severity="error" sx={{ mb: 1 }}>{addUserError}</Alert>}
                            <Stack direction="row" spacing={1}>
                              <TextField
                                label="User ID"
                                size="small"
                                value={newUserId}
                                onChange={e => setNewUserId(e.target.value)}
                                sx={{ width: 120 }}
                              />
                              <FormControl size="small" sx={{ width: 150 }}>
                                <InputLabel>Role</InputLabel>
                                <Select
                                  label="Role"
                                  value={newUserRole}
                                  onChange={e => setNewUserRole(e.target.value)}
                                >
                                  {TERRITORY_ROLE_OPTIONS.map(r => (
                                    <MenuItem key={r} value={r}>{r}</MenuItem>
                                  ))}
                                </Select>
                              </FormControl>
                              <Button variant="contained" size="small" onClick={() => handleAssignUser(t.id)}>
                                Assign
                              </Button>
                              <Button size="small" onClick={() => setAddUserTerritoryId(null)}>Cancel</Button>
                            </Stack>
                          </Box>
                        )}

                        {usersLoading[t.id] ? (
                          <Typography variant="body2" color="text.secondary">Loading users...</Typography>
                        ) : (
                          <Table size="small">
                            <TableHead>
                              <TableRow>
                                <TableCell><strong>Username</strong></TableCell>
                                <TableCell><strong>Email</strong></TableCell>
                                <TableCell><strong>Role</strong></TableCell>
                                <TableCell align="right"><strong>Remove</strong></TableCell>
                              </TableRow>
                            </TableHead>
                            <TableBody>
                              {(usersMap[t.id] ?? []).length === 0 ? (
                                <TableRow>
                                  <TableCell colSpan={4} align="center">No users assigned.</TableCell>
                                </TableRow>
                              ) : (
                                (usersMap[t.id] ?? []).map(u => (
                                  <TableRow key={u.id}>
                                    <TableCell>{u.username ?? u.userId}</TableCell>
                                    <TableCell>{u.email ?? '—'}</TableCell>
                                    <TableCell>
                                      <Chip
                                        label={u.roleInTerritory}
                                        size="small"
                                        color={u.roleInTerritory === 'OWNER' ? 'primary' : 'default'}
                                      />
                                    </TableCell>
                                    <TableCell align="right">
                                      <IconButton
                                        size="small"
                                        color="error"
                                        onClick={() => handleRemoveUser(t.id, u.userId)}
                                      >
                                        <DeleteIcon fontSize="small" />
                                      </IconButton>
                                    </TableCell>
                                  </TableRow>
                                ))
                              )}
                            </TableBody>
                          </Table>
                        )}
                      </Box>
                    </Collapse>
                  </TableCell>
                </TableRow>
              </>
            ))}
          </TableBody>
        </Table>
      </TableContainer>

      <Dialog open={dialogOpen} onClose={() => setDialogOpen(false)} maxWidth="sm" fullWidth>
        <DialogTitle>{editTarget ? 'Edit Territory' : 'Create Territory'}</DialogTitle>
        <DialogContent>
          <Stack spacing={2} mt={1}>
            {formError && <Alert severity="error">{formError}</Alert>}
            <TextField
              label="Name"
              required
              fullWidth
              size="small"
              value={form.name}
              onChange={e => setForm(f => ({ ...f, name: e.target.value }))}
            />
            <TextField
              label="Description"
              fullWidth
              size="small"
              multiline
              rows={2}
              value={form.description}
              onChange={e => setForm(f => ({ ...f, description: e.target.value }))}
            />
            <TextField
              label="Territory Code"
              fullWidth
              size="small"
              value={form.territoryCode}
              onChange={e => setForm(f => ({ ...f, territoryCode: e.target.value }))}
            />
            <FormControl fullWidth size="small">
              <InputLabel>Territory Type</InputLabel>
              <Select
                label="Territory Type"
                value={form.territoryType ?? 'REGION'}
                onChange={e => setForm(f => ({ ...f, territoryType: e.target.value }))}
              >
                {TERRITORY_TYPES.map(tt => (
                  <MenuItem key={tt} value={tt}>{tt}</MenuItem>
                ))}
              </Select>
            </FormControl>
            <FormControl fullWidth size="small">
              <InputLabel>Parent Territory</InputLabel>
              <Select
                label="Parent Territory"
                value={form.parentTerritoryId ?? ''}
                onChange={e =>
                  setForm(f => ({
                    ...f,
                    parentTerritoryId: e.target.value !== '' ? Number(e.target.value) : undefined,
                  }))
                }
              >
                <MenuItem value="">— None —</MenuItem>
                {territories
                  .filter(t2 => !editTarget || t2.id !== editTarget.id)
                  .map(t2 => (
                    <MenuItem key={t2.id} value={t2.id}>{t2.name}</MenuItem>
                  ))}
              </Select>
            </FormControl>
          </Stack>
        </DialogContent>
        <DialogActions>
          <Button onClick={() => setDialogOpen(false)}>Cancel</Button>
          <Button variant="contained" onClick={handleSave} disabled={saving}>
            {saving ? 'Saving...' : 'Save'}
          </Button>
        </DialogActions>
      </Dialog>
    </Box>
  );
}
