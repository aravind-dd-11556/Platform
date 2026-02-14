import { useState, useEffect, Fragment } from 'react';
import {
  Box, Typography, Card, CardContent,
  Table, TableHead, TableRow, TableCell, TableBody,
  Alert, CircularProgress, Chip, Button, IconButton,
  Collapse, Dialog, Switch, Tooltip,
} from '@mui/material';
import RefreshIcon from '@mui/icons-material/Refresh';
import AddIcon from '@mui/icons-material/Add';
import DeleteIcon from '@mui/icons-material/Delete';
import ExpandMoreIcon from '@mui/icons-material/ExpandMore';
import ExpandLessIcon from '@mui/icons-material/ExpandLess';
import { automationService } from '@/services/automationService';
import type { AutomationRule } from '@/types';
import { useAppSelector } from '@/store/hooks';
import AutomationRuleForm from './AutomationRuleForm';

const TRIGGER_COLORS: Record<string, 'primary' | 'secondary' | 'success' | 'warning' | 'error' | 'info'> = {
  RECORD_CREATED: 'success',
  RECORD_UPDATED: 'primary',
  RECORD_DELETED: 'error',
  FIELD_CHANGED: 'warning',
  SCHEDULED: 'info',
};

export default function AutomationRulesPage() {
  const [rules, setRules] = useState<AutomationRule[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);
  const [expandedRow, setExpandedRow] = useState<number | null>(null);
  const [formOpen, setFormOpen] = useState(false);
  const [editingRule, setEditingRule] = useState<AutomationRule | null>(null);

  const { entities } = useAppSelector((state) => state.entities);

  const loadRules = async () => {
    setLoading(true);
    setError(null);
    try {
      const data = await automationService.listRules();
      setRules(data || []);
    } catch {
      setError('Failed to load automation rules');
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => { loadRules(); }, []);

  const handleToggleActive = async (rule: AutomationRule) => {
    try {
      if (rule.active) {
        await automationService.deactivateRule(rule.id);
      } else {
        await automationService.activateRule(rule.id);
      }
      loadRules();
    } catch {
      setError('Failed to toggle rule status');
    }
  };

  const handleDelete = async (id: number) => {
    if (!window.confirm('Delete this automation rule?')) return;
    try {
      await automationService.deleteRule(id);
      loadRules();
    } catch {
      setError('Failed to delete rule');
    }
  };

  const handleFormSave = () => {
    setFormOpen(false);
    setEditingRule(null);
    loadRules();
  };

  const entityName = (entityDefId: number) => {
    const entity = entities.find((e) => e.id === entityDefId);
    return entity?.name || `Entity #${entityDefId}`;
  };

  return (
    <Box>
      <Box sx={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', mb: 3 }}>
        <Typography variant="h5">Automation Rules</Typography>
        <Box>
          <Button startIcon={<AddIcon />} variant="contained" sx={{ mr: 1 }}
            onClick={() => { setEditingRule(null); setFormOpen(true); }}>
            Create Rule
          </Button>
          <Button startIcon={<RefreshIcon />} onClick={loadRules}>Refresh</Button>
        </Box>
      </Box>

      {error && <Alert severity="error" sx={{ mb: 2 }} onClose={() => setError(null)}>{error}</Alert>}

      {/* Summary */}
      <Card sx={{ mb: 3 }}>
        <CardContent>
          <Typography variant="subtitle2" gutterBottom>Summary</Typography>
          <Box sx={{ display: 'flex', gap: 1, flexWrap: 'wrap' }}>
            <Chip label={`Total: ${rules.length}`} size="small" />
            <Chip label={`Active: ${rules.filter(r => r.active).length}`} color="success" size="small" />
            <Chip label={`Inactive: ${rules.filter(r => !r.active).length}`} color="default" size="small" />
          </Box>
        </CardContent>
      </Card>

      {loading ? (
        <Box sx={{ display: 'flex', justifyContent: 'center', py: 4 }}><CircularProgress /></Box>
      ) : (
        <Card>
          <Table size="small">
            <TableHead>
              <TableRow>
                <TableCell width={40} />
                <TableCell>Name</TableCell>
                <TableCell>Entity</TableCell>
                <TableCell>Trigger</TableCell>
                <TableCell>Active</TableCell>
                <TableCell align="right">Executions</TableCell>
                <TableCell>Last Run</TableCell>
                <TableCell align="right">Actions</TableCell>
              </TableRow>
            </TableHead>
            <TableBody>
              {rules.length === 0 ? (
                <TableRow>
                  <TableCell colSpan={8} align="center">
                    <Typography color="text.secondary" sx={{ py: 4 }}>
                      No automation rules yet. Click "Create Rule" to get started.
                    </Typography>
                  </TableCell>
                </TableRow>
              ) : (
                rules.map((rule) => (
                  <Fragment key={rule.id}>
                    <TableRow hover>
                      <TableCell>
                        <IconButton size="small"
                          onClick={() => setExpandedRow(expandedRow === rule.id ? null : rule.id)}>
                          {expandedRow === rule.id ? <ExpandLessIcon /> : <ExpandMoreIcon />}
                        </IconButton>
                      </TableCell>
                      <TableCell>
                        <Typography variant="body2" fontWeight={500}>{rule.name}</Typography>
                        {rule.description && (
                          <Typography variant="caption" color="text.secondary">{rule.description}</Typography>
                        )}
                      </TableCell>
                      <TableCell>{entityName(rule.entityDefinitionId)}</TableCell>
                      <TableCell>
                        <Chip label={rule.triggerType} size="small"
                          color={TRIGGER_COLORS[rule.triggerType] || 'default'} />
                      </TableCell>
                      <TableCell>
                        <Switch checked={rule.active} size="small"
                          onChange={() => handleToggleActive(rule)} />
                      </TableCell>
                      <TableCell align="right">{rule.executionCount || 0}</TableCell>
                      <TableCell>
                        {rule.lastExecutionTime
                          ? new Date(rule.lastExecutionTime).toLocaleString()
                          : '-'}
                      </TableCell>
                      <TableCell align="right">
                        <Tooltip title="Edit">
                          <Button size="small"
                            onClick={() => { setEditingRule(rule); setFormOpen(true); }}>
                            Edit
                          </Button>
                        </Tooltip>
                        <Tooltip title="Delete">
                          <IconButton size="small" color="error" onClick={() => handleDelete(rule.id)}>
                            <DeleteIcon fontSize="small" />
                          </IconButton>
                        </Tooltip>
                      </TableCell>
                    </TableRow>
                    <TableRow>
                      <TableCell colSpan={8} sx={{ p: 0, border: 0 }}>
                        <Collapse in={expandedRow === rule.id}>
                          <Box sx={{ p: 2, bgcolor: 'grey.50' }}>
                            <Typography variant="subtitle2" gutterBottom>Conditions ({rule.conditionLogic || 'AND'})</Typography>
                            {rule.conditions && rule.conditions.length > 0 ? (
                              <Box sx={{ mb: 2 }}>
                                {rule.conditions.map((c, i) => (
                                  <Chip key={i} size="small" sx={{ mr: 0.5, mb: 0.5 }}
                                    label={`${c.field} ${c.operator} ${c.value}${c.value2 ? ` and ${c.value2}` : ''}`} />
                                ))}
                              </Box>
                            ) : (
                              <Typography variant="body2" color="text.secondary" sx={{ mb: 2 }}>No conditions (always matches)</Typography>
                            )}
                            <Typography variant="subtitle2" gutterBottom>Actions</Typography>
                            {rule.actions.map((a, i) => (
                              <Chip key={i} size="small" sx={{ mr: 0.5, mb: 0.5 }} color="primary" variant="outlined"
                                label={`${a.type}${a.field ? `: ${a.field}` : ''}${a.value !== undefined ? ` = ${a.value}` : ''}`} />
                            ))}
                            {rule.fieldChangedName && (
                              <Typography variant="body2" sx={{ mt: 1 }}>
                                Field watched: <strong>{rule.fieldChangedName}</strong>
                              </Typography>
                            )}
                            {rule.cronExpression && (
                              <Typography variant="body2" sx={{ mt: 1 }}>
                                Cron: <code>{rule.cronExpression}</code>
                              </Typography>
                            )}
                          </Box>
                        </Collapse>
                      </TableCell>
                    </TableRow>
                  </Fragment>
                ))
              )}
            </TableBody>
          </Table>
        </Card>
      )}

      {/* Create/Edit Dialog */}
      <Dialog open={formOpen} onClose={() => { setFormOpen(false); setEditingRule(null); }}
        maxWidth="md" fullWidth>
        <AutomationRuleForm
          rule={editingRule}
          onSave={handleFormSave}
          onCancel={() => { setFormOpen(false); setEditingRule(null); }}
        />
      </Dialog>
    </Box>
  );
}
