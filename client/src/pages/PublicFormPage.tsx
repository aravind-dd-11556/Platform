import React, { useEffect, useState, useCallback } from 'react';
import {
  Box, Typography, Button, TextField, Paper, Grid, CircularProgress,
  LinearProgress, Alert,
} from '@mui/material';
import { useParams } from 'react-router-dom';
import { publicFormService } from '../services/publicFormService';
import {
  FormResponse, FormFieldConfig, FormSettings,
} from '../types';

const PublicFormPage: React.FC = () => {
  const { slug } = useParams<{ slug: string }>();

  const [form, setForm] = useState<FormResponse | null>(null);
  const [loading, setLoading] = useState(true);
  const [submitting, setSubmitting] = useState(false);
  const [submitted, setSubmitted] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [formError, setFormError] = useState<string | null>(null);

  // Multi-page state
  const [currentPage, setCurrentPage] = useState(0);

  // Form data
  const [values, setValues] = useState<Record<string, unknown>>({});
  const [fieldErrors, setFieldErrors] = useState<Record<string, string>>({});

  useEffect(() => {
    const load = async () => {
      try {
        setLoading(true);
        const data = await publicFormService.getForm(slug!);
        setForm(data);
        // Set default values
        const defaults: Record<string, unknown> = {};
        (data.fields || []).forEach(f => {
          if (f.defaultValue) defaults[f.fieldName] = f.defaultValue;
        });
        setValues(defaults);
      } catch (err) {
        setFormError((err as { message?: string })?.message || 'Form not found or no longer available.');
      } finally {
        setLoading(false);
      }
    };
    if (slug) load();
  }, [slug]);

  // Conditional logic evaluation
  const evaluateRules = useCallback((): { hidden: Set<string>; required: Set<string>; unrequired: Set<string> } => {
    const hidden = new Set<string>();
    const required = new Set<string>();
    const unrequired = new Set<string>();

    if (!form?.conditionalRules) return { hidden, required, unrequired };

    for (const rule of form.conditionalRules) {
      const sourceVal = String(values[rule.sourceField] ?? '');
      let match = false;

      switch (rule.operator) {
        case 'EQUALS': match = sourceVal === rule.value; break;
        case 'NOT_EQUALS': match = sourceVal !== rule.value; break;
        case 'CONTAINS': match = sourceVal.includes(rule.value); break;
        case 'IS_EMPTY': match = !sourceVal; break;
        case 'IS_NOT_EMPTY': match = !!sourceVal; break;
      }

      if (match) {
        for (const action of rule.actions) {
          switch (action.type) {
            case 'SHOW': /* field already visible by default */ break;
            case 'HIDE': hidden.add(action.targetField); break;
            case 'REQUIRE': required.add(action.targetField); break;
            case 'UNREQUIRE': unrequired.add(action.targetField); break;
          }
        }
      }
    }

    return { hidden, required, unrequired };
  }, [form, values]);

  const { hidden, required: ruleRequired, unrequired } = evaluateRules();

  const isFieldVisible = (fieldName: string, fieldConfig: FormFieldConfig): boolean => {
    if (fieldConfig.hidden) return false;
    if (hidden.has(fieldName)) return false;
    return true;
  };

  const isFieldRequired = (fieldConfig: FormFieldConfig): boolean => {
    if (unrequired.has(fieldConfig.fieldName)) return false;
    if (ruleRequired.has(fieldConfig.fieldName)) return true;
    return fieldConfig.required || false;
  };

  const fields = (form?.fields || [])
    .sort((a, b) => (a.order ?? 0) - (b.order ?? 0));

  const pages = form?.pages || [];
  const settings: FormSettings = form?.settings || {};
  const totalPages = pages.length || 1;

  const getPageFields = (pageIdx: number): FormFieldConfig[] => {
    if (pages.length === 0) return fields;
    return fields.filter(f => (f.page ?? 0) === pageIdx);
  };

  const currentPageFields = getPageFields(currentPage);

  const setValue = (fieldName: string, value: unknown) => {
    setValues(prev => ({ ...prev, [fieldName]: value }));
    setFieldErrors(prev => {
      const next = { ...prev };
      delete next[fieldName];
      return next;
    });
  };

  const validateCurrentPage = (): boolean => {
    const errors: Record<string, string> = {};
    for (const field of currentPageFields) {
      if (!isFieldVisible(field.fieldName, field)) continue;
      if (isFieldRequired(field)) {
        const val = values[field.fieldName];
        if (val === undefined || val === null || val === '') {
          errors[field.fieldName] = 'This field is required';
        }
      }
    }
    setFieldErrors(errors);
    return Object.keys(errors).length === 0;
  };

  const handleNext = () => {
    if (!validateCurrentPage()) return;
    setCurrentPage(prev => Math.min(prev + 1, totalPages - 1));
  };

  const handleBack = () => {
    setCurrentPage(prev => Math.max(prev - 1, 0));
  };

  const handleSubmit = async () => {
    if (!validateCurrentPage()) return;
    if (!form) return;

    try {
      setSubmitting(true);
      setError(null);
      await publicFormService.submitForm(slug!, values);
      setSubmitted(true);

      if (settings.redirectUrl) {
        window.location.href = settings.redirectUrl;
      }
    } catch (err) {
      setError((err as { message?: string })?.message || 'Submission failed. Please try again.');
    } finally {
      setSubmitting(false);
    }
  };

  const themeColor = settings.themeColor || '#1976d2';

  // Loading state
  if (loading) {
    return (
      <Box sx={{ minHeight: '100vh', display: 'flex', alignItems: 'center', justifyContent: 'center', bgcolor: '#f5f5f5' }}>
        <CircularProgress />
      </Box>
    );
  }

  // Form not found / closed
  if (formError || !form) {
    return (
      <Box sx={{ minHeight: '100vh', display: 'flex', alignItems: 'center', justifyContent: 'center', bgcolor: '#f5f5f5' }}>
        <Paper sx={{ p: 4, maxWidth: 500, textAlign: 'center' }}>
          <Typography variant="h6" color="text.secondary">
            {settings.closedMessage || formError || 'This form is not available.'}
          </Typography>
        </Paper>
      </Box>
    );
  }

  // Submitted state
  if (submitted) {
    return (
      <Box sx={{ minHeight: '100vh', display: 'flex', alignItems: 'center', justifyContent: 'center', bgcolor: '#f5f5f5' }}>
        <Paper sx={{ p: 4, maxWidth: 500, textAlign: 'center' }}>
          <Typography variant="h5" sx={{ color: themeColor, mb: 2 }}>
            {form.thankYouMessage || settings.confirmationMessage || 'Thank you for your response!'}
          </Typography>
          <Typography variant="body2" color="text.secondary">
            Your submission has been recorded.
          </Typography>
          {form.allowMultipleResponses && (
            <Button sx={{ mt: 2 }} variant="outlined"
              onClick={() => { setSubmitted(false); setValues({}); setCurrentPage(0); }}>
              Submit another response
            </Button>
          )}
        </Paper>
      </Box>
    );
  }

  // Form rendering
  return (
    <Box sx={{ minHeight: '100vh', bgcolor: '#f5f5f5', py: 4 }}>
      <Paper sx={{ maxWidth: 700, mx: 'auto', p: { xs: 2, sm: 4 } }}>
        {/* Header */}
        <Box sx={{ borderTop: `4px solid ${themeColor}`, mt: -4, mx: { xs: -2, sm: -4 }, mb: 3, pt: 3, px: { xs: 2, sm: 4 } }}>
          <Typography variant="h5" sx={{ fontWeight: 600 }}>{form.name}</Typography>
          {form.description && (
            <Typography variant="body2" color="text.secondary" sx={{ mt: 0.5 }}>{form.description}</Typography>
          )}
        </Box>

        {/* Progress bar */}
        {settings.showProgressBar && totalPages > 1 && (
          <Box sx={{ mb: 2 }}>
            <Box sx={{ display: 'flex', justifyContent: 'space-between', mb: 0.5 }}>
              <Typography variant="caption">
                Page {currentPage + 1} of {totalPages}
              </Typography>
              <Typography variant="caption">
                {Math.round(((currentPage + 1) / totalPages) * 100)}%
              </Typography>
            </Box>
            <LinearProgress
              variant="determinate"
              value={((currentPage + 1) / totalPages) * 100}
              sx={{ height: 6, borderRadius: 3, '& .MuiLinearProgress-bar': { bgcolor: themeColor } }}
            />
          </Box>
        )}

        {/* Page title */}
        {pages.length > 0 && pages[currentPage] && (
          <Box sx={{ mb: 2 }}>
            <Typography variant="h6">{pages[currentPage].title}</Typography>
            {pages[currentPage].description && (
              <Typography variant="body2" color="text.secondary">{pages[currentPage].description}</Typography>
            )}
          </Box>
        )}

        {error && <Alert severity="error" sx={{ mb: 2 }}>{error}</Alert>}

        {/* Fields */}
        <Grid container spacing={2}>
          {currentPageFields.map(field => {
            if (!isFieldVisible(field.fieldName, field)) return null;
            const req = isFieldRequired(field);
            const fieldErr = fieldErrors[field.fieldName];
            const val = values[field.fieldName] ?? '';

            return (
              <Grid item xs={12} sm={field.width === 'half' ? 6 : 12} key={field.fieldName}>
                <TextField
                  fullWidth
                  label={`${field.label || field.fieldName}${req ? ' *' : ''}`}
                  placeholder={field.placeholder || ''}
                  helperText={fieldErr || field.helpText || ''}
                  error={!!fieldErr}
                  value={val}
                  onChange={e => setValue(field.fieldName, e.target.value)}
                  size="small"
                />
              </Grid>
            );
          })}
        </Grid>

        {/* Navigation */}
        <Box sx={{ mt: 3, display: 'flex', justifyContent: 'space-between' }}>
          {totalPages > 1 && currentPage > 0 ? (
            <Button onClick={handleBack}>Back</Button>
          ) : <Box />}
          {currentPage < totalPages - 1 ? (
            <Button variant="contained" onClick={handleNext}
              sx={{ bgcolor: themeColor, '&:hover': { bgcolor: themeColor, filter: 'brightness(0.9)' } }}>
              Next
            </Button>
          ) : (
            <Button variant="contained" onClick={handleSubmit} disabled={submitting}
              sx={{ bgcolor: themeColor, '&:hover': { bgcolor: themeColor, filter: 'brightness(0.9)' } }}>
              {submitting ? 'Submitting...' : (form.submitButtonText || 'Submit')}
            </Button>
          )}
        </Box>
      </Paper>

      <Typography variant="caption" color="text.disabled" sx={{ display: 'block', textAlign: 'center', mt: 2 }}>
        Powered by Universal SaaS Platform
      </Typography>
    </Box>
  );
};

export default PublicFormPage;
