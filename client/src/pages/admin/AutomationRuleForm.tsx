import { useState, useEffect } from 'react';
import {
  Box, Typography, TextField, Button, MenuItem,
  IconButton, DialogTitle, DialogContent, DialogActions,
  Divider, FormControlLabel, Switch, Chip,
} from '@mui/material';
import AddIcon from '@mui/icons-material/Add';
import DeleteIcon from '@mui/icons-material/Delete';
import { automationService, type RuleCreateRequest } from '@/services/automationService';
import { useAppSelector } from '@/store/hooks';
import type {
  AutomationRule, AutomationRuleCondition, AutomationRuleAction,
} from '@/types';
import { TRIGGER_TYPES, ACTION_TYPES, CONDITION_OPERATORS } from '@/types';

interface Props {
  rule: AutomationRule | null;
  onSave: () => void;
  onCancel: () => void;
}

const EMPTY_CONDITION: AutomationRuleCondition = { field: '', operator: 'EQUALS', value: '' };
const EMPTY_ACTION: AutomationRuleAction = { type: 'UPDATE_FIELD' };

export default function AutomationRuleForm({ rule, onSave, onCancel }: Props) {
  const { entities } = useAppSelector((state) => state.entities);

  const [name, setName] = useState('');
  const [description, setDescription] = useState('');
  const [entityDefinitionId, setEntityDefinitionId] = useState<number | ''>('');
  const [triggerType, setTriggerType] = useState<string>('RECORD_CREATED');
  const [fieldChangedName, setFieldChangedName] = useState('');
  const [cronExpression, setCronExpression] = useState('');
  const [conditionLogic, setConditionLogic] = useState('AND');
  const [errorHandling, setErrorHandling] = useState('CONTINUE');
  const [conditions, setConditions] = useState<AutomationRuleCondition[]>([]);
  const [actions, setActions] = useState<AutomationRuleAction[]>([{ ...EMPTY_ACTION }]);
  const [active, setActive] = useState(false);
  const [saving, setSaving] = useState(false);
  const [error, setError] = useState<string | null>(null);

  useEffect(() => {
    if (rule) {
      setName(rule.name);
      setDescription(rule.description || '');
      setEntityDefinitionId(rule.entityDefinitionId);
      setTriggerType(rule.triggerType);
      setFieldChangedName(rule.fieldChangedName || '');
      setCronExpression(rule.cronExpression || '');
      setConditionLogic(rule.conditionLogic || 'AND');
      setErrorHandling(rule.errorHandling || 'CONTINUE');
      setConditions(rule.conditions && rule.conditions.length > 0 ? [...rule.conditions] : []);
      setActions(rule.actions.length > 0 ? [...rule.actions] : [{ ...EMPTY_ACTION }]);
      setActive(rule.active);
    }
  }, [rule]);

  const handleSave = async () => {
    if (!name.trim() || !entityDefinitionId || !triggerType) {
      setError('Name, Entity, and Trigger Type are required.');
      return;
    }
    if (actions.length === 0 || !actions[0].type) {
      setError('At least one action is required.');
      return;
    }

    setSaving(true);
    setError(null);
    try {
      const request: RuleCreateRequest = {
        name: name.trim(),
        description: description.trim() || undefined,
        entityDefinitionId: entityDefinitionId as number,
        triggerType,
        fieldChangedName: triggerType === 'FIELD_CHANGED' ? fieldChangedName : undefined,
        cronExpression: triggerType === 'SCHEDULED' ? cronExpression : undefined,
        conditionLogic: conditions.length > 1 ? conditionLogic : undefined,
        errorHandling,
        conditions: conditions.filter((c) => c.field && c.operator),
        actions: actions.filter((a) => a.type).map((a) => ({ ...a })),
        active,
      };

      if (rule) {
        await automationService.updateRule(rule.id, request);
      } else {
        await automationService.createRule(request);
      }
      onSave();
    } catch {
      setError('Failed to save automation rule.');
    } finally {
      setSaving(false);
    }
  };

  // --- Condition helpers ---
  const addCondition = () => setConditions([...conditions, { ...EMPTY_CONDITION }]);
  const removeCondition = (i: number) => setConditions(conditions.filter((_, idx) => idx !== i));
  const updateCondition = (i: number, field: keyof AutomationRuleCondition, value: string) => {
    const updated = [...conditions];
    updated[i] = { ...updated[i], [field]: value };
    setConditions(updated);
  };

  // --- Action helpers ---
  const addAction = () => setActions([...actions, { ...EMPTY_ACTION }]);
  const removeAction = (i: number) => setActions(actions.filter((_, idx) => idx !== i));
  const updateAction = (i: number, field: string, value: unknown) => {
    const updated = [...actions];
    updated[i] = { ...updated[i], [field]: value };
    setActions(updated);
  };

  return (
    <>
      <DialogTitle>{rule ? 'Edit Automation Rule' : 'Create Automation Rule'}</DialogTitle>
      <DialogContent dividers>
        {error && (
          <Typography color="error" variant="body2" sx={{ mb: 2 }}>{error}</Typography>
        )}

        {/* Basic Info */}
        <Box sx={{ display: 'flex', gap: 2, mb: 2 }}>
          <TextField label="Name" value={name} onChange={(e) => setName(e.target.value)}
            required fullWidth size="small" />
          <TextField label="Entity" value={entityDefinitionId} select required
            onChange={(e) => setEntityDefinitionId(Number(e.target.value))}
            sx={{ minWidth: 200 }} size="small">
            {entities.map((ent) => (
              <MenuItem key={ent.id} value={ent.id}>{ent.label}</MenuItem>
            ))}
          </TextField>
        </Box>

        <TextField label="Description" value={description} onChange={(e) => setDescription(e.target.value)}
          fullWidth size="small" multiline minRows={2} sx={{ mb: 2 }} />

        {/* Trigger */}
        <Box sx={{ display: 'flex', gap: 2, mb: 2, alignItems: 'center' }}>
          <TextField label="Trigger Type" value={triggerType} select required
            onChange={(e) => setTriggerType(e.target.value)}
            sx={{ minWidth: 200 }} size="small">
            {TRIGGER_TYPES.map((t) => (
              <MenuItem key={t} value={t}>{t.replace(/_/g, ' ')}</MenuItem>
            ))}
          </TextField>
          {triggerType === 'FIELD_CHANGED' && (
            <TextField label="Field Name" value={fieldChangedName}
              onChange={(e) => setFieldChangedName(e.target.value)}
              size="small" sx={{ minWidth: 200 }} />
          )}
          {triggerType === 'SCHEDULED' && (
            <TextField label="Cron Expression" value={cronExpression}
              onChange={(e) => setCronExpression(e.target.value)}
              size="small" placeholder="0 0 * * * *" sx={{ minWidth: 200 }} />
          )}
          <TextField label="Error Handling" value={errorHandling} select
            onChange={(e) => setErrorHandling(e.target.value)}
            sx={{ minWidth: 180 }} size="small">
            <MenuItem value="CONTINUE">Continue on Error</MenuItem>
            <MenuItem value="STOP_ON_ERROR">Stop on Error</MenuItem>
          </TextField>
          <FormControlLabel
            control={<Switch checked={active} onChange={(e) => setActive(e.target.checked)} size="small" />}
            label="Active"
          />
        </Box>

        <Divider sx={{ my: 2 }} />

        {/* Conditions */}
        <Box sx={{ mb: 2 }}>
          <Box sx={{ display: 'flex', alignItems: 'center', mb: 1 }}>
            <Typography variant="subtitle2" sx={{ flexGrow: 1 }}>
              Conditions
              {conditions.length > 1 && (
                <Chip label={conditionLogic} size="small" sx={{ ml: 1 }} clickable
                  onClick={() => setConditionLogic(conditionLogic === 'AND' ? 'OR' : 'AND')} />
              )}
            </Typography>
            <Button size="small" startIcon={<AddIcon />} onClick={addCondition}>
              Add Condition
            </Button>
          </Box>
          {conditions.length === 0 && (
            <Typography variant="body2" color="text.secondary">
              No conditions — rule will always match.
            </Typography>
          )}
          {conditions.map((cond, i) => (
            <Box key={i} sx={{ display: 'flex', gap: 1, mb: 1, alignItems: 'center' }}>
              <TextField label="Field" value={cond.field} size="small" sx={{ flex: 1 }}
                onChange={(e) => updateCondition(i, 'field', e.target.value)} />
              <TextField label="Operator" value={cond.operator} select size="small" sx={{ minWidth: 160 }}
                onChange={(e) => updateCondition(i, 'operator', e.target.value)}>
                {CONDITION_OPERATORS.map((op) => (
                  <MenuItem key={op} value={op}>{op.replace(/_/g, ' ')}</MenuItem>
                ))}
              </TextField>
              <TextField label="Value" value={cond.value} size="small" sx={{ flex: 1 }}
                onChange={(e) => updateCondition(i, 'value', e.target.value)}
                disabled={cond.operator === 'IS_NULL' || cond.operator === 'IS_NOT_NULL'} />
              {cond.operator === 'BETWEEN' && (
                <TextField label="Value 2" value={cond.value2 || ''} size="small" sx={{ flex: 1 }}
                  onChange={(e) => updateCondition(i, 'value2', e.target.value)} />
              )}
              <IconButton size="small" color="error" onClick={() => removeCondition(i)}>
                <DeleteIcon fontSize="small" />
              </IconButton>
            </Box>
          ))}
        </Box>

        <Divider sx={{ my: 2 }} />

        {/* Actions */}
        <Box>
          <Box sx={{ display: 'flex', alignItems: 'center', mb: 1 }}>
            <Typography variant="subtitle2" sx={{ flexGrow: 1 }}>Actions</Typography>
            <Button size="small" startIcon={<AddIcon />} onClick={addAction}>
              Add Action
            </Button>
          </Box>
          {actions.map((action, i) => (
            <Box key={i} sx={{ display: 'flex', gap: 1, mb: 1, alignItems: 'flex-start', flexWrap: 'wrap' }}>
              <TextField label="Action Type" value={action.type} select size="small" sx={{ minWidth: 180 }}
                onChange={(e) => updateAction(i, 'type', e.target.value)}>
                {ACTION_TYPES.map((at) => (
                  <MenuItem key={at} value={at}>{at.replace(/_/g, ' ')}</MenuItem>
                ))}
              </TextField>

              {/* Conditional fields based on action type */}
              {(action.type === 'UPDATE_FIELD' || action.type === 'CHANGE_STATUS') && (
                <>
                  <TextField label="Field" value={action.field || ''} size="small" sx={{ flex: 1 }}
                    onChange={(e) => updateAction(i, 'field', e.target.value)} />
                  <TextField label="Value" value={action.value != null ? String(action.value) : ''} size="small"
                    sx={{ flex: 1 }}
                    onChange={(e) => updateAction(i, 'value', e.target.value)} />
                </>
              )}

              {action.type === 'SEND_EMAIL' && (
                <>
                  <TextField label="To (email)" value={action.to || ''} size="small" sx={{ flex: 1 }}
                    onChange={(e) => updateAction(i, 'to', e.target.value)} />
                  <TextField label="Template" value={action.template || ''} size="small" sx={{ flex: 1 }}
                    onChange={(e) => updateAction(i, 'template', e.target.value)} />
                </>
              )}

              {action.type === 'ASSIGN_RECORD' && (
                <TextField label="Assign To User ID" value={action.assignToUserId || ''} size="small"
                  sx={{ flex: 1 }} type="number"
                  onChange={(e) => updateAction(i, 'assignToUserId', Number(e.target.value) || undefined)} />
              )}

              {action.type === 'APPROVAL_REQUEST' && (
                <>
                  <TextField label="Approver User ID" value={action.approverUserId || ''} size="small"
                    sx={{ flex: 1 }} type="number"
                    onChange={(e) => updateAction(i, 'approverUserId', Number(e.target.value) || undefined)} />
                  <TextField label="Reason" value={action.approvalReason || ''} size="small"
                    sx={{ flex: 1 }}
                    onChange={(e) => updateAction(i, 'approvalReason', e.target.value)} />
                </>
              )}

              {action.type === 'CALL_WEBHOOK' && (
                <TextField label="Webhook URL" value={action.webhookUrl || ''} size="small"
                  sx={{ flex: 2 }}
                  onChange={(e) => updateAction(i, 'webhookUrl', e.target.value)} />
              )}

              {(action.type === 'CREATE_RECORD' || action.type === 'UPDATE_RECORD') && (
                <TextField label="Target Entity ID" value={action.targetEntityId || ''} size="small"
                  sx={{ flex: 1 }} type="number"
                  onChange={(e) => updateAction(i, 'targetEntityId', Number(e.target.value) || undefined)} />
              )}

              <IconButton size="small" color="error" onClick={() => removeAction(i)}
                disabled={actions.length === 1}>
                <DeleteIcon fontSize="small" />
              </IconButton>
            </Box>
          ))}
        </Box>
      </DialogContent>
      <DialogActions>
        <Button onClick={onCancel}>Cancel</Button>
        <Button variant="contained" onClick={handleSave} disabled={saving}>
          {saving ? 'Saving...' : rule ? 'Update' : 'Create'}
        </Button>
      </DialogActions>
    </>
  );
}
