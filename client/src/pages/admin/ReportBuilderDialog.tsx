import React, { useEffect, useState } from 'react';
import {
  Dialog, DialogTitle, DialogContent, DialogActions, Button, TextField,
  FormControl, InputLabel, Select, MenuItem, Switch, FormControlLabel,
  Typography, Chip, Box, Alert,
} from '@mui/material';
import { reportService } from '../../services/reportService';
import { ReportRequest, ReportResponse, EntityDefinition } from '../../types';
import api from '../../services/api';
import { ApiResponse } from '../../types';

interface Props {
  open: boolean;
  onClose: (saved?: boolean) => void;
  editingReport: ReportResponse | null;
}

const ReportBuilderDialog: React.FC<Props> = ({ open, onClose, editingReport }) => {
  const [name, setName] = useState('');
  const [description, setDescription] = useState('');
  const [entityDefinitionId, setEntityDefinitionId] = useState<number>(0);
  const [reportType, setReportType] = useState<'AGGREGATE' | 'TABULAR'>('AGGREGATE');
  const [metricFunction, setMetricFunction] = useState('COUNT');
  const [metricField, setMetricField] = useState('');
  const [groupByFields, setGroupByFields] = useState<string[]>([]);
  const [isPublic, setIsPublic] = useState(false);
  const [saving, setSaving] = useState(false);
  const [error, setError] = useState<string | null>(null);

  const [entities, setEntities] = useState<EntityDefinition[]>([]);
  const [fields, setFields] = useState<{ name: string; label: string; fieldType: string }[]>([]);

  useEffect(() => {
    if (!open) return;
    api.get<ApiResponse<{ content: EntityDefinition[] }>>('/meta/entities?page=0&size=100')
      .then(r => {
        const data = r.data.data;
        setEntities(Array.isArray(data) ? data : data.content || []);
      })
      .catch(() => {});
  }, [open]);

  useEffect(() => {
    if (editingReport) {
      setName(editingReport.name);
      setDescription(editingReport.description || '');
      setEntityDefinitionId(editingReport.entityDefinitionId);
      setReportType(editingReport.reportType as 'AGGREGATE' | 'TABULAR');
      setMetricFunction(editingReport.metricFunction || 'COUNT');
      setMetricField(editingReport.metricField || '');
      setGroupByFields(editingReport.groupByFields || []);
      setIsPublic(editingReport.isPublic);
    } else {
      setName(''); setDescription(''); setEntityDefinitionId(0);
      setReportType('AGGREGATE'); setMetricFunction('COUNT');
      setMetricField(''); setGroupByFields([]); setIsPublic(false);
    }
    setError(null);
  }, [editingReport, open]);

  useEffect(() => {
    if (!entityDefinitionId) { setFields([]); return; }
    api.get<ApiResponse<{ name: string; label: string; fieldType: string }[]>>(
      `/meta/entities/${entityDefinitionId}/fields`
    ).then(r => setFields(r.data.data)).catch(() => setFields([]));
  }, [entityDefinitionId]);

  const handleSave = async () => {
    if (!name.trim() || !entityDefinitionId) return;
    try {
      setSaving(true);
      const req: ReportRequest = {
        name, description, entityDefinitionId, reportType,
        metricFunction, metricField: metricField || undefined,
        groupByFields: groupByFields.length > 0 ? groupByFields : undefined,
        isPublic,
      };
      if (editingReport) {
        await reportService.update(editingReport.id, req);
      } else {
        await reportService.create(req);
      }
      onClose(true);
    } catch (err) {
      setError((err as { message?: string })?.message || 'Failed to save');
    } finally {
      setSaving(false);
    }
  };

  const toggleGroupByField = (fieldName: string) => {
    setGroupByFields(prev =>
      prev.includes(fieldName) ? prev.filter(f => f !== fieldName) : [...prev, fieldName]
    );
  };

  return (
    <Dialog open={open} onClose={() => onClose()} maxWidth="sm" fullWidth>
      <DialogTitle>{editingReport ? 'Edit Report' : 'Create Report'}</DialogTitle>
      <DialogContent>
        {error && <Alert severity="error" sx={{ mb: 2 }}>{error}</Alert>}
        <Box sx={{ display: 'flex', flexDirection: 'column', gap: 2, mt: 1 }}>
          <TextField fullWidth label="Report Name" value={name} onChange={e => setName(e.target.value)} />
          <TextField fullWidth label="Description" value={description}
            onChange={e => setDescription(e.target.value)} multiline rows={2} />

          <FormControl fullWidth>
            <InputLabel>Entity</InputLabel>
            <Select value={entityDefinitionId || ''} label="Entity"
              onChange={e => setEntityDefinitionId(Number(e.target.value))}>
              {entities.map(ent => (
                <MenuItem key={ent.id} value={ent.id}>{ent.label || ent.name}</MenuItem>
              ))}
            </Select>
          </FormControl>

          <FormControl fullWidth>
            <InputLabel>Report Type</InputLabel>
            <Select value={reportType} label="Report Type"
              onChange={e => setReportType(e.target.value as 'AGGREGATE' | 'TABULAR')}>
              <MenuItem value="AGGREGATE">Aggregate</MenuItem>
              <MenuItem value="TABULAR">Tabular</MenuItem>
            </Select>
          </FormControl>

          {reportType === 'AGGREGATE' && (
            <>
              <FormControl fullWidth>
                <InputLabel>Metric Function</InputLabel>
                <Select value={metricFunction} label="Metric Function"
                  onChange={e => setMetricFunction(e.target.value)}>
                  {['COUNT', 'SUM', 'AVG', 'MAX', 'MIN'].map(m => (
                    <MenuItem key={m} value={m}>{m}</MenuItem>
                  ))}
                </Select>
              </FormControl>

              {metricFunction !== 'COUNT' && fields.length > 0 && (
                <FormControl fullWidth>
                  <InputLabel>Metric Field</InputLabel>
                  <Select value={metricField} label="Metric Field"
                    onChange={e => setMetricField(e.target.value)}>
                    <MenuItem value="">None</MenuItem>
                    {fields.map(f => (
                      <MenuItem key={f.name} value={f.name}>{f.label || f.name}</MenuItem>
                    ))}
                  </Select>
                </FormControl>
              )}

              {fields.length > 0 && (
                <Box>
                  <Typography variant="body2" gutterBottom>Group By Fields</Typography>
                  <Box sx={{ display: 'flex', flexWrap: 'wrap', gap: 0.5 }}>
                    {fields.map(f => (
                      <Chip
                        key={f.name} label={f.label || f.name} size="small"
                        onClick={() => toggleGroupByField(f.name)}
                        color={groupByFields.includes(f.name) ? 'primary' : 'default'}
                        variant={groupByFields.includes(f.name) ? 'filled' : 'outlined'}
                      />
                    ))}
                  </Box>
                </Box>
              )}
            </>
          )}

          <FormControlLabel
            control={<Switch checked={isPublic} onChange={e => setIsPublic(e.target.checked)} />}
            label="Public"
          />
        </Box>
      </DialogContent>
      <DialogActions>
        <Button onClick={() => onClose()}>Cancel</Button>
        <Button variant="contained" onClick={handleSave}
          disabled={saving || !name.trim() || !entityDefinitionId}>
          {saving ? 'Saving...' : editingReport ? 'Update' : 'Create'}
        </Button>
      </DialogActions>
    </Dialog>
  );
};

export default ReportBuilderDialog;
