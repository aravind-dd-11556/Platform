import React, { useState, useEffect } from 'react';
import { useParams, useNavigate } from 'react-router-dom';
import {
  Box,
  Tabs,
  Tab,
  Typography,
  Paper,
  TextField,
  Button,
  Switch,
  FormControlLabel,
  FormControl,
  InputLabel,
  Select,
  MenuItem,
  Divider,
  CircularProgress,
  Alert,
} from '@mui/material';
import ArrowBackIcon from '@mui/icons-material/ArrowBack';
import SaveIcon from '@mui/icons-material/Save';
import { BlueprintCanvasWithProvider } from '@/components/blueprint/BlueprintCanvas';
import { workflowService } from '@/services/workflowService';
import { useAppSelector, useAppDispatch } from '@/store/hooks';
import { fetchEntities } from '@/store/entitySlice';
import type { MetaWorkflow } from '@/types';

export const BlueprintPage: React.FC = () => {
  const { id } = useParams<{ id: string }>();
  const navigate = useNavigate();
  const dispatch = useAppDispatch();
  const { entities } = useAppSelector((state) => state.entities);
  const [activeTab, setActiveTab] = useState(0);
  const [workflow, setWorkflow] = useState<MetaWorkflow | null>(null);
  const [loading, setLoading] = useState(true);
  const [saving, setSaving] = useState(false);
  const [error, setError] = useState<string | null>(null);

  // Form state for settings
  const [name, setName] = useState('');
  const [description, setDescription] = useState('');
  const [isActive, setIsActive] = useState(true);
  const [entityDefinitionId, setEntityDefinitionId] = useState<number | ''>('');

  useEffect(() => {
    if (entities.length === 0) {
      dispatch(fetchEntities());
    }
  }, [dispatch, entities.length]);

  useEffect(() => {
    if (id && id !== 'new') {
      loadWorkflow(Number(id));
    } else {
      setLoading(false);
    }
  }, [id]);

  const loadWorkflow = async (workflowId: number) => {
    try {
      setLoading(true);
      const data = await workflowService.getById(workflowId);
      setWorkflow(data);
      setName(data.name);
      setDescription(data.description || '');
      setIsActive(data.active);
      setEntityDefinitionId(data.entityDefinitionId || '');
    } catch (err) {
      setError('Failed to load workflow');
      console.error(err);
    } finally {
      setLoading(false);
    }
  };

  const handleSaveSettings = async () => {
    try {
      setSaving(true);
      if (workflow?.id) {
        await workflowService.update(workflow.id, {
          name,
          description,
        });
        await loadWorkflow(workflow.id);
      } else {
        if (!entityDefinitionId) {
          setError('Please select an entity for this workflow');
          setSaving(false);
          return;
        }
        const created = await workflowService.create({
          name,
          description,
          triggerType: 'RECORD_CREATED',
          entityDefinitionId: entityDefinitionId as number,
          active: isActive,
        });
        navigate(`/admin/blueprints/${created.id}`);
      }
    } catch (err) {
      setError('Failed to save workflow settings');
      console.error(err);
    } finally {
      setSaving(false);
    }
  };

  const handleCanvasSave = () => {
    if (workflow?.id) {
      loadWorkflow(workflow.id);
    }
  };

  if (loading) {
    return (
      <Box display="flex" justifyContent="center" alignItems="center" height="80vh">
        <CircularProgress />
      </Box>
    );
  }

  return (
    <Box sx={{ height: '100vh', display: 'flex', flexDirection: 'column' }}>
      {/* Header */}
      <Box
        sx={{
          p: 2,
          borderBottom: 1,
          borderColor: 'divider',
          bgcolor: 'background.paper',
        }}
      >
        <Box display="flex" alignItems="center" gap={2}>
          <Button
            startIcon={<ArrowBackIcon />}
            onClick={() => navigate('/admin/blueprints')}
          >
            Back to Blueprints
          </Button>
          <Typography variant="h5" flex={1}>
            {workflow?.name || 'New Workflow'}
          </Typography>
          {workflow && (
            <Box
              sx={{
                px: 2,
                py: 0.5,
                borderRadius: 1,
                bgcolor: workflow.active ? 'success.light' : 'grey.300',
                color: workflow.active ? 'success.dark' : 'text.secondary',
              }}
            >
              <Typography variant="caption" fontWeight={600}>
                {workflow.active ? 'ACTIVE' : 'INACTIVE'}
              </Typography>
            </Box>
          )}
        </Box>
      </Box>

      {error && (
        <Alert severity="error" onClose={() => setError(null)} sx={{ m: 2 }}>
          {error}
        </Alert>
      )}

      {/* Tabs */}
      <Box sx={{ borderBottom: 1, borderColor: 'divider', bgcolor: 'background.paper' }}>
        <Tabs value={activeTab} onChange={(_, v) => setActiveTab(v)}>
          <Tab label="Canvas" />
          <Tab label="Settings" />
          <Tab label="Versions" disabled />
          <Tab label="Test Run" disabled />
        </Tabs>
      </Box>

      {/* Tab Content */}
      <Box flex={1} overflow="hidden">
        {activeTab === 0 && (
          <Box height="100%">
            {workflow?.id ? (
              <BlueprintCanvasWithProvider
                workflowId={workflow.id}
                onSave={handleCanvasSave}
              />
            ) : (
              <Box
                display="flex"
                flexDirection="column"
                justifyContent="center"
                alignItems="center"
                height="100%"
                gap={2}
              >
                <Typography variant="h6" color="text.secondary">
                  Save workflow settings first to start building
                </Typography>
                <Button
                  variant="contained"
                  onClick={() => setActiveTab(1)}
                >
                  Go to Settings
                </Button>
              </Box>
            )}
          </Box>
        )}

        {activeTab === 1 && (
          <Box p={3} overflow="auto" height="100%">
            <Paper sx={{ p: 3, maxWidth: 600, mx: 'auto' }}>
              <Typography variant="h6" gutterBottom>
                Workflow Settings
              </Typography>
              <Divider sx={{ mb: 3 }} />

              <TextField
                fullWidth
                label="Workflow Name"
                value={name}
                onChange={(e) => setName(e.target.value)}
                sx={{ mb: 3 }}
                required
              />

              <TextField
                fullWidth
                label="Description"
                value={description}
                onChange={(e) => setDescription(e.target.value)}
                sx={{ mb: 3 }}
                multiline
                rows={4}
              />

              <FormControl fullWidth sx={{ mb: 3 }} required disabled={!!workflow}>
                <InputLabel>Entity</InputLabel>
                <Select
                  value={entityDefinitionId}
                  label="Entity"
                  onChange={(e) => setEntityDefinitionId(e.target.value as number)}
                >
                  {entities.map((entity) => (
                    <MenuItem key={entity.id} value={entity.id}>
                      {entity.label || entity.name}
                    </MenuItem>
                  ))}
                </Select>
              </FormControl>

              <FormControlLabel
                control={
                  <Switch
                    checked={isActive}
                    onChange={(e) => setIsActive(e.target.checked)}
                  />
                }
                label="Active"
                sx={{ mb: 3 }}
              />

              <Divider sx={{ my: 3 }} />

              {workflow && (
                <Box mb={3}>
                  <Typography variant="caption" color="text.secondary" display="block">
                    Workflow ID: {workflow.id}
                  </Typography>
                  <Typography variant="caption" color="text.secondary" display="block">
                    Created: {new Date(workflow.createdAt).toLocaleString()}
                  </Typography>
                  <Typography variant="caption" color="text.secondary" display="block">
                    Last Updated: {new Date(workflow.updatedAt).toLocaleString()}
                  </Typography>
                  {workflow.executionCount !== undefined && (
                    <Typography variant="caption" color="text.secondary" display="block">
                      Executions: {workflow.executionCount}
                    </Typography>
                  )}
                </Box>
              )}

              <Button
                variant="contained"
                startIcon={<SaveIcon />}
                onClick={handleSaveSettings}
                disabled={!name || (!workflow && !entityDefinitionId) || saving}
                fullWidth
              >
                {saving ? 'Saving...' : 'Save Settings'}
              </Button>
            </Paper>
          </Box>
        )}

        {activeTab === 2 && (
          <Box p={3}>
            <Typography variant="h6" gutterBottom>
              Version History
            </Typography>
            <Typography variant="body2" color="text.secondary">
              Version history feature coming soon...
            </Typography>
          </Box>
        )}

        {activeTab === 3 && (
          <Box p={3}>
            <Typography variant="h6" gutterBottom>
              Test Run
            </Typography>
            <Typography variant="body2" color="text.secondary">
              Test run feature coming soon...
            </Typography>
          </Box>
        )}
      </Box>
    </Box>
  );
};
