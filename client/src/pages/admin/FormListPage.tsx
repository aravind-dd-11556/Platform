import React, { useEffect, useState } from 'react';
import {
  Box, Typography, Button, IconButton, Chip, CircularProgress, Alert,
  Dialog, DialogTitle, DialogContent, DialogActions, TextField, FormControl,
  InputLabel, Select, MenuItem, Table, TableBody, TableCell, TableContainer,
  TableHead, TableRow, Paper, Tooltip, Snackbar,
} from '@mui/material';
import {
  Add, Edit, Delete, Publish, Unpublished, Visibility, ContentCopy, Assignment,
} from '@mui/icons-material';
import { useNavigate } from 'react-router-dom';
import { formService } from '../../services/formService';
import { FormResponse, EntityDefinition, ApiResponse } from '../../types';
import api from '../../services/api';

const FormListPage: React.FC = () => {
  const navigate = useNavigate();
  const [forms, setForms] = useState<FormResponse[]>([]);
  const [entities, setEntities] = useState<EntityDefinition[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);
  const [createOpen, setCreateOpen] = useState(false);
  const [creating, setCreating] = useState(false);
  const [copyMsg, setCopyMsg] = useState(false);

  const [newName, setNewName] = useState('');
  const [newDesc, setNewDesc] = useState('');
  const [newType, setNewType] = useState<'FORM' | 'SURVEY'>('FORM');
  const [newEntityId, setNewEntityId] = useState<number>(0);

  const loadData = async () => {
    try {
      setLoading(true);
      const [formList, entRes] = await Promise.all([
        formService.list(),
        api.get<ApiResponse<{ content: EntityDefinition[] }>>('/meta/entities?page=0&size=100')
          .then(r => r.data.data),
      ]);
      setForms(formList);
      const entList = Array.isArray(entRes) ? entRes : entRes.content || [];
      setEntities(entList);
      setError(null);
    } catch (err) {
      setError((err as { message?: string })?.message || 'Failed to load forms');
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => { loadData(); }, []);

  const handleCreate = async () => {
    if (!newName.trim() || !newEntityId) return;
    try {
      setCreating(true);
      const created = await formService.create({
        name: newName, description: newDesc, formType: newType,
        entityDefinitionId: newEntityId,
      });
      setCreateOpen(false);
      setNewName(''); setNewDesc(''); setNewType('FORM'); setNewEntityId(0);
      navigate(`/admin/forms/${created.id}/edit`);
    } catch (err) {
      setError((err as { message?: string })?.message || 'Failed to create form');
    } finally {
      setCreating(false);
    }
  };

  const handleDelete = async (id: number) => {
    if (!window.confirm('Delete this form?')) return;
    try {
      await formService.delete(id);
      setForms(prev => prev.filter(f => f.id !== id));
    } catch (err) {
      setError((err as { message?: string })?.message || 'Failed to delete');
    }
  };

  const handleTogglePublish = async (form: FormResponse) => {
    try {
      const updated = form.isPublished
        ? await formService.unpublish(form.id)
        : await formService.publish(form.id);
      setForms(prev => prev.map(f => f.id === form.id ? updated : f));
    } catch (err) {
      setError((err as { message?: string })?.message || 'Failed to update');
    }
  };

  const copyPublicUrl = (slug: string) => {
    const url = `${window.location.origin}/forms/${slug}`;
    navigator.clipboard.writeText(url);
    setCopyMsg(true);
  };

  const getEntityName = (entityId: number) => {
    const ent = entities.find(e => e.id === entityId);
    return ent ? (ent.label || ent.name) : `Entity #${entityId}`;
  };

  if (loading) return <Box sx={{ p: 3, textAlign: 'center' }}><CircularProgress /></Box>;

  return (
    <Box sx={{ p: 3 }}>
      <Box sx={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', mb: 3 }}>
        <Typography variant="h5">Forms & Surveys</Typography>
        <Button variant="contained" startIcon={<Add />} onClick={() => setCreateOpen(true)}>
          New Form
        </Button>
      </Box>

      {error && <Alert severity="error" sx={{ mb: 2 }} onClose={() => setError(null)}>{error}</Alert>}

      {forms.length === 0 ? (
        <Box sx={{ textAlign: 'center', py: 8 }}>
          <Assignment sx={{ fontSize: 64, color: 'text.disabled', mb: 2 }} />
          <Typography color="text.secondary">No forms yet. Create one to get started.</Typography>
        </Box>
      ) : (
        <TableContainer component={Paper}>
          <Table>
            <TableHead>
              <TableRow>
                <TableCell>Name</TableCell>
                <TableCell>Type</TableCell>
                <TableCell>Entity</TableCell>
                <TableCell>Status</TableCell>
                <TableCell align="right">Responses</TableCell>
                <TableCell>Slug</TableCell>
                <TableCell align="right">Actions</TableCell>
              </TableRow>
            </TableHead>
            <TableBody>
              {forms.map(form => (
                <TableRow key={form.id} hover>
                  <TableCell>
                    <Typography variant="body2" fontWeight={500}>{form.name}</Typography>
                    {form.description && (
                      <Typography variant="caption" color="text.secondary">{form.description}</Typography>
                    )}
                  </TableCell>
                  <TableCell>
                    <Chip
                      label={form.formType}
                      size="small"
                      color={form.formType === 'SURVEY' ? 'secondary' : 'primary'}
                      variant="outlined"
                    />
                  </TableCell>
                  <TableCell>{getEntityName(form.entityDefinitionId)}</TableCell>
                  <TableCell>
                    <Chip
                      label={form.isPublished ? 'Published' : 'Draft'}
                      size="small"
                      color={form.isPublished ? 'success' : 'default'}
                    />
                    {form.isPublic && (
                      <Chip label="Public" size="small" variant="outlined" sx={{ ml: 0.5 }} />
                    )}
                  </TableCell>
                  <TableCell align="right">{form.responseCount || 0}</TableCell>
                  <TableCell>
                    <Typography variant="caption" sx={{ fontFamily: 'monospace' }}>{form.slug}</Typography>
                  </TableCell>
                  <TableCell align="right">
                    <Tooltip title="Edit">
                      <IconButton size="small" onClick={() => navigate(`/admin/forms/${form.id}/edit`)}>
                        <Edit fontSize="small" />
                      </IconButton>
                    </Tooltip>
                    <Tooltip title={form.isPublished ? 'Unpublish' : 'Publish'}>
                      <IconButton size="small" onClick={() => handleTogglePublish(form)}>
                        {form.isPublished ? <Unpublished fontSize="small" /> : <Publish fontSize="small" />}
                      </IconButton>
                    </Tooltip>
                    <Tooltip title="View Responses">
                      <IconButton size="small" onClick={() => navigate(`/admin/forms/${form.id}/responses`)}>
                        <Visibility fontSize="small" />
                      </IconButton>
                    </Tooltip>
                    <Tooltip title="Copy Public URL">
                      <IconButton size="small" onClick={() => copyPublicUrl(form.slug)}>
                        <ContentCopy fontSize="small" />
                      </IconButton>
                    </Tooltip>
                    <Tooltip title="Delete">
                      <IconButton size="small" color="error" onClick={() => handleDelete(form.id)}>
                        <Delete fontSize="small" />
                      </IconButton>
                    </Tooltip>
                  </TableCell>
                </TableRow>
              ))}
            </TableBody>
          </Table>
        </TableContainer>
      )}

      {/* Create Form Dialog */}
      <Dialog open={createOpen} onClose={() => setCreateOpen(false)} maxWidth="sm" fullWidth>
        <DialogTitle>Create Form</DialogTitle>
        <DialogContent>
          <TextField
            autoFocus fullWidth label="Form Name" value={newName}
            onChange={e => setNewName(e.target.value)} sx={{ mt: 1 }}
          />
          <TextField
            fullWidth label="Description" value={newDesc} multiline rows={2}
            onChange={e => setNewDesc(e.target.value)} sx={{ mt: 2 }}
          />
          <FormControl fullWidth sx={{ mt: 2 }}>
            <InputLabel>Type</InputLabel>
            <Select value={newType} label="Type"
              onChange={e => setNewType(e.target.value as 'FORM' | 'SURVEY')}>
              <MenuItem value="FORM">Form</MenuItem>
              <MenuItem value="SURVEY">Survey</MenuItem>
            </Select>
          </FormControl>
          <FormControl fullWidth sx={{ mt: 2 }}>
            <InputLabel>Entity</InputLabel>
            <Select value={newEntityId || ''} label="Entity"
              onChange={e => setNewEntityId(Number(e.target.value))}>
              {entities.map(ent => (
                <MenuItem key={ent.id} value={ent.id}>{ent.label || ent.name}</MenuItem>
              ))}
            </Select>
          </FormControl>
        </DialogContent>
        <DialogActions>
          <Button onClick={() => setCreateOpen(false)}>Cancel</Button>
          <Button variant="contained" onClick={handleCreate}
            disabled={creating || !newName.trim() || !newEntityId}>
            {creating ? 'Creating...' : 'Create'}
          </Button>
        </DialogActions>
      </Dialog>

      <Snackbar open={copyMsg} autoHideDuration={2000} onClose={() => setCopyMsg(false)}
        message="Public URL copied to clipboard" />
    </Box>
  );
};

export default FormListPage;
