import React, { useEffect, useState } from 'react';
import {
  Box, Typography, Button, CircularProgress, Alert, Paper, Grid,
  Card, CardContent, Divider, FormControl, InputLabel, Select, MenuItem,
  Checkbox, FormControlLabel, TextField, Stepper, Step, StepLabel,
  List, ListItem, Chip,
} from '@mui/material';
import { ArrowBack, Send } from '@mui/icons-material';
import { useNavigate, useParams } from 'react-router-dom';
import { sandboxService } from '../../services/sandboxService';
import { SandboxResponse, EntityDefinition, ApiResponse } from '../../types';
import api from '../../services/api';

const SandboxPromotionPage: React.FC = () => {
  const navigate = useNavigate();
  const { id } = useParams<{ id: string }>();
  const [sandbox, setSandbox] = useState<SandboxResponse | null>(null);
  const [entities, setEntities] = useState<EntityDefinition[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);
  const [promoting, setPromoting] = useState(false);

  const [activeStep, setActiveStep] = useState(0);
  const [targetTenantId, setTargetTenantId] = useState<number>(1);
  const [promotionType, setPromotionType] = useState<string>('PARTIAL');
  const [selectedEntityIds, setSelectedEntityIds] = useState<number[]>([]);
  const [selectedEntityNames, setSelectedEntityNames] = useState<string[]>([]);

  const steps = ['Select Target', 'Choose Type', 'Select Entities', 'Review & Confirm'];

  const loadData = async () => {
    if (!id) return;
    try {
      setLoading(true);
      const [sandboxData, entRes] = await Promise.all([
        sandboxService.get(Number(id)),
        api.get<ApiResponse<{ content: EntityDefinition[] }>>('/meta/entities?page=0&size=100')
          .then(r => r.data.data),
      ]);
      setSandbox(sandboxData);
      const entList = Array.isArray(entRes) ? entRes : entRes.content || [];
      setEntities(entList);
      setError(null);
    } catch (err) {
      setError((err as { message?: string })?.message || 'Failed to load sandbox');
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => { loadData(); }, [id]);

  const handleEntityToggle = (entityId: number, entityName: string) => {
    if (selectedEntityIds.includes(entityId)) {
      setSelectedEntityIds(prev => prev.filter(id => id !== entityId));
      setSelectedEntityNames(prev => prev.filter(name => name !== entityName));
    } else {
      setSelectedEntityIds(prev => [...prev, entityId]);
      setSelectedEntityNames(prev => [...prev, entityName]);
    }
  };

  const handlePromote = async () => {
    if (!id) return;
    if (promotionType === 'PARTIAL' && selectedEntityIds.length === 0) {
      setError('Please select at least one entity to promote');
      return;
    }
    try {
      setPromoting(true);
      await sandboxService.promote(Number(id), {
        targetTenantId,
        promotionType,
        entitiesPromoted: promotionType === 'PARTIAL' ? selectedEntityIds : undefined,
        entityNames: promotionType === 'PARTIAL' ? selectedEntityNames : undefined,
      });
      setError(null);
      alert('Promotion started successfully!');
      navigate(`/admin/sandboxes/${id}`);
    } catch (err) {
      setError((err as { message?: string })?.message || 'Failed to promote sandbox');
    } finally {
      setPromoting(false);
    }
  };

  const canProceed = () => {
    if (activeStep === 0) return targetTenantId > 0;
    if (activeStep === 1) return !!promotionType;
    if (activeStep === 2) return promotionType === 'FULL' || selectedEntityIds.length > 0;
    return true;
  };

  if (loading) return <Box sx={{ p: 3, textAlign: 'center' }}><CircularProgress /></Box>;
  if (!sandbox) return <Alert severity="error">Sandbox not found</Alert>;

  return (
    <Box sx={{ p: 3 }}>
      <Box sx={{ display: 'flex', alignItems: 'center', mb: 3 }}>
        <Button startIcon={<ArrowBack />} onClick={() => navigate(`/admin/sandboxes/${id}`)} sx={{ mr: 2 }}>
          Back
        </Button>
        <Typography variant="h5" sx={{ flexGrow: 1 }}>Promote Sandbox: {sandbox.sandboxName}</Typography>
      </Box>

      {error && <Alert severity="error" sx={{ mb: 2 }} onClose={() => setError(null)}>{error}</Alert>}

      <Paper sx={{ p: 3, mb: 3 }}>
        <Stepper activeStep={activeStep}>
          {steps.map((label) => (
            <Step key={label}>
              <StepLabel>{label}</StepLabel>
            </Step>
          ))}
        </Stepper>
      </Paper>

      <Card>
        <CardContent>
          {activeStep === 0 && (
            <Box>
              <Typography variant="h6" gutterBottom>Select Target Tenant</Typography>
              <Divider sx={{ mb: 2 }} />
              <TextField
                fullWidth type="number" label="Target Tenant ID"
                value={targetTenantId}
                onChange={e => setTargetTenantId(Number(e.target.value))}
                helperText="Enter the production tenant ID to promote to"
              />
            </Box>
          )}

          {activeStep === 1 && (
            <Box>
              <Typography variant="h6" gutterBottom>Choose Promotion Type</Typography>
              <Divider sx={{ mb: 2 }} />
              <FormControl fullWidth>
                <InputLabel>Promotion Type</InputLabel>
                <Select value={promotionType} label="Promotion Type"
                  onChange={e => setPromotionType(e.target.value)}>
                  <MenuItem value="FULL">Full (All Data & Schema)</MenuItem>
                  <MenuItem value="PARTIAL">Partial (Selected Entities)</MenuItem>
                  <MenuItem value="SCHEMA_ONLY">Schema Only</MenuItem>
                  <MenuItem value="DATA_ONLY">Data Only</MenuItem>
                </Select>
              </FormControl>
              <Alert severity="info" sx={{ mt: 2 }}>
                <strong>Full:</strong> Promotes all entity schemas and data.<br />
                <strong>Partial:</strong> Promotes only selected entities.<br />
                <strong>Schema Only:</strong> Promotes entity definitions without data.<br />
                <strong>Data Only:</strong> Promotes data without schema changes.
              </Alert>
            </Box>
          )}

          {activeStep === 2 && (
            <Box>
              <Typography variant="h6" gutterBottom>Select Entities to Promote</Typography>
              <Divider sx={{ mb: 2 }} />
              {promotionType === 'FULL' ? (
                <Alert severity="info">All entities will be promoted (Full promotion selected)</Alert>
              ) : (
                <List>
                  {entities.map(entity => (
                    <ListItem key={entity.id} dense>
                      <FormControlLabel
                        control={
                          <Checkbox
                            checked={selectedEntityIds.includes(entity.id)}
                            onChange={() => handleEntityToggle(entity.id, entity.name)}
                          />
                        }
                        label={
                          <Box sx={{ display: 'flex', alignItems: 'center', gap: 1 }}>
                            <Typography>{entity.label || entity.name}</Typography>
                            {entity.isSystem && <Chip label="System" size="small" />}
                          </Box>
                        }
                      />
                    </ListItem>
                  ))}
                </List>
              )}
            </Box>
          )}

          {activeStep === 3 && (
            <Box>
              <Typography variant="h6" gutterBottom>Review & Confirm</Typography>
              <Divider sx={{ mb: 2 }} />
              <Grid container spacing={2}>
                <Grid item xs={12} sm={6}>
                  <Typography variant="caption" color="text.secondary">Target Tenant ID</Typography>
                  <Typography variant="body2">{targetTenantId}</Typography>
                </Grid>
                <Grid item xs={12} sm={6}>
                  <Typography variant="caption" color="text.secondary">Promotion Type</Typography>
                  <Typography variant="body2">{promotionType}</Typography>
                </Grid>
                <Grid item xs={12}>
                  <Typography variant="caption" color="text.secondary">Entities to Promote</Typography>
                  {promotionType === 'FULL' ? (
                    <Typography variant="body2">All entities</Typography>
                  ) : (
                    <Box sx={{ display: 'flex', flexWrap: 'wrap', gap: 0.5, mt: 0.5 }}>
                      {selectedEntityNames.map(name => (
                        <Chip key={name} label={name} size="small" />
                      ))}
                    </Box>
                  )}
                </Grid>
              </Grid>
              <Alert severity="warning" sx={{ mt: 2 }}>
                This will copy data from the sandbox to the production tenant. Please review carefully before proceeding.
              </Alert>
            </Box>
          )}

          <Box sx={{ display: 'flex', justifyContent: 'space-between', mt: 3 }}>
            <Button
              disabled={activeStep === 0}
              onClick={() => setActiveStep(prev => prev - 1)}
            >
              Back
            </Button>
            <Box>
              {activeStep < steps.length - 1 ? (
                <Button
                  variant="contained"
                  onClick={() => setActiveStep(prev => prev + 1)}
                  disabled={!canProceed()}
                >
                  Next
                </Button>
              ) : (
                <Button
                  variant="contained"
                  color="primary"
                  startIcon={<Send />}
                  onClick={handlePromote}
                  disabled={promoting || !canProceed()}
                >
                  {promoting ? 'Promoting...' : 'Promote Now'}
                </Button>
              )}
            </Box>
          </Box>
        </CardContent>
      </Card>
    </Box>
  );
};

export default SandboxPromotionPage;
