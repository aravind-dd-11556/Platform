import React, { useState, useEffect } from 'react';
import {
  Box,
  Typography,
  TextField,
  Button,
  IconButton,
  Divider,
  FormControl,
  InputLabel,
  Select,
  MenuItem,
  Switch,
  FormControlLabel,
} from '@mui/material';
import CloseIcon from '@mui/icons-material/Close';
import DeleteIcon from '@mui/icons-material/Delete';
import { Node } from 'reactflow';

interface PropertiesPanelProps {
  node: Node;
  onUpdate: (nodeId: string, updates: Partial<Node['data']>) => void;
  onClose: () => void;
}

export const PropertiesPanel: React.FC<PropertiesPanelProps> = ({ node, onUpdate, onClose }) => {
  const [label, setLabel] = useState(node.data.label || '');
  const [config, setConfig] = useState(node.data.config || {});

  useEffect(() => {
    setLabel(node.data.label || '');
    setConfig(node.data.config || {});
  }, [node]);

  const handleSave = () => {
    onUpdate(node.id, {
      label,
      config,
    });
  };

  const handleConfigChange = (key: string, value: any) => {
    setConfig((prev: any) => ({
      ...prev,
      [key]: value,
    }));
  };

  const renderConfigForm = () => {
    switch (node.data.type) {
      case 'TRIGGER':
        return (
          <>
            <FormControl fullWidth sx={{ mb: 2 }}>
              <InputLabel>Trigger Type</InputLabel>
              <Select
                value={config.triggerType || ''}
                label="Trigger Type"
                onChange={(e) => handleConfigChange('triggerType', e.target.value)}
              >
                <MenuItem value="RECORD_CREATED">Record Created</MenuItem>
                <MenuItem value="RECORD_UPDATED">Record Updated</MenuItem>
                <MenuItem value="RECORD_DELETED">Record Deleted</MenuItem>
                <MenuItem value="SCHEDULED">Scheduled</MenuItem>
                <MenuItem value="WEBHOOK">Webhook</MenuItem>
              </Select>
            </FormControl>

            {(config.triggerType === 'RECORD_CREATED' ||
              config.triggerType === 'RECORD_UPDATED' ||
              config.triggerType === 'RECORD_DELETED') && (
              <TextField
                fullWidth
                label="Entity Name"
                value={config.entityName || ''}
                onChange={(e) => handleConfigChange('entityName', e.target.value)}
                sx={{ mb: 2 }}
                helperText="The entity to monitor for changes"
              />
            )}

            {config.triggerType === 'SCHEDULED' && (
              <TextField
                fullWidth
                label="Schedule (Cron Expression)"
                value={config.schedule || ''}
                onChange={(e) => handleConfigChange('schedule', e.target.value)}
                sx={{ mb: 2 }}
                placeholder="0 0 * * *"
                helperText="Cron expression for schedule (e.g., 0 0 * * * for daily at midnight)"
              />
            )}

            {config.triggerType === 'WEBHOOK' && (
              <TextField
                fullWidth
                label="Webhook URL"
                value={config.webhookUrl || ''}
                onChange={(e) => handleConfigChange('webhookUrl', e.target.value)}
                sx={{ mb: 2 }}
                helperText="URL to receive webhook notifications"
              />
            )}
          </>
        );

      case 'ACTION':
        return (
          <>
            <FormControl fullWidth sx={{ mb: 2 }}>
              <InputLabel>Action Type</InputLabel>
              <Select
                value={config.actionType || ''}
                label="Action Type"
                onChange={(e) => handleConfigChange('actionType', e.target.value)}
              >
                <MenuItem value="CREATE_RECORD">Create Record</MenuItem>
                <MenuItem value="UPDATE_RECORD">Update Record</MenuItem>
                <MenuItem value="DELETE_RECORD">Delete Record</MenuItem>
                <MenuItem value="SEND_EMAIL">Send Email</MenuItem>
                <MenuItem value="API_CALL">API Call</MenuItem>
                <MenuItem value="GENERATE_DOCUMENT">Generate Document</MenuItem>
              </Select>
            </FormControl>

            {(config.actionType === 'CREATE_RECORD' || config.actionType === 'UPDATE_RECORD') && (
              <TextField
                fullWidth
                label="Entity Name"
                value={config.entityName || ''}
                onChange={(e) => handleConfigChange('entityName', e.target.value)}
                sx={{ mb: 2 }}
              />
            )}

            {config.actionType === 'SEND_EMAIL' && (
              <>
                <TextField
                  fullWidth
                  label="Email Template"
                  value={config.emailTemplate || ''}
                  onChange={(e) => handleConfigChange('emailTemplate', e.target.value)}
                  sx={{ mb: 2 }}
                  multiline
                  rows={3}
                />
              </>
            )}

            {config.actionType === 'API_CALL' && (
              <>
                <TextField
                  fullWidth
                  label="API URL"
                  value={config.apiUrl || ''}
                  onChange={(e) => handleConfigChange('apiUrl', e.target.value)}
                  sx={{ mb: 2 }}
                />
                <FormControl fullWidth sx={{ mb: 2 }}>
                  <InputLabel>HTTP Method</InputLabel>
                  <Select
                    value={config.apiMethod || 'POST'}
                    label="HTTP Method"
                    onChange={(e) => handleConfigChange('apiMethod', e.target.value)}
                  >
                    <MenuItem value="GET">GET</MenuItem>
                    <MenuItem value="POST">POST</MenuItem>
                    <MenuItem value="PUT">PUT</MenuItem>
                    <MenuItem value="DELETE">DELETE</MenuItem>
                  </Select>
                </FormControl>
              </>
            )}

            <TextField
              fullWidth
              label="Description"
              value={config.description || ''}
              onChange={(e) => handleConfigChange('description', e.target.value)}
              sx={{ mb: 2 }}
              multiline
              rows={2}
            />
          </>
        );

      case 'CONDITION':
        return (
          <>
            <FormControl fullWidth sx={{ mb: 2 }}>
              <InputLabel>Operator</InputLabel>
              <Select
                value={config.operator || ''}
                label="Operator"
                onChange={(e) => handleConfigChange('operator', e.target.value)}
              >
                <MenuItem value="equals">Equals</MenuItem>
                <MenuItem value="notEquals">Not Equals</MenuItem>
                <MenuItem value="greaterThan">Greater Than</MenuItem>
                <MenuItem value="lessThan">Less Than</MenuItem>
                <MenuItem value="contains">Contains</MenuItem>
                <MenuItem value="startsWith">Starts With</MenuItem>
                <MenuItem value="endsWith">Ends With</MenuItem>
              </Select>
            </FormControl>

            <TextField
              fullWidth
              label="Left Value"
              value={config.leftValue || ''}
              onChange={(e) => handleConfigChange('leftValue', e.target.value)}
              sx={{ mb: 2 }}
              helperText="Field name or value to compare"
            />

            <TextField
              fullWidth
              label="Right Value"
              value={config.rightValue || ''}
              onChange={(e) => handleConfigChange('rightValue', e.target.value)}
              sx={{ mb: 2 }}
              helperText="Value to compare against"
            />

            <TextField
              fullWidth
              label="True Branch Label"
              value={config.trueLabel || 'True'}
              onChange={(e) => handleConfigChange('trueLabel', e.target.value)}
              sx={{ mb: 2 }}
            />

            <TextField
              fullWidth
              label="False Branch Label"
              value={config.falseLabel || 'False'}
              onChange={(e) => handleConfigChange('falseLabel', e.target.value)}
              sx={{ mb: 2 }}
            />
          </>
        );

      case 'WAIT':
        return (
          <>
            <FormControl fullWidth sx={{ mb: 2 }}>
              <InputLabel>Wait Type</InputLabel>
              <Select
                value={config.waitType || 'DURATION'}
                label="Wait Type"
                onChange={(e) => handleConfigChange('waitType', e.target.value)}
              >
                <MenuItem value="DURATION">Duration</MenuItem>
                <MenuItem value="UNTIL_DATE">Until Date</MenuItem>
                <MenuItem value="UNTIL_CONDITION">Until Condition</MenuItem>
              </Select>
            </FormControl>

            {config.waitType === 'DURATION' && (
              <>
                <TextField
                  fullWidth
                  type="number"
                  label="Duration"
                  value={config.duration || ''}
                  onChange={(e) => handleConfigChange('duration', parseInt(e.target.value))}
                  sx={{ mb: 2 }}
                />
                <FormControl fullWidth sx={{ mb: 2 }}>
                  <InputLabel>Unit</InputLabel>
                  <Select
                    value={config.durationUnit || 'MINUTES'}
                    label="Unit"
                    onChange={(e) => handleConfigChange('durationUnit', e.target.value)}
                  >
                    <MenuItem value="SECONDS">Seconds</MenuItem>
                    <MenuItem value="MINUTES">Minutes</MenuItem>
                    <MenuItem value="HOURS">Hours</MenuItem>
                    <MenuItem value="DAYS">Days</MenuItem>
                  </Select>
                </FormControl>
              </>
            )}

            {config.waitType === 'UNTIL_DATE' && (
              <TextField
                fullWidth
                type="datetime-local"
                label="Wait Until"
                value={config.untilDate || ''}
                onChange={(e) => handleConfigChange('untilDate', e.target.value)}
                sx={{ mb: 2 }}
                InputLabelProps={{ shrink: true }}
              />
            )}

            {config.waitType === 'UNTIL_CONDITION' && (
              <TextField
                fullWidth
                label="Condition Expression"
                value={config.condition || ''}
                onChange={(e) => handleConfigChange('condition', e.target.value)}
                sx={{ mb: 2 }}
                multiline
                rows={2}
              />
            )}
          </>
        );

      case 'APPROVAL':
        return (
          <>
            <FormControl fullWidth sx={{ mb: 2 }}>
              <InputLabel>Approver Type</InputLabel>
              <Select
                value={config.approverType || 'USER'}
                label="Approver Type"
                onChange={(e) => handleConfigChange('approverType', e.target.value)}
              >
                <MenuItem value="USER">Specific User</MenuItem>
                <MenuItem value="ROLE">Role</MenuItem>
                <MenuItem value="FIELD">Field Value</MenuItem>
              </Select>
            </FormControl>

            {config.approverType === 'FIELD' && (
              <TextField
                fullWidth
                label="Approver Field Name"
                value={config.approverFieldName || ''}
                onChange={(e) => handleConfigChange('approverFieldName', e.target.value)}
                sx={{ mb: 2 }}
                helperText="Field containing the approver user ID"
              />
            )}

            <TextField
              fullWidth
              label="Approval Message"
              value={config.message || ''}
              onChange={(e) => handleConfigChange('message', e.target.value)}
              sx={{ mb: 2 }}
              multiline
              rows={3}
            />

            <FormControlLabel
              control={
                <Switch
                  checked={config.requireComment || false}
                  onChange={(e) => handleConfigChange('requireComment', e.target.checked)}
                />
              }
              label="Require Comment"
            />
          </>
        );

      case 'LOOP':
        return (
          <>
            <FormControl fullWidth sx={{ mb: 2 }}>
              <InputLabel>Loop Type</InputLabel>
              <Select
                value={config.loopType || 'QUERY_RECORDS'}
                label="Loop Type"
                onChange={(e) => handleConfigChange('loopType', e.target.value)}
              >
                <MenuItem value="QUERY_RECORDS">Query Records</MenuItem>
                <MenuItem value="ARRAY_FIELD">Array Field</MenuItem>
                <MenuItem value="FIXED_COUNT">Fixed Count</MenuItem>
              </Select>
            </FormControl>

            {config.loopType === 'QUERY_RECORDS' && (
              <>
                <TextField
                  fullWidth
                  label="Entity Name"
                  value={config.entityName || ''}
                  onChange={(e) => handleConfigChange('entityName', e.target.value)}
                  sx={{ mb: 2 }}
                />
                <TextField
                  fullWidth
                  label="Query Filter"
                  value={config.query || ''}
                  onChange={(e) => handleConfigChange('query', e.target.value)}
                  sx={{ mb: 2 }}
                  multiline
                  rows={2}
                  helperText="OQL query or filter expression"
                />
              </>
            )}

            {config.loopType === 'ARRAY_FIELD' && (
              <TextField
                fullWidth
                label="Array Field Name"
                value={config.arrayFieldName || ''}
                onChange={(e) => handleConfigChange('arrayFieldName', e.target.value)}
                sx={{ mb: 2 }}
              />
            )}

            {config.loopType === 'FIXED_COUNT' && (
              <TextField
                fullWidth
                type="number"
                label="Iteration Count"
                value={config.count || ''}
                onChange={(e) => handleConfigChange('count', parseInt(e.target.value))}
                sx={{ mb: 2 }}
              />
            )}

            <TextField
              fullWidth
              label="Loop Variable Name"
              value={config.loopVariable || 'item'}
              onChange={(e) => handleConfigChange('loopVariable', e.target.value)}
              sx={{ mb: 2 }}
              helperText="Variable name for current iteration item"
            />
          </>
        );

      case 'SUBFLOW':
        return (
          <>
            <TextField
              fullWidth
              type="number"
              label="Workflow ID"
              value={config.workflowId || ''}
              onChange={(e) => handleConfigChange('workflowId', parseInt(e.target.value))}
              sx={{ mb: 2 }}
            />

            <TextField
              fullWidth
              label="Workflow Name"
              value={config.workflowName || ''}
              onChange={(e) => handleConfigChange('workflowName', e.target.value)}
              sx={{ mb: 2 }}
              helperText="Optional: name for reference"
            />
          </>
        );

      default:
        return (
          <Typography variant="body2" color="text.secondary">
            No configuration options available for this node type.
          </Typography>
        );
    }
  };

  return (
    <Box
      sx={{
        width: 340,
        bgcolor: 'background.paper',
        borderLeft: 1,
        borderColor: 'divider',
        p: 2,
        overflowY: 'auto',
        height: '100%',
      }}
    >
      {/* Header */}
      <Box display="flex" justifyContent="space-between" alignItems="center" mb={2}>
        <Typography variant="h6">Properties</Typography>
        <IconButton onClick={onClose} size="small">
          <CloseIcon />
        </IconButton>
      </Box>

      <Divider sx={{ mb: 2 }} />

      {/* Node Label */}
      <TextField
        fullWidth
        label="Node Label"
        value={label}
        onChange={(e) => setLabel(e.target.value)}
        sx={{ mb: 2 }}
      />

      {/* Node Type Badge */}
      <Box
        sx={{
          mb: 2,
          p: 1,
          bgcolor: 'action.hover',
          borderRadius: 1,
          textAlign: 'center',
        }}
      >
        <Typography variant="caption" color="text.secondary">
          Type: <strong>{node.data.type}</strong>
        </Typography>
      </Box>

      <Divider sx={{ mb: 2 }} />

      {/* Dynamic Configuration Form */}
      <Typography variant="subtitle2" gutterBottom>
        Configuration
      </Typography>
      {renderConfigForm()}

      <Divider sx={{ my: 2 }} />

      {/* Actions */}
      <Box display="flex" gap={1}>
        <Button
          variant="contained"
          fullWidth
          onClick={handleSave}
        >
          Apply Changes
        </Button>
        <IconButton color="error" onClick={() => { /* TODO: delete node */ }}>
          <DeleteIcon />
        </IconButton>
      </Box>
    </Box>
  );
};
