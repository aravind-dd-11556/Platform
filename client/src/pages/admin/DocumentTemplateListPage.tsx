import React, { useEffect, useState } from 'react';
import {
  Box, Typography, Button, Paper, CircularProgress, Alert,
  Table, TableBody, TableCell, TableContainer, TableHead, TableRow,
  Dialog, DialogTitle, DialogContent, DialogActions, TextField, IconButton,
  Chip, MenuItem, Tooltip,
} from '@mui/material';
import { Add, Edit, Delete, PlayArrow } from '@mui/icons-material';
import { documentTemplateService } from '../../services/documentTemplateService';
import { DocumentTemplateRequest, DocumentTemplateResponse, TemplateFillResponse } from '../../types';

const DocumentTemplateListPage: React.FC = () => {
  const [templates, setTemplates] = useState<DocumentTemplateResponse[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);

  const [formOpen, setFormOpen] = useState(false);
  const [editId, setEditId] = useState<number | null>(null);
  const [form, setForm] = useState<DocumentTemplateRequest>({ name: '', content: '', format: 'HTML' });

  const [fillOpen, setFillOpen] = useState(false);
  const [fillTemplateId, setFillTemplateId] = useState<number | null>(null);
  const [fillRecordId, setFillRecordId] = useState('');
  const [fillResult, setFillResult] = useState<TemplateFillResponse | null>(null);

  const loadTemplates = async () => {
    try {
      setLoading(true);
      const data = await documentTemplateService.list();
      setTemplates(data);
      setError(null);
    } catch (err) {
      setError((err as { message?: string })?.message || 'Failed to load templates');
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => { loadTemplates(); }, []);

  const handleSave = async () => {
    try {
      if (editId) {
        await documentTemplateService.update(editId, form);
      } else {
        await documentTemplateService.create(form);
      }
      setFormOpen(false);
      setEditId(null);
      setForm({ name: '', content: '', format: 'HTML' });
      loadTemplates();
    } catch (err) {
      setError((err as { message?: string })?.message || 'Save failed');
    }
  };

  const handleEdit = (t: DocumentTemplateResponse) => {
    setEditId(t.id);
    setForm({ name: t.name, description: t.description, entityId: t.entityId, content: t.content, format: t.format, category: t.category, placeholders: t.placeholders });
    setFormOpen(true);
  };

  const handleDelete = async (id: number) => {
    if (!window.confirm('Delete this template?')) return;
    try {
      await documentTemplateService.delete(id);
      loadTemplates();
    } catch (err) {
      setError((err as { message?: string })?.message || 'Delete failed');
    }
  };

  const handleFill = async () => {
    if (!fillTemplateId) return;
    try {
      const result = await documentTemplateService.fill(fillTemplateId, {
        recordId: fillRecordId ? Number(fillRecordId) : undefined,
      });
      setFillResult(result);
    } catch (err) {
      setError((err as { message?: string })?.message || 'Fill failed');
    }
  };

  return (
    <Box sx={{ p: 3 }}>
      <Box sx={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', mb: 3 }}>
        <Typography variant="h5">Document Templates</Typography>
        <Button variant="contained" startIcon={<Add />} onClick={() => { setEditId(null); setForm({ name: '', content: '', format: 'HTML' }); setFormOpen(true); }}>
          New Template
        </Button>
      </Box>

      {error && <Alert severity="error" sx={{ mb: 2 }} onClose={() => setError(null)}>{error}</Alert>}

      {loading ? (
        <Box sx={{ textAlign: 'center', py: 4 }}><CircularProgress /></Box>
      ) : (
        <TableContainer component={Paper}>
          <Table size="small">
            <TableHead>
              <TableRow>
                <TableCell>Name</TableCell>
                <TableCell>Format</TableCell>
                <TableCell>Category</TableCell>
                <TableCell>Placeholders</TableCell>
                <TableCell>Created</TableCell>
                <TableCell align="right">Actions</TableCell>
              </TableRow>
            </TableHead>
            <TableBody>
              {templates.length === 0 ? (
                <TableRow>
                  <TableCell colSpan={6} sx={{ textAlign: 'center', py: 4 }}>
                    <Typography color="text.secondary">No templates yet.</Typography>
                  </TableCell>
                </TableRow>
              ) : (
                templates.map(t => (
                  <TableRow key={t.id} hover>
                    <TableCell>
                      <Typography variant="body2" fontWeight={500}>{t.name}</Typography>
                      {t.description && <Typography variant="caption" color="text.secondary">{t.description}</Typography>}
                    </TableCell>
                    <TableCell><Chip label={t.format} size="small" variant="outlined" /></TableCell>
                    <TableCell>{t.category || '-'}</TableCell>
                    <TableCell>
                      {t.placeholders?.map(p => <Chip key={p} label={`{{${p}}}`} size="small" sx={{ mr: 0.5, mb: 0.5 }} />) || '-'}
                    </TableCell>
                    <TableCell>
                      <Typography variant="caption">{new Date(t.createdAt).toLocaleDateString()}</Typography>
                    </TableCell>
                    <TableCell align="right">
                      <Tooltip title="Fill Template">
                        <IconButton size="small" onClick={() => { setFillTemplateId(t.id); setFillRecordId(''); setFillResult(null); setFillOpen(true); }}>
                          <PlayArrow />
                        </IconButton>
                      </Tooltip>
                      <Tooltip title="Edit">
                        <IconButton size="small" onClick={() => handleEdit(t)}><Edit /></IconButton>
                      </Tooltip>
                      <Tooltip title="Delete">
                        <IconButton size="small" color="error" onClick={() => handleDelete(t.id)}><Delete /></IconButton>
                      </Tooltip>
                    </TableCell>
                  </TableRow>
                ))
              )}
            </TableBody>
          </Table>
        </TableContainer>
      )}

      {/* Create/Edit Dialog */}
      <Dialog open={formOpen} onClose={() => setFormOpen(false)} maxWidth="md" fullWidth>
        <DialogTitle>{editId ? 'Edit Template' : 'New Template'}</DialogTitle>
        <DialogContent>
          <TextField label="Name" fullWidth margin="normal" value={form.name} onChange={e => setForm({ ...form, name: e.target.value })} required />
          <TextField label="Description" fullWidth margin="normal" value={form.description || ''} onChange={e => setForm({ ...form, description: e.target.value })} />
          <TextField label="Entity ID (optional)" fullWidth margin="normal" type="number" value={form.entityId || ''} onChange={e => setForm({ ...form, entityId: e.target.value ? Number(e.target.value) : undefined })} />
          <TextField label="Format" fullWidth margin="normal" select value={form.format || 'HTML'} onChange={e => setForm({ ...form, format: e.target.value })}>
            <MenuItem value="HTML">HTML</MenuItem>
            <MenuItem value="MARKDOWN">Markdown</MenuItem>
            <MenuItem value="PLAIN">Plain Text</MenuItem>
          </TextField>
          <TextField label="Category" fullWidth margin="normal" value={form.category || ''} onChange={e => setForm({ ...form, category: e.target.value })} />
          <TextField
            label="Content"
            fullWidth
            margin="normal"
            multiline
            minRows={8}
            value={form.content}
            onChange={e => setForm({ ...form, content: e.target.value })}
            helperText="Use {{placeholder}} syntax for dynamic values"
            required
          />
        </DialogContent>
        <DialogActions>
          <Button onClick={() => setFormOpen(false)}>Cancel</Button>
          <Button variant="contained" onClick={handleSave} disabled={!form.name || !form.content}>Save</Button>
        </DialogActions>
      </Dialog>

      {/* Fill Template Dialog */}
      <Dialog open={fillOpen} onClose={() => setFillOpen(false)} maxWidth="md" fullWidth>
        <DialogTitle>Fill Template</DialogTitle>
        <DialogContent>
          <TextField
            label="Record ID (optional)"
            fullWidth
            margin="normal"
            type="number"
            value={fillRecordId}
            onChange={e => setFillRecordId(e.target.value)}
            helperText="Provide a record ID to auto-fill placeholders from record data"
          />
          <Button variant="outlined" onClick={handleFill} sx={{ mt: 1, mb: 2 }}>Fill</Button>

          {fillResult && (
            <Box>
              {fillResult.unresolvedPlaceholders.length > 0 && (
                <Alert severity="warning" sx={{ mb: 1 }}>
                  Unresolved: {fillResult.unresolvedPlaceholders.join(', ')}
                </Alert>
              )}
              <Paper sx={{ p: 2, mt: 1, maxHeight: 400, overflow: 'auto' }}>
                <pre style={{ whiteSpace: 'pre-wrap', margin: 0, fontFamily: 'inherit' }}>{fillResult.filledContent}</pre>
              </Paper>
            </Box>
          )}
        </DialogContent>
        <DialogActions>
          <Button onClick={() => setFillOpen(false)}>Close</Button>
        </DialogActions>
      </Dialog>
    </Box>
  );
};

export default DocumentTemplateListPage;
