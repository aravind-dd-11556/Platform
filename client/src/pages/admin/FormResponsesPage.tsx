import React, { useEffect, useState } from 'react';
import {
  Box, Typography, Button, Paper, Grid, CircularProgress, Alert, IconButton,
  Table, TableBody, TableCell, TableContainer, TableHead, TableRow, TablePagination,
  Card, CardContent, LinearProgress,
} from '@mui/material';
import { ArrowBack, Download } from '@mui/icons-material';
import { useParams, useNavigate } from 'react-router-dom';
import { formService } from '../../services/formService';
import { FormResponse, FormStatsResponse } from '../../types';

const FormResponsesPage: React.FC = () => {
  const { formId } = useParams<{ formId: string }>();
  const navigate = useNavigate();
  const id = Number(formId);

  const [form, setForm] = useState<FormResponse | null>(null);
  const [stats, setStats] = useState<FormStatsResponse | null>(null);
  const [responses, setResponses] = useState<Record<string, unknown>[]>([]);
  const [totalElements, setTotalElements] = useState(0);
  const [page, setPage] = useState(0);
  const [rowsPerPage, setRowsPerPage] = useState(20);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);

  useEffect(() => {
    const load = async () => {
      try {
        setLoading(true);
        const [formData, statsData] = await Promise.all([
          formService.get(id),
          formService.getStats(id),
        ]);
        setForm(formData);
        setStats(statsData);
        setError(null);
      } catch (err) {
        setError((err as { message?: string })?.message || 'Failed to load form');
      } finally {
        setLoading(false);
      }
    };
    load();
  }, [formId]);

  useEffect(() => {
    const loadResponses = async () => {
      try {
        const data = await formService.getResponses(id, page, rowsPerPage);
        setResponses(data.content || []);
        setTotalElements(data.totalElements || 0);
      } catch (err) {
        setError((err as { message?: string })?.message || 'Failed to load responses');
      }
    };
    if (form) loadResponses();
  }, [formId, page, rowsPerPage, form]);

  const handleExport = async () => {
    try {
      await formService.exportCsv(id);
    } catch (err) {
      setError((err as { message?: string })?.message || 'Export failed');
    }
  };

  // Get column headers from form fields config
  const getColumns = (): { key: string; label: string }[] => {
    if (!form?.fields || form.fields.length === 0) {
      // Fallback: derive columns from first response
      if (responses.length > 0) {
        return Object.keys(responses[0])
          .filter(k => !['id', 'status', 'version'].includes(k))
          .slice(0, 10)
          .map(k => ({ key: k, label: k }));
      }
      return [];
    }
    return form.fields
      .filter(f => !f.hidden)
      .sort((a, b) => (a.order ?? 0) - (b.order ?? 0))
      .map(f => ({ key: f.fieldName, label: f.label || f.fieldName }));
  };

  const formatValue = (val: unknown): string => {
    if (val === null || val === undefined) return '-';
    if (typeof val === 'boolean') return val ? 'Yes' : 'No';
    return String(val);
  };

  if (loading) return <Box sx={{ p: 3, textAlign: 'center' }}><CircularProgress /></Box>;
  if (!form) return <Alert severity="error" sx={{ m: 3 }}>Form not found</Alert>;

  const columns = getColumns();

  return (
    <Box sx={{ p: 3 }}>
      <Box sx={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', mb: 3 }}>
        <Box sx={{ display: 'flex', alignItems: 'center', gap: 1 }}>
          <IconButton onClick={() => navigate('/admin/forms')}><ArrowBack /></IconButton>
          <Box>
            <Typography variant="h5">{form.name} — Responses</Typography>
            <Typography variant="body2" color="text.secondary">
              {form.formType} | {form.isPublished ? 'Published' : 'Draft'}
            </Typography>
          </Box>
        </Box>
        <Button variant="outlined" startIcon={<Download />} onClick={handleExport}
          disabled={totalElements === 0}>
          Export CSV
        </Button>
      </Box>

      {error && <Alert severity="error" sx={{ mb: 2 }} onClose={() => setError(null)}>{error}</Alert>}

      {/* Stats Cards */}
      {stats && (
        <Grid container spacing={2} sx={{ mb: 3 }}>
          <Grid item xs={12} sm={4}>
            <Card>
              <CardContent>
                <Typography variant="overline" color="text.secondary">Total Responses</Typography>
                <Typography variant="h4">{stats.totalResponses}</Typography>
              </CardContent>
            </Card>
          </Grid>
          <Grid item xs={12} sm={4}>
            <Card>
              <CardContent>
                <Typography variant="overline" color="text.secondary">Today</Typography>
                <Typography variant="h4">{stats.todayResponses}</Typography>
              </CardContent>
            </Card>
          </Grid>
          <Grid item xs={12} sm={4}>
            <Card>
              <CardContent>
                <Typography variant="overline" color="text.secondary">Fields</Typography>
                <Typography variant="h4">{form.fields?.length || 0}</Typography>
              </CardContent>
            </Card>
          </Grid>
        </Grid>
      )}

      {/* Field Stats (for SURVEY type) */}
      {form.formType === 'SURVEY' && stats?.fieldStats && stats.fieldStats.length > 0 && (
        <Paper sx={{ p: 2, mb: 3 }}>
          <Typography variant="h6" sx={{ mb: 2 }}>Field Analytics</Typography>
          {stats.fieldStats.map(fs => (
            <Box key={fs.fieldName} sx={{ mb: 2 }}>
              <Box sx={{ display: 'flex', justifyContent: 'space-between', mb: 0.5 }}>
                <Typography variant="body2" fontWeight={500}>{fs.label || fs.fieldName}</Typography>
                <Typography variant="caption" color="text.secondary">
                  {fs.responseCount} response{fs.responseCount !== 1 ? 's' : ''}
                </Typography>
              </Box>
              {stats.totalResponses > 0 && (
                <LinearProgress
                  variant="determinate"
                  value={(fs.responseCount / stats.totalResponses) * 100}
                  sx={{ height: 8, borderRadius: 4, mb: 1 }}
                />
              )}
              {fs.topValues && fs.topValues.length > 0 && (
                <Box sx={{ pl: 1 }}>
                  {fs.topValues.slice(0, 5).map(tv => (
                    <Box key={tv.value} sx={{ display: 'flex', justifyContent: 'space-between', py: 0.25 }}>
                      <Typography variant="caption">{tv.value || '(empty)'}</Typography>
                      <Typography variant="caption" color="text.secondary">{tv.count}</Typography>
                    </Box>
                  ))}
                </Box>
              )}
            </Box>
          ))}
        </Paper>
      )}

      {/* Responses Table */}
      <TableContainer component={Paper}>
        <Table size="small">
          <TableHead>
            <TableRow>
              <TableCell>#</TableCell>
              {columns.map(col => (
                <TableCell key={col.key}>{col.label}</TableCell>
              ))}
              <TableCell>Submitted</TableCell>
            </TableRow>
          </TableHead>
          <TableBody>
            {responses.length === 0 ? (
              <TableRow>
                <TableCell colSpan={columns.length + 2} sx={{ textAlign: 'center', py: 4 }}>
                  <Typography color="text.secondary">No responses yet</Typography>
                </TableCell>
              </TableRow>
            ) : (
              responses.map((row, idx) => (
                <TableRow key={row.id as number || idx} hover>
                  <TableCell>{page * rowsPerPage + idx + 1}</TableCell>
                  {columns.map(col => (
                    <TableCell key={col.key}>
                      <Typography variant="body2" noWrap sx={{ maxWidth: 200 }}>
                        {formatValue(row[col.key])}
                      </Typography>
                    </TableCell>
                  ))}
                  <TableCell>
                    <Typography variant="caption">
                      {row.createdAt ? new Date(row.createdAt as string).toLocaleString() : '-'}
                    </Typography>
                  </TableCell>
                </TableRow>
              ))
            )}
          </TableBody>
        </Table>
        <TablePagination
          component="div"
          count={totalElements}
          page={page}
          onPageChange={(_, p) => setPage(p)}
          rowsPerPage={rowsPerPage}
          onRowsPerPageChange={e => { setRowsPerPage(parseInt(e.target.value, 10)); setPage(0); }}
          rowsPerPageOptions={[10, 20, 50]}
        />
      </TableContainer>
    </Box>
  );
};

export default FormResponsesPage;
