import React, { useEffect, useState, useCallback } from 'react';
import {
  Box, Typography, Button, Paper, Grid, Tabs, Tab, TextField, IconButton,
  Switch, FormControlLabel, FormControl, InputLabel, Select, MenuItem,
  CircularProgress, Alert, Chip, Card, CardContent, Divider,
  Dialog, DialogTitle, DialogContent, DialogActions, Tooltip,
} from '@mui/material';
import {
  ArrowBack, Save, Add, Delete, ArrowUpward, ArrowDownward,
  Visibility, VisibilityOff,
} from '@mui/icons-material';
import { useParams, useNavigate } from 'react-router-dom';
import { formService } from '../../services/formService';
import {
  FormResponse, FormFieldConfig, FormPageConfig, ConditionalRule,
  ConditionalAction, FormSettings, FieldDefinition, ApiResponse,
} from '../../types';
import api from '../../services/api';

interface TabPanelProps {
  children?: React.ReactNode;
  value: number;
  index: number;
}

const TabPanel: React.FC<TabPanelProps> = ({ children, value, index }) => (
  <Box role="tabpanel" hidden={value !== index} sx={{ pt: 2 }}>
    {value === index && children}
  </Box>
);

const FormBuilderPage: React.FC = () => {
  const { formId } = useParams<{ formId: string }>();
  const navigate = useNavigate();
  const id = Number(formId);

  const [form, setForm] = useState<FormResponse | null>(null);
  const [entityFields, setEntityFields] = useState<FieldDefinition[]>([]);
  const [loading, setLoading] = useState(true);
  const [saving, setSaving] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [tab, setTab] = useState(0);

  // Form state
  const [name, setName] = useState('');
  const [description, setDescription] = useState('');
  const [formType, setFormType] = useState<'FORM' | 'SURVEY'>('FORM');
  const [fields, setFields] = useState<FormFieldConfig[]>([]);
  const [pages, setPages] = useState<FormPageConfig[]>([]);
  const [conditionalRules, setConditionalRules] = useState<ConditionalRule[]>([]);
  const [settings, setSettings] = useState<FormSettings>({});
  const [isPublic, setIsPublic] = useState(false);
  const [allowMultiple, setAllowMultiple] = useState(false);
  const [thankYouMessage, setThankYouMessage] = useState('');
  const [submitButtonText, setSubmitButtonText] = useState('');

  const [expandedField, setExpandedField] = useState<string | null>(null);
  const [ruleDialogOpen, setRuleDialogOpen] = useState(false);
  const [editingRule, setEditingRule] = useState<ConditionalRule | null>(null);

  useEffect(() => {
    const load = async () => {
      try {
        setLoading(true);
        const formData = await formService.get(id);
        setForm(formData);
        setName(formData.name);
        setDescription(formData.description || '');
        setFormType(formData.formType);
        setFields(formData.fields || []);
        setPages(formData.pages || []);
        setConditionalRules(formData.conditionalRules || []);
        setSettings(formData.settings || {});
        setIsPublic(formData.isPublic || false);
        setAllowMultiple(formData.allowMultipleResponses || false);
        setThankYouMessage(formData.thankYouMessage || '');
        setSubmitButtonText(formData.submitButtonText || '');

        // Load entity fields
        const fieldsRes = await api.get<ApiResponse<FieldDefinition[]>>(
          `/meta/entities/${formData.entityDefinitionId}/fields`
        );
        setEntityFields(fieldsRes.data.data);
        setError(null);
      } catch (err) {
        setError((err as { message?: string })?.message || 'Failed to load form');
      } finally {
        setLoading(false);
      }
    };
    load();
  }, [formId]);

  const handleSave = async () => {
    if (!form) return;
    try {
      setSaving(true);
      await formService.update(id, {
        name, description, formType,
        entityDefinitionId: form.entityDefinitionId,
        fields, pages, conditionalRules, settings,
        isPublic, allowMultipleResponses: allowMultiple,
        thankYouMessage, submitButtonText,
      });
      navigate('/admin/forms');
    } catch (err) {
      setError((err as { message?: string })?.message || 'Failed to save form');
    } finally {
      setSaving(false);
    }
  };

  // -- Fields tab --
  const addField = (fieldDef: FieldDefinition) => {
    if (fields.find(f => f.fieldName === fieldDef.name)) return;
    setFields(prev => [...prev, {
      fieldName: fieldDef.name,
      label: fieldDef.label,
      required: fieldDef.required,
      page: 0,
      order: prev.length,
      width: 'full',
    }]);
  };

  const removeField = (fieldName: string) => {
    setFields(prev => prev.filter(f => f.fieldName !== fieldName).map((f, i) => ({ ...f, order: i })));
  };

  const moveField = (idx: number, dir: -1 | 1) => {
    setFields(prev => {
      const arr = [...prev];
      const targetIdx = idx + dir;
      if (targetIdx < 0 || targetIdx >= arr.length) return arr;
      [arr[idx], arr[targetIdx]] = [arr[targetIdx], arr[idx]];
      return arr.map((f, i) => ({ ...f, order: i }));
    });
  };

  const updateField = (fieldName: string, updates: Partial<FormFieldConfig>) => {
    setFields(prev => prev.map(f => f.fieldName === fieldName ? { ...f, ...updates } : f));
  };

  const getFieldDef = useCallback((fieldName: string) => {
    return entityFields.find(ef => ef.name === fieldName);
  }, [entityFields]);

  const availableFields = entityFields.filter(
    ef => !fields.find(f => f.fieldName === ef.name) && ef.status !== 'DELETED'
  );

  // -- Pages tab --
  const addPage = () => {
    setPages(prev => [...prev, { title: `Page ${prev.length + 1}` }]);
  };

  const removePage = (idx: number) => {
    setPages(prev => prev.filter((_, i) => i !== idx));
    // Reset fields on deleted page to page 0
    setFields(prev => prev.map(f => f.page === idx ? { ...f, page: 0 } : f));
  };

  const updatePage = (idx: number, updates: Partial<FormPageConfig>) => {
    setPages(prev => prev.map((p, i) => i === idx ? { ...p, ...updates } : p));
  };

  // -- Logic tab --
  const openAddRule = () => {
    setEditingRule({
      id: crypto.randomUUID().substring(0, 8),
      sourceField: '',
      operator: 'EQUALS',
      value: '',
      actions: [{ type: 'SHOW', targetField: '' }],
    });
    setRuleDialogOpen(true);
  };

  const openEditRule = (rule: ConditionalRule) => {
    setEditingRule({ ...rule, actions: rule.actions.map(a => ({ ...a })) });
    setRuleDialogOpen(true);
  };

  const saveRule = () => {
    if (!editingRule || !editingRule.sourceField) return;
    setConditionalRules(prev => {
      const idx = prev.findIndex(r => r.id === editingRule.id);
      if (idx >= 0) {
        const updated = [...prev];
        updated[idx] = editingRule;
        return updated;
      }
      return [...prev, editingRule];
    });
    setRuleDialogOpen(false);
    setEditingRule(null);
  };

  const deleteRule = (ruleId: string) => {
    setConditionalRules(prev => prev.filter(r => r.id !== ruleId));
  };

  const updateRuleAction = (idx: number, updates: Partial<ConditionalAction>) => {
    if (!editingRule) return;
    const actions = [...editingRule.actions];
    actions[idx] = { ...actions[idx], ...updates };
    setEditingRule({ ...editingRule, actions });
  };

  const addRuleAction = () => {
    if (!editingRule) return;
    setEditingRule({
      ...editingRule,
      actions: [...editingRule.actions, { type: 'SHOW', targetField: '' }],
    });
  };

  const removeRuleAction = (idx: number) => {
    if (!editingRule) return;
    setEditingRule({
      ...editingRule,
      actions: editingRule.actions.filter((_, i) => i !== idx),
    });
  };

  // -- Preview --
  const getVisibleFieldsByPage = () => {
    const sorted = [...fields]
      .filter(f => !f.hidden)
      .sort((a, b) => (a.order ?? 0) - (b.order ?? 0));
    if (pages.length === 0) return [sorted];
    const byPage: FormFieldConfig[][] = pages.map(() => []);
    sorted.forEach(f => {
      const pg = f.page ?? 0;
      if (pg < byPage.length) byPage[pg].push(f);
      else byPage[0].push(f);
    });
    return byPage;
  };

  if (loading) return <Box sx={{ p: 3, textAlign: 'center' }}><CircularProgress /></Box>;
  if (!form) return <Alert severity="error" sx={{ m: 3 }}>Form not found</Alert>;

  return (
    <Box sx={{ p: 3 }}>
      <Box sx={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', mb: 2 }}>
        <Box sx={{ display: 'flex', alignItems: 'center', gap: 1 }}>
          <IconButton onClick={() => navigate('/admin/forms')}><ArrowBack /></IconButton>
          <Typography variant="h5">Edit Form: {name}</Typography>
        </Box>
        <Button variant="contained" startIcon={<Save />} onClick={handleSave} disabled={saving}>
          {saving ? 'Saving...' : 'Save'}
        </Button>
      </Box>

      {error && <Alert severity="error" sx={{ mb: 2 }} onClose={() => setError(null)}>{error}</Alert>}

      {/* Name / Description row */}
      <Paper sx={{ p: 2, mb: 2 }}>
        <Grid container spacing={2}>
          <Grid item xs={12} sm={5}>
            <TextField fullWidth label="Form Name" value={name} onChange={e => setName(e.target.value)} size="small" />
          </Grid>
          <Grid item xs={12} sm={5}>
            <TextField fullWidth label="Description" value={description} onChange={e => setDescription(e.target.value)} size="small" />
          </Grid>
          <Grid item xs={12} sm={2}>
            <FormControl fullWidth size="small">
              <InputLabel>Type</InputLabel>
              <Select value={formType} label="Type" onChange={e => setFormType(e.target.value as 'FORM' | 'SURVEY')}>
                <MenuItem value="FORM">Form</MenuItem>
                <MenuItem value="SURVEY">Survey</MenuItem>
              </Select>
            </FormControl>
          </Grid>
        </Grid>
      </Paper>

      <Tabs value={tab} onChange={(_, v) => setTab(v)} sx={{ borderBottom: 1, borderColor: 'divider' }}>
        <Tab label={`Fields (${fields.length})`} />
        <Tab label={`Pages (${pages.length})`} />
        <Tab label={`Logic (${conditionalRules.length})`} />
        <Tab label="Settings" />
        <Tab label="Preview" />
      </Tabs>

      {/* ===== Tab 0: Fields ===== */}
      <TabPanel value={tab} index={0}>
        <Grid container spacing={2}>
          {/* Available fields */}
          <Grid item xs={12} md={4}>
            <Paper sx={{ p: 2, maxHeight: 500, overflow: 'auto' }}>
              <Typography variant="subtitle2" color="text.secondary" sx={{ mb: 1 }}>
                Available Entity Fields
              </Typography>
              {availableFields.length === 0 ? (
                <Typography variant="body2" color="text.secondary">All fields added</Typography>
              ) : (
                availableFields.map(ef => (
                  <Box key={ef.id} sx={{
                    display: 'flex', justifyContent: 'space-between', alignItems: 'center',
                    p: 1, borderRadius: 1, '&:hover': { bgcolor: 'action.hover' },
                  }}>
                    <Box>
                      <Typography variant="body2">{ef.label || ef.name}</Typography>
                      <Typography variant="caption" color="text.secondary">{ef.fieldType}</Typography>
                    </Box>
                    <Button size="small" onClick={() => addField(ef)}>Add</Button>
                  </Box>
                ))
              )}
            </Paper>
          </Grid>

          {/* Selected fields */}
          <Grid item xs={12} md={8}>
            <Paper sx={{ p: 2 }}>
              <Typography variant="subtitle2" color="text.secondary" sx={{ mb: 1 }}>
                Form Fields (drag order)
              </Typography>
              {fields.length === 0 ? (
                <Typography variant="body2" color="text.secondary" sx={{ py: 3, textAlign: 'center' }}>
                  No fields selected. Add fields from the left panel.
                </Typography>
              ) : (
                fields.sort((a, b) => (a.order ?? 0) - (b.order ?? 0)).map((field, idx) => {
                  const def = getFieldDef(field.fieldName);
                  const isExpanded = expandedField === field.fieldName;
                  return (
                    <Card key={field.fieldName} variant="outlined" sx={{ mb: 1 }}>
                      <CardContent sx={{ py: 1, '&:last-child': { pb: 1 } }}>
                        <Box sx={{ display: 'flex', alignItems: 'center', gap: 1 }}>
                          <Box sx={{ display: 'flex', flexDirection: 'column' }}>
                            <IconButton size="small" onClick={() => moveField(idx, -1)} disabled={idx === 0}>
                              <ArrowUpward sx={{ fontSize: 16 }} />
                            </IconButton>
                            <IconButton size="small" onClick={() => moveField(idx, 1)} disabled={idx === fields.length - 1}>
                              <ArrowDownward sx={{ fontSize: 16 }} />
                            </IconButton>
                          </Box>
                          <Box sx={{ flexGrow: 1, cursor: 'pointer' }}
                            onClick={() => setExpandedField(isExpanded ? null : field.fieldName)}>
                            <Typography variant="body2" fontWeight={500}>
                              {field.label || def?.label || field.fieldName}
                            </Typography>
                            <Typography variant="caption" color="text.secondary">
                              {def?.fieldType || 'TEXT'} | {field.width || 'full'} width
                              {field.hidden && ' | Hidden'}
                            </Typography>
                          </Box>
                          <FormControlLabel
                            control={
                              <Switch size="small" checked={field.required || false}
                                onChange={e => updateField(field.fieldName, { required: e.target.checked })} />
                            }
                            label={<Typography variant="caption">Required</Typography>}
                          />
                          <FormControl size="small" sx={{ minWidth: 90 }}>
                            <Select value={field.width || 'full'} size="small"
                              onChange={e => updateField(field.fieldName, { width: e.target.value as 'full' | 'half' })}>
                              <MenuItem value="full">Full</MenuItem>
                              <MenuItem value="half">Half</MenuItem>
                            </Select>
                          </FormControl>
                          <Tooltip title={field.hidden ? 'Show' : 'Hide'}>
                            <IconButton size="small"
                              onClick={() => updateField(field.fieldName, { hidden: !field.hidden })}>
                              {field.hidden ? <VisibilityOff fontSize="small" /> : <Visibility fontSize="small" />}
                            </IconButton>
                          </Tooltip>
                          <IconButton size="small" color="error" onClick={() => removeField(field.fieldName)}>
                            <Delete fontSize="small" />
                          </IconButton>
                        </Box>

                        {isExpanded && (
                          <Box sx={{ mt: 1.5, pl: 5 }}>
                            <Grid container spacing={1}>
                              <Grid item xs={6}>
                                <TextField fullWidth size="small" label="Label Override"
                                  value={field.label || ''} onChange={e => updateField(field.fieldName, { label: e.target.value || undefined })} />
                              </Grid>
                              <Grid item xs={6}>
                                <TextField fullWidth size="small" label="Placeholder"
                                  value={field.placeholder || ''} onChange={e => updateField(field.fieldName, { placeholder: e.target.value || undefined })} />
                              </Grid>
                              <Grid item xs={6}>
                                <TextField fullWidth size="small" label="Help Text"
                                  value={field.helpText || ''} onChange={e => updateField(field.fieldName, { helpText: e.target.value || undefined })} />
                              </Grid>
                              <Grid item xs={6}>
                                <TextField fullWidth size="small" label="Default Value"
                                  value={field.defaultValue || ''} onChange={e => updateField(field.fieldName, { defaultValue: e.target.value || undefined })} />
                              </Grid>
                              {pages.length > 0 && (
                                <Grid item xs={6}>
                                  <FormControl fullWidth size="small">
                                    <InputLabel>Page</InputLabel>
                                    <Select value={field.page ?? 0} label="Page"
                                      onChange={e => updateField(field.fieldName, { page: Number(e.target.value) })}>
                                      {pages.map((p, pi) => (
                                        <MenuItem key={pi} value={pi}>{p.title || `Page ${pi + 1}`}</MenuItem>
                                      ))}
                                    </Select>
                                  </FormControl>
                                </Grid>
                              )}
                            </Grid>
                          </Box>
                        )}
                      </CardContent>
                    </Card>
                  );
                })
              )}
            </Paper>
          </Grid>
        </Grid>
      </TabPanel>

      {/* ===== Tab 1: Pages ===== */}
      <TabPanel value={tab} index={1}>
        <Box sx={{ mb: 2, display: 'flex', justifyContent: 'space-between', alignItems: 'center' }}>
          <Typography variant="body2" color="text.secondary">
            Multi-page forms show fields as a step-by-step wizard. No pages = single-page form.
          </Typography>
          <Button variant="outlined" startIcon={<Add />} onClick={addPage}>Add Page</Button>
        </Box>
        {pages.length === 0 ? (
          <Paper sx={{ p: 4, textAlign: 'center' }}>
            <Typography color="text.secondary">Single-page form. Add pages for a wizard-style form.</Typography>
          </Paper>
        ) : (
          pages.map((page, idx) => (
            <Paper key={idx} sx={{ p: 2, mb: 1 }}>
              <Box sx={{ display: 'flex', alignItems: 'center', gap: 2 }}>
                <Chip label={`Page ${idx + 1}`} size="small" />
                <TextField size="small" label="Title" value={page.title}
                  onChange={e => updatePage(idx, { title: e.target.value })} sx={{ flexGrow: 1 }} />
                <TextField size="small" label="Description" value={page.description || ''}
                  onChange={e => updatePage(idx, { description: e.target.value || undefined })} sx={{ flexGrow: 1 }} />
                <IconButton size="small" color="error" onClick={() => removePage(idx)}>
                  <Delete fontSize="small" />
                </IconButton>
              </Box>
              <Typography variant="caption" color="text.secondary" sx={{ mt: 1, display: 'block', pl: 1 }}>
                Fields on this page: {fields.filter(f => (f.page ?? 0) === idx).length}
              </Typography>
            </Paper>
          ))
        )}
      </TabPanel>

      {/* ===== Tab 2: Logic ===== */}
      <TabPanel value={tab} index={2}>
        <Box sx={{ mb: 2, display: 'flex', justifyContent: 'space-between', alignItems: 'center' }}>
          <Typography variant="body2" color="text.secondary">
            Define rules to show/hide/require fields based on other field values.
          </Typography>
          <Button variant="outlined" startIcon={<Add />} onClick={openAddRule}>Add Rule</Button>
        </Box>
        {conditionalRules.length === 0 ? (
          <Paper sx={{ p: 4, textAlign: 'center' }}>
            <Typography color="text.secondary">No conditional rules. All fields always visible.</Typography>
          </Paper>
        ) : (
          conditionalRules.map(rule => (
            <Paper key={rule.id} sx={{ p: 2, mb: 1 }}>
              <Box sx={{ display: 'flex', justifyContent: 'space-between', alignItems: 'start' }}>
                <Box>
                  <Typography variant="body2">
                    When <strong>{rule.sourceField}</strong> {rule.operator.toLowerCase().replace('_', ' ')} <strong>{rule.value || '""'}</strong>
                  </Typography>
                  {rule.actions.map((a, i) => (
                    <Typography key={i} variant="caption" color="text.secondary" sx={{ display: 'block', pl: 2 }}>
                      → {a.type} "{a.targetField}"
                    </Typography>
                  ))}
                </Box>
                <Box>
                  <Button size="small" onClick={() => openEditRule(rule)}>Edit</Button>
                  <IconButton size="small" color="error" onClick={() => deleteRule(rule.id)}>
                    <Delete fontSize="small" />
                  </IconButton>
                </Box>
              </Box>
            </Paper>
          ))
        )}

        {/* Rule Dialog */}
        <Dialog open={ruleDialogOpen} onClose={() => setRuleDialogOpen(false)} maxWidth="sm" fullWidth>
          <DialogTitle>{editingRule && conditionalRules.find(r => r.id === editingRule.id) ? 'Edit Rule' : 'Add Rule'}</DialogTitle>
          <DialogContent>
            {editingRule && (
              <Box sx={{ display: 'flex', flexDirection: 'column', gap: 2, mt: 1 }}>
                <FormControl fullWidth size="small">
                  <InputLabel>When Field</InputLabel>
                  <Select value={editingRule.sourceField} label="When Field"
                    onChange={e => setEditingRule({ ...editingRule, sourceField: e.target.value })}>
                    {fields.map(f => (
                      <MenuItem key={f.fieldName} value={f.fieldName}>{f.label || f.fieldName}</MenuItem>
                    ))}
                  </Select>
                </FormControl>
                <FormControl fullWidth size="small">
                  <InputLabel>Operator</InputLabel>
                  <Select value={editingRule.operator} label="Operator"
                    onChange={e => setEditingRule({ ...editingRule, operator: e.target.value as ConditionalRule['operator'] })}>
                    <MenuItem value="EQUALS">Equals</MenuItem>
                    <MenuItem value="NOT_EQUALS">Not Equals</MenuItem>
                    <MenuItem value="CONTAINS">Contains</MenuItem>
                    <MenuItem value="IS_EMPTY">Is Empty</MenuItem>
                    <MenuItem value="IS_NOT_EMPTY">Is Not Empty</MenuItem>
                  </Select>
                </FormControl>
                {!['IS_EMPTY', 'IS_NOT_EMPTY'].includes(editingRule.operator) && (
                  <TextField fullWidth size="small" label="Value"
                    value={editingRule.value} onChange={e => setEditingRule({ ...editingRule, value: e.target.value })} />
                )}
                <Divider />
                <Typography variant="subtitle2">Actions</Typography>
                {editingRule.actions.map((action, i) => (
                  <Box key={i} sx={{ display: 'flex', gap: 1, alignItems: 'center' }}>
                    <FormControl size="small" sx={{ minWidth: 130 }}>
                      <InputLabel>Action</InputLabel>
                      <Select value={action.type} label="Action"
                        onChange={e => updateRuleAction(i, { type: e.target.value as ConditionalAction['type'] })}>
                        <MenuItem value="SHOW">Show</MenuItem>
                        <MenuItem value="HIDE">Hide</MenuItem>
                        <MenuItem value="REQUIRE">Require</MenuItem>
                        <MenuItem value="UNREQUIRE">Unrequire</MenuItem>
                      </Select>
                    </FormControl>
                    <FormControl size="small" sx={{ flexGrow: 1 }}>
                      <InputLabel>Target Field</InputLabel>
                      <Select value={action.targetField} label="Target Field"
                        onChange={e => updateRuleAction(i, { targetField: e.target.value })}>
                        {fields
                          .filter(f => f.fieldName !== editingRule.sourceField)
                          .map(f => (
                            <MenuItem key={f.fieldName} value={f.fieldName}>{f.label || f.fieldName}</MenuItem>
                          ))}
                      </Select>
                    </FormControl>
                    <IconButton size="small" color="error" onClick={() => removeRuleAction(i)}
                      disabled={editingRule.actions.length <= 1}>
                      <Delete fontSize="small" />
                    </IconButton>
                  </Box>
                ))}
                <Button size="small" onClick={addRuleAction}>+ Add Action</Button>
              </Box>
            )}
          </DialogContent>
          <DialogActions>
            <Button onClick={() => setRuleDialogOpen(false)}>Cancel</Button>
            <Button variant="contained" onClick={saveRule}
              disabled={!editingRule?.sourceField || editingRule?.actions.some(a => !a.targetField)}>
              Save Rule
            </Button>
          </DialogActions>
        </Dialog>
      </TabPanel>

      {/* ===== Tab 3: Settings ===== */}
      <TabPanel value={tab} index={3}>
        <Paper sx={{ p: 3 }}>
          <Grid container spacing={2}>
            <Grid item xs={12} sm={6}>
              <TextField fullWidth label="Submit Button Text" value={submitButtonText}
                onChange={e => setSubmitButtonText(e.target.value)}
                placeholder="Submit" />
            </Grid>
            <Grid item xs={12} sm={6}>
              <TextField fullWidth label="Theme Color" value={settings.themeColor || ''}
                onChange={e => setSettings({ ...settings, themeColor: e.target.value || undefined })}
                placeholder="#1976d2"
                InputProps={{
                  startAdornment: settings.themeColor ? (
                    <Box sx={{ width: 20, height: 20, borderRadius: '50%', bgcolor: settings.themeColor, mr: 1, flexShrink: 0 }} />
                  ) : null,
                }} />
            </Grid>
            <Grid item xs={12}>
              <TextField fullWidth label="Thank You Message" value={thankYouMessage}
                onChange={e => setThankYouMessage(e.target.value)}
                multiline rows={2} placeholder="Thank you for your submission!" />
            </Grid>
            <Grid item xs={12} sm={6}>
              <TextField fullWidth label="Confirmation Message" value={settings.confirmationMessage || ''}
                onChange={e => setSettings({ ...settings, confirmationMessage: e.target.value || undefined })}
                placeholder="Your response has been recorded." />
            </Grid>
            <Grid item xs={12} sm={6}>
              <TextField fullWidth label="Redirect URL (after submit)" value={settings.redirectUrl || ''}
                onChange={e => setSettings({ ...settings, redirectUrl: e.target.value || undefined })}
                placeholder="https://example.com/thank-you" />
            </Grid>
            <Grid item xs={12} sm={6}>
              <TextField fullWidth label="Notification Email" value={settings.notifyEmail || ''}
                onChange={e => setSettings({ ...settings, notifyEmail: e.target.value || undefined })}
                placeholder="admin@example.com" />
            </Grid>
            <Grid item xs={12} sm={6}>
              <TextField fullWidth label="Closed Message" value={settings.closedMessage || ''}
                onChange={e => setSettings({ ...settings, closedMessage: e.target.value || undefined })}
                placeholder="This form is no longer accepting responses." />
            </Grid>
            <Grid item xs={12}>
              <Divider sx={{ my: 1 }} />
            </Grid>
            <Grid item xs={12} sm={4}>
              <FormControlLabel
                control={<Switch checked={isPublic} onChange={e => setIsPublic(e.target.checked)} />}
                label="Public (no login required)" />
            </Grid>
            <Grid item xs={12} sm={4}>
              <FormControlLabel
                control={<Switch checked={allowMultiple} onChange={e => setAllowMultiple(e.target.checked)} />}
                label="Allow multiple responses" />
            </Grid>
            <Grid item xs={12} sm={4}>
              <FormControlLabel
                control={<Switch checked={settings.showProgressBar || false}
                  onChange={e => setSettings({ ...settings, showProgressBar: e.target.checked })} />}
                label="Show progress bar (multi-page)" />
            </Grid>
          </Grid>
        </Paper>
      </TabPanel>

      {/* ===== Tab 4: Preview ===== */}
      <TabPanel value={tab} index={4}>
        <Paper sx={{ p: 3, maxWidth: 700, mx: 'auto', border: `2px solid ${settings.themeColor || '#1976d2'}` }}>
          <Typography variant="h5" sx={{ color: settings.themeColor || '#1976d2', mb: 1 }}>
            {name || 'Untitled Form'}
          </Typography>
          {description && (
            <Typography variant="body2" color="text.secondary" sx={{ mb: 2 }}>{description}</Typography>
          )}

          {getVisibleFieldsByPage().map((pageFields, pageIdx) => (
            <Box key={pageIdx}>
              {pages.length > 0 && pages[pageIdx] && (
                <Box sx={{ mb: 2 }}>
                  {settings.showProgressBar && pages.length > 1 && (
                    <Box sx={{ mb: 1 }}>
                      <Typography variant="caption">
                        Page {pageIdx + 1} of {pages.length}
                      </Typography>
                      <Box sx={{
                        height: 4, bgcolor: 'grey.200', borderRadius: 2, mt: 0.5,
                        '& > div': { height: '100%', borderRadius: 2, bgcolor: settings.themeColor || 'primary.main' },
                      }}>
                        <Box sx={{ width: `${((pageIdx + 1) / pages.length) * 100}%` }} />
                      </Box>
                    </Box>
                  )}
                  <Typography variant="h6">{pages[pageIdx].title}</Typography>
                  {pages[pageIdx].description && (
                    <Typography variant="body2" color="text.secondary">{pages[pageIdx].description}</Typography>
                  )}
                  <Divider sx={{ mt: 1, mb: 2 }} />
                </Box>
              )}
              <Grid container spacing={2}>
                {pageFields.map(field => {
                  const def = getFieldDef(field.fieldName);
                  return (
                    <Grid item xs={12} sm={field.width === 'half' ? 6 : 12} key={field.fieldName}>
                      <TextField
                        fullWidth
                        label={`${field.label || def?.label || field.fieldName}${field.required ? ' *' : ''}`}
                        placeholder={field.placeholder || def?.placeholder || ''}
                        helperText={field.helpText || def?.helpText || ''}
                        defaultValue={field.defaultValue || ''}
                        disabled
                        size="small"
                        multiline={def?.fieldType === 'MULTI_LINE_TEXT' || def?.fieldType === 'RICH_TEXT'}
                        rows={def?.fieldType === 'MULTI_LINE_TEXT' ? 3 : undefined}
                      />
                    </Grid>
                  );
                })}
              </Grid>
            </Box>
          ))}

          <Box sx={{ mt: 3, display: 'flex', justifyContent: 'flex-end' }}>
            <Button variant="contained" disabled
              sx={{ bgcolor: settings.themeColor || undefined }}>
              {submitButtonText || 'Submit'}
            </Button>
          </Box>
        </Paper>
      </TabPanel>
    </Box>
  );
};

export default FormBuilderPage;
