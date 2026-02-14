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
import AccountTreeIcon from '@mui/icons-material/AccountTree';
import {
  departmentService,
  type DepartmentRequest,
  type DepartmentResponse,
  type DepartmentMemberResponse,
} from '@/services/departmentService';

const DEPT_MEMBER_ROLES = ['MEMBER', 'LEAD', 'MANAGER', 'ADMIN'];

const emptyForm = (): DepartmentRequest => ({
  name: '',
  description: '',
  parentDepartmentId: undefined,
  managerUserId: undefined,
  departmentCode: '',
});

export default function DepartmentsPage() {
  const [departments, setDepartments] = useState<DepartmentResponse[]>([]);
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState('');

  const [dialogOpen, setDialogOpen] = useState(false);
  const [editTarget, setEditTarget] = useState<DepartmentResponse | null>(null);
  const [form, setForm] = useState<DepartmentRequest>(emptyForm());
  const [saving, setSaving] = useState(false);
  const [formError, setFormError] = useState('');

  const [expandedRow, setExpandedRow] = useState<number | null>(null);
  const [membersMap, setMembersMap] = useState<Record<number, DepartmentMemberResponse[]>>({});
  const [membersLoading, setMembersLoading] = useState<Record<number, boolean>>({});

  const [addMemberDeptId, setAddMemberDeptId] = useState<number | null>(null);
  const [newMemberUserId, setNewMemberUserId] = useState('');
  const [newMemberRole, setNewMemberRole] = useState('MEMBER');
  const [newMemberPrimary, setNewMemberPrimary] = useState(false);
  const [addMemberError, setAddMemberError] = useState('');

  const load = useCallback(async () => {
    setLoading(true);
    setError('');
    try {
      const list = await departmentService.list();
      setDepartments(list);
    } catch {
      setError('Failed to load departments.');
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

  const openEdit = (dept: DepartmentResponse) => {
    setEditTarget(dept);
    setForm({
      name: dept.name,
      description: dept.description ?? '',
      parentDepartmentId: dept.parentDepartmentId,
      managerUserId: dept.managerUserId,
      departmentCode: dept.departmentCode ?? '',
    });
    setFormError('');
    setDialogOpen(true);
  };

  const handleSave = async () => {
    if (!form.name.trim()) { setFormError('Name is required.'); return; }
    setSaving(true);
    setFormError('');
    try {
      const payload: DepartmentRequest = {
        ...form,
        parentDepartmentId: form.parentDepartmentId || undefined,
        managerUserId: form.managerUserId || undefined,
      };
      if (editTarget) {
        await departmentService.update(editTarget.id, payload);
      } else {
        await departmentService.create(payload);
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
    if (!window.confirm('Delete this department?')) return;
    try {
      await departmentService.delete(id);
      if (expandedRow === id) setExpandedRow(null);
      load();
    } catch {
      setError('Delete failed.');
    }
  };

  const loadMembers = async (deptId: number) => {
    setMembersLoading(prev => ({ ...prev, [deptId]: true }));
    try {
      const members = await departmentService.getMembers(deptId);
      setMembersMap(prev => ({ ...prev, [deptId]: members }));
    } catch {
      setMembersMap(prev => ({ ...prev, [deptId]: [] }));
    } finally {
      setMembersLoading(prev => ({ ...prev, [deptId]: false }));
    }
  };

  const toggleExpand = async (deptId: number) => {
    if (expandedRow === deptId) { setExpandedRow(null); return; }
    setExpandedRow(deptId);
    if (!membersMap[deptId]) {
      await loadMembers(deptId);
    }
  };

  const handleAddMember = async (deptId: number) => {
    if (!newMemberUserId.trim()) { setAddMemberError('User ID is required.'); return; }
    setAddMemberError('');
    try {
      await departmentService.addMember(deptId, {
        userId: Number(newMemberUserId),
        roleInDept: newMemberRole,
        isPrimary: newMemberPrimary,
      });
      await loadMembers(deptId);
      setNewMemberUserId('');
      setNewMemberRole('MEMBER');
      setNewMemberPrimary(false);
      setAddMemberDeptId(null);
    } catch {
      setAddMemberError('Failed to add member.');
    }
  };

  const handleRemoveMember = async (deptId: number, userId: number) => {
    try {
      await departmentService.removeMember(deptId, userId);
      await loadMembers(deptId);
    } catch {
      setError('Failed to remove member.');
    }
  };

  return (
    <Box p={3}>
      <Stack direction="row" alignItems="center" justifyContent="space-between" mb={2}>
        <Stack direction="row" alignItems="center" spacing={1}>
          <AccountTreeIcon color="primary" />
          <Typography variant="h5" fontWeight={600}>Departments</Typography>
        </Stack>
        <Button variant="contained" startIcon={<AddIcon />} onClick={openCreate}>
          Create Department
        </Button>
      </Stack>

      {error && <Alert severity="error" sx={{ mb: 2 }}>{error}</Alert>}

      <TableContainer component={Paper} variant="outlined">
        <Table size="small">
          <TableHead>
            <TableRow>
              <TableCell />
              <TableCell><strong>Name</strong></TableCell>
              <TableCell><strong>Code</strong></TableCell>
              <TableCell><strong>Parent</strong></TableCell>
              <TableCell><strong>Manager</strong></TableCell>
              <TableCell><strong>Status</strong></TableCell>
              <TableCell align="right"><strong>Actions</strong></TableCell>
            </TableRow>
          </TableHead>
          <TableBody>
            {loading && (
              <TableRow>
                <TableCell colSpan={7} align="center">Loading...</TableCell>
              </TableRow>
            )}
            {!loading && departments.length === 0 && (
              <TableRow>
                <TableCell colSpan={7} align="center">No departments found.</TableCell>
              </TableRow>
            )}
            {departments.map(dept => (
              <>
                <TableRow key={dept.id} hover>
                  <TableCell padding="checkbox">
                    <IconButton size="small" onClick={() => toggleExpand(dept.id)}>
                      {expandedRow === dept.id ? <ExpandLessIcon /> : <ExpandMoreIcon />}
                    </IconButton>
                  </TableCell>
                  <TableCell>
                    <Typography variant="body2" fontWeight={500}>{dept.name}</Typography>
                    {dept.description && (
                      <Typography variant="caption" color="text.secondary">{dept.description}</Typography>
                    )}
                  </TableCell>
                  <TableCell>
                    {dept.departmentCode
                      ? <Chip label={dept.departmentCode} size="small" variant="outlined" />
                      : '—'}
                  </TableCell>
                  <TableCell>{dept.parentDepartmentName ?? '—'}</TableCell>
                  <TableCell>{dept.managerUsername ?? (dept.managerUserId ? `User #${dept.managerUserId}` : '—')}</TableCell>
                  <TableCell>
                    <Chip
                      label={dept.status}
                      size="small"
                      color={dept.status === 'ACTIVE' ? 'success' : 'default'}
                    />
                  </TableCell>
                  <TableCell align="right">
                    <Tooltip title="Edit">
                      <IconButton size="small" onClick={() => openEdit(dept)}>
                        <EditIcon fontSize="small" />
                      </IconButton>
                    </Tooltip>
                    <Tooltip title="Delete">
                      <IconButton size="small" color="error" onClick={() => handleDelete(dept.id)}>
                        <DeleteIcon fontSize="small" />
                      </IconButton>
                    </Tooltip>
                  </TableCell>
                </TableRow>

                <TableRow key={`${dept.id}-expand`}>
                  <TableCell colSpan={7} sx={{ py: 0, bgcolor: 'grey.50' }}>
                    <Collapse in={expandedRow === dept.id} unmountOnExit>
                      <Box p={2}>
                        <Stack direction="row" alignItems="center" justifyContent="space-between" mb={1}>
                          <Typography variant="subtitle2" fontWeight={600}>Members</Typography>
                          <Button
                            size="small"
                            startIcon={<AddIcon />}
                            onClick={() => {
                              setAddMemberDeptId(addMemberDeptId === dept.id ? null : dept.id);
                              setAddMemberError('');
                              setNewMemberUserId('');
                              setNewMemberRole('MEMBER');
                              setNewMemberPrimary(false);
                            }}
                          >
                            Add Member
                          </Button>
                        </Stack>

                        {addMemberDeptId === dept.id && (
                          <Box mb={2}>
                            {addMemberError && <Alert severity="error" sx={{ mb: 1 }}>{addMemberError}</Alert>}
                            <Stack direction="row" spacing={1}>
                              <TextField
                                label="User ID"
                                size="small"
                                value={newMemberUserId}
                                onChange={e => setNewMemberUserId(e.target.value)}
                                sx={{ width: 120 }}
                              />
                              <FormControl size="small" sx={{ width: 150 }}>
                                <InputLabel>Role</InputLabel>
                                <Select
                                  label="Role"
                                  value={newMemberRole}
                                  onChange={e => setNewMemberRole(e.target.value)}
                                >
                                  {DEPT_MEMBER_ROLES.map(r => (
                                    <MenuItem key={r} value={r}>{r}</MenuItem>
                                  ))}
                                </Select>
                              </FormControl>
                              <Button variant="contained" size="small" onClick={() => handleAddMember(dept.id)}>
                                Add
                              </Button>
                              <Button size="small" onClick={() => setAddMemberDeptId(null)}>Cancel</Button>
                            </Stack>
                          </Box>
                        )}

                        {membersLoading[dept.id] ? (
                          <Typography variant="body2" color="text.secondary">Loading members...</Typography>
                        ) : (
                          <Table size="small">
                            <TableHead>
                              <TableRow>
                                <TableCell><strong>Username</strong></TableCell>
                                <TableCell><strong>Email</strong></TableCell>
                                <TableCell><strong>Role</strong></TableCell>
                                <TableCell><strong>Primary</strong></TableCell>
                                <TableCell align="right"><strong>Remove</strong></TableCell>
                              </TableRow>
                            </TableHead>
                            <TableBody>
                              {(membersMap[dept.id] ?? []).length === 0 ? (
                                <TableRow>
                                  <TableCell colSpan={5} align="center">No members yet.</TableCell>
                                </TableRow>
                              ) : (
                                (membersMap[dept.id] ?? []).map(m => (
                                  <TableRow key={m.id}>
                                    <TableCell>{m.username ?? m.userId}</TableCell>
                                    <TableCell>{m.email ?? '—'}</TableCell>
                                    <TableCell>
                                      <Chip label={m.roleInDept} size="small" variant="outlined" />
                                    </TableCell>
                                    <TableCell>
                                      {m.isPrimary && <Chip label="Primary" size="small" color="primary" />}
                                    </TableCell>
                                    <TableCell align="right">
                                      <IconButton
                                        size="small"
                                        color="error"
                                        onClick={() => handleRemoveMember(dept.id, m.userId)}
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
        <DialogTitle>{editTarget ? 'Edit Department' : 'Create Department'}</DialogTitle>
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
              label="Department Code"
              fullWidth
              size="small"
              value={form.departmentCode}
              onChange={e => setForm(f => ({ ...f, departmentCode: e.target.value }))}
            />
            <FormControl fullWidth size="small">
              <InputLabel>Parent Department</InputLabel>
              <Select
                label="Parent Department"
                value={form.parentDepartmentId ?? ''}
                onChange={e =>
                  setForm(f => ({
                    ...f,
                    parentDepartmentId: e.target.value !== '' ? Number(e.target.value) : undefined,
                  }))
                }
              >
                <MenuItem value="">— None —</MenuItem>
                {departments
                  .filter(d => !editTarget || d.id !== editTarget.id)
                  .map(d => (
                    <MenuItem key={d.id} value={d.id}>{d.name}</MenuItem>
                  ))}
              </Select>
            </FormControl>
            <TextField
              label="Manager User ID"
              fullWidth
              size="small"
              type="number"
              value={form.managerUserId ?? ''}
              onChange={e =>
                setForm(f => ({ ...f, managerUserId: e.target.value ? Number(e.target.value) : undefined }))
              }
            />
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
