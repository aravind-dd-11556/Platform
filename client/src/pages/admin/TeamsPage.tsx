import { useState, useEffect, useCallback } from 'react';
import {
  Alert,
  Box,
  Button,
  Card,
  CardActions,
  CardContent,
  Chip,
  Collapse,
  Dialog,
  DialogActions,
  DialogContent,
  DialogTitle,
  Divider,
  FormControl,
  Grid,
  IconButton,
  InputLabel,
  MenuItem,
  Select,
  Stack,
  Table,
  TableBody,
  TableCell,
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
import GroupIcon from '@mui/icons-material/Group';
import {
  teamService,
  type TeamRequest,
  type TeamResponse,
  type TeamMemberResponse,
} from '@/services/teamService';

type ChipColor = 'default' | 'primary' | 'secondary' | 'success' | 'error' | 'info' | 'warning';

const TEAM_TYPES = ['STANDARD', 'PROJECT', 'SUPPORT', 'SALES'] as const;
const TEAM_MEMBER_ROLES = ['MEMBER', 'LEAD', 'MANAGER'];

const teamTypeColorMap: Record<string, ChipColor> = {
  STANDARD: 'default',
  PROJECT: 'primary',
  SUPPORT: 'warning',
  SALES: 'success',
};

const memberRoleColorMap: Record<string, ChipColor> = {
  MEMBER: 'default',
  LEAD: 'info',
  MANAGER: 'primary',
};

const emptyForm = (): TeamRequest => ({
  name: '',
  description: '',
  teamType: 'STANDARD',
  ownerUserId: undefined,
});

export default function TeamsPage() {
  const [teams, setTeams] = useState<TeamResponse[]>([]);
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState('');

  const [dialogOpen, setDialogOpen] = useState(false);
  const [editTarget, setEditTarget] = useState<TeamResponse | null>(null);
  const [form, setForm] = useState<TeamRequest>(emptyForm());
  const [saving, setSaving] = useState(false);
  const [formError, setFormError] = useState('');

  const [expandedTeam, setExpandedTeam] = useState<number | null>(null);
  const [membersMap, setMembersMap] = useState<Record<number, TeamMemberResponse[]>>({});
  const [membersLoading, setMembersLoading] = useState<Record<number, boolean>>({});

  const [addMemberTeamId, setAddMemberTeamId] = useState<number | null>(null);
  const [newMemberUserId, setNewMemberUserId] = useState('');
  const [newMemberRole, setNewMemberRole] = useState('MEMBER');
  const [addMemberError, setAddMemberError] = useState('');

  const load = useCallback(async () => {
    setLoading(true);
    setError('');
    try {
      const list = await teamService.list();
      setTeams(list);
    } catch {
      setError('Failed to load teams.');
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

  const openEdit = (team: TeamResponse) => {
    setEditTarget(team);
    setForm({
      name: team.name,
      description: team.description ?? '',
      teamType: team.teamType,
      ownerUserId: team.ownerUserId,
    });
    setFormError('');
    setDialogOpen(true);
  };

  const handleSave = async () => {
    if (!form.name.trim()) { setFormError('Name is required.'); return; }
    setSaving(true);
    setFormError('');
    try {
      const payload: TeamRequest = { ...form, ownerUserId: form.ownerUserId || undefined };
      if (editTarget) {
        await teamService.update(editTarget.id, payload);
      } else {
        await teamService.create(payload);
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
    if (!window.confirm('Delete this team?')) return;
    try {
      await teamService.delete(id);
      if (expandedTeam === id) setExpandedTeam(null);
      load();
    } catch {
      setError('Delete failed.');
    }
  };

  const loadMembers = async (teamId: number) => {
    setMembersLoading(prev => ({ ...prev, [teamId]: true }));
    try {
      const members = await teamService.getMembers(teamId);
      setMembersMap(prev => ({ ...prev, [teamId]: members }));
    } catch {
      setMembersMap(prev => ({ ...prev, [teamId]: [] }));
    } finally {
      setMembersLoading(prev => ({ ...prev, [teamId]: false }));
    }
  };

  const toggleExpand = async (teamId: number) => {
    if (expandedTeam === teamId) { setExpandedTeam(null); return; }
    setExpandedTeam(teamId);
    if (!membersMap[teamId]) {
      await loadMembers(teamId);
    }
  };

  const handleAddMember = async (teamId: number) => {
    if (!newMemberUserId.trim()) { setAddMemberError('User ID is required.'); return; }
    setAddMemberError('');
    try {
      await teamService.addMember(teamId, { userId: Number(newMemberUserId), roleInTeam: newMemberRole });
      await loadMembers(teamId);
      setNewMemberUserId('');
      setNewMemberRole('MEMBER');
      setAddMemberTeamId(null);
    } catch {
      setAddMemberError('Failed to add member.');
    }
  };

  const handleRemoveMember = async (teamId: number, userId: number) => {
    try {
      await teamService.removeMember(teamId, userId);
      await loadMembers(teamId);
    } catch {
      setError('Failed to remove member.');
    }
  };

  return (
    <Box p={3}>
      <Stack direction="row" alignItems="center" justifyContent="space-between" mb={3}>
        <Stack direction="row" alignItems="center" spacing={1}>
          <GroupIcon color="primary" />
          <Typography variant="h5" fontWeight={600}>Teams</Typography>
        </Stack>
        <Button variant="contained" startIcon={<AddIcon />} onClick={openCreate}>
          Create Team
        </Button>
      </Stack>

      {error && <Alert severity="error" sx={{ mb: 2 }}>{error}</Alert>}
      {loading && <Typography color="text.secondary">Loading...</Typography>}

      <Grid container spacing={2}>
        {teams.map(team => (
          <Grid item xs={12} md={6} key={team.id}>
            <Card variant="outlined">
              <CardContent sx={{ pb: 0 }}>
                <Stack direction="row" alignItems="flex-start" justifyContent="space-between">
                  <Box flex={1}>
                    <Stack direction="row" alignItems="center" spacing={1} mb={0.5}>
                      <Typography variant="subtitle1" fontWeight={600}>{team.name}</Typography>
                      <Chip
                        label={team.teamType}
                        size="small"
                        color={teamTypeColorMap[team.teamType] ?? 'default'}
                      />
                    </Stack>
                    {team.description && (
                      <Typography variant="body2" color="text.secondary" mb={1}>
                        {team.description}
                      </Typography>
                    )}
                    <Stack direction="row" spacing={1} alignItems="center">
                      <Chip
                        icon={<GroupIcon />}
                        label={`${team.memberCount ?? 0} members`}
                        size="small"
                        variant="outlined"
                      />
                      {team.ownerUsername && (
                        <Typography variant="caption" color="text.secondary">
                          Owner: {team.ownerUsername}
                        </Typography>
                      )}
                    </Stack>
                  </Box>
                </Stack>
              </CardContent>

              <CardActions sx={{ justifyContent: 'space-between', px: 2, pt: 1 }}>
                <Button
                  size="small"
                  startIcon={expandedTeam === team.id ? <ExpandLessIcon /> : <ExpandMoreIcon />}
                  onClick={() => toggleExpand(team.id)}
                >
                  {expandedTeam === team.id ? 'Hide Members' : 'View Members'}
                </Button>
                <Stack direction="row" spacing={0.5}>
                  <Tooltip title="Edit">
                    <IconButton size="small" onClick={() => openEdit(team)}>
                      <EditIcon fontSize="small" />
                    </IconButton>
                  </Tooltip>
                  <Tooltip title="Delete">
                    <IconButton size="small" color="error" onClick={() => handleDelete(team.id)}>
                      <DeleteIcon fontSize="small" />
                    </IconButton>
                  </Tooltip>
                </Stack>
              </CardActions>

              <Collapse in={expandedTeam === team.id} unmountOnExit>
                <Divider />
                <Box px={2} py={1.5} bgcolor="grey.50">
                  <Stack direction="row" alignItems="center" justifyContent="space-between" mb={1}>
                    <Typography variant="subtitle2" fontWeight={600}>Members</Typography>
                    <Button
                      size="small"
                      startIcon={<AddIcon />}
                      onClick={() => {
                        setAddMemberTeamId(addMemberTeamId === team.id ? null : team.id);
                        setAddMemberError('');
                        setNewMemberUserId('');
                        setNewMemberRole('MEMBER');
                      }}
                    >
                      Add Member
                    </Button>
                  </Stack>

                  {addMemberTeamId === team.id && (
                    <Box mb={1.5}>
                      {addMemberError && <Alert severity="error" sx={{ mb: 1 }}>{addMemberError}</Alert>}
                      <Stack direction="row" spacing={1} flexWrap="wrap">
                        <TextField
                          label="User ID"
                          size="small"
                          value={newMemberUserId}
                          onChange={e => setNewMemberUserId(e.target.value)}
                          sx={{ width: 110 }}
                        />
                        <FormControl size="small" sx={{ width: 140 }}>
                          <InputLabel>Role</InputLabel>
                          <Select
                            label="Role"
                            value={newMemberRole}
                            onChange={e => setNewMemberRole(e.target.value)}
                          >
                            {TEAM_MEMBER_ROLES.map(r => (
                              <MenuItem key={r} value={r}>{r}</MenuItem>
                            ))}
                          </Select>
                        </FormControl>
                        <Button variant="contained" size="small" onClick={() => handleAddMember(team.id)}>
                          Add
                        </Button>
                        <Button size="small" onClick={() => setAddMemberTeamId(null)}>Cancel</Button>
                      </Stack>
                    </Box>
                  )}

                  {membersLoading[team.id] ? (
                    <Typography variant="body2" color="text.secondary">Loading...</Typography>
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
                        {(membersMap[team.id] ?? []).length === 0 ? (
                          <TableRow>
                            <TableCell colSpan={4} align="center">No members yet.</TableCell>
                          </TableRow>
                        ) : (
                          (membersMap[team.id] ?? []).map(m => (
                            <TableRow key={m.id}>
                              <TableCell>{m.username ?? m.userId}</TableCell>
                              <TableCell>{m.email ?? '—'}</TableCell>
                              <TableCell>
                                <Chip
                                  label={m.roleInTeam}
                                  size="small"
                                  color={memberRoleColorMap[m.roleInTeam] ?? 'default'}
                                />
                              </TableCell>
                              <TableCell align="right">
                                <IconButton
                                  size="small"
                                  color="error"
                                  onClick={() => handleRemoveMember(team.id, m.userId)}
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
            </Card>
          </Grid>
        ))}
        {!loading && teams.length === 0 && (
          <Grid item xs={12}>
            <Typography color="text.secondary" align="center">No teams found. Create your first team.</Typography>
          </Grid>
        )}
      </Grid>

      <Dialog open={dialogOpen} onClose={() => setDialogOpen(false)} maxWidth="sm" fullWidth>
        <DialogTitle>{editTarget ? 'Edit Team' : 'Create Team'}</DialogTitle>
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
            <FormControl fullWidth size="small">
              <InputLabel>Team Type</InputLabel>
              <Select
                label="Team Type"
                value={form.teamType ?? 'STANDARD'}
                onChange={e => setForm(f => ({ ...f, teamType: e.target.value }))}
              >
                {TEAM_TYPES.map(tt => (
                  <MenuItem key={tt} value={tt}>{tt}</MenuItem>
                ))}
              </Select>
            </FormControl>
            <TextField
              label="Owner User ID"
              fullWidth
              size="small"
              type="number"
              value={form.ownerUserId ?? ''}
              onChange={e =>
                setForm(f => ({ ...f, ownerUserId: e.target.value ? Number(e.target.value) : undefined }))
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
