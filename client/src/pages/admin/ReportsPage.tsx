import React, { useEffect, useState } from 'react';
import {
  Box, Typography, Button, Table, TableBody, TableCell, TableContainer, TableHead, TableRow,
  Paper, IconButton, Chip, CircularProgress, Alert, Tooltip,
} from '@mui/material';
import { Add, PlayArrow, Download, Edit, Delete } from '@mui/icons-material';
import { reportService } from '../../services/reportService';
import { ReportResponse, ReportExecutionResponse } from '../../types';
import ReportBuilderDialog from './ReportBuilderDialog';
import BarChartWidget from '../../components/charts/BarChartWidget';

const ReportsPage: React.FC = () => {
  const [reports, setReports] = useState<ReportResponse[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);
  const [builderOpen, setBuilderOpen] = useState(false);
  const [editingReport, setEditingReport] = useState<ReportResponse | null>(null);
  const [executionResult, setExecutionResult] = useState<ReportExecutionResponse | null>(null);
  const [executingId, setExecutingId] = useState<number | null>(null);

  const loadReports = async () => {
    try {
      setLoading(true);
      const data = await reportService.list();
      setReports(data);
      setError(null);
    } catch (err) {
      setError((err as { message?: string })?.message || 'Failed to load reports');
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => { loadReports(); }, []);

  const handleExecute = async (id: number) => {
    try {
      setExecutingId(id);
      const result = await reportService.execute(id);
      setExecutionResult(result);
    } catch (err) {
      setError((err as { message?: string })?.message || 'Failed to execute report');
    } finally {
      setExecutingId(null);
    }
  };

  const handleExportCsv = async (id: number) => {
    try {
      await reportService.exportCsv(id);
    } catch (err) {
      setError((err as { message?: string })?.message || 'Failed to export CSV');
    }
  };

  const handleDelete = async (id: number) => {
    if (!window.confirm('Delete this report?')) return;
    try {
      await reportService.delete(id);
      setReports(prev => prev.filter(r => r.id !== id));
    } catch (err) {
      setError((err as { message?: string })?.message || 'Failed to delete');
    }
  };

  const handleEdit = (report: ReportResponse) => {
    setEditingReport(report);
    setBuilderOpen(true);
  };

  const handleBuilderClose = (saved?: boolean) => {
    setBuilderOpen(false);
    setEditingReport(null);
    if (saved) loadReports();
  };

  if (loading) return <Box sx={{ p: 3, textAlign: 'center' }}><CircularProgress /></Box>;

  return (
    <Box sx={{ p: 3 }}>
      <Box sx={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', mb: 3 }}>
        <Typography variant="h5">Reports</Typography>
        <Button variant="contained" startIcon={<Add />} onClick={() => { setEditingReport(null); setBuilderOpen(true); }}>
          New Report
        </Button>
      </Box>

      {error && <Alert severity="error" sx={{ mb: 2 }} onClose={() => setError(null)}>{error}</Alert>}

      {reports.length === 0 ? (
        <Box sx={{ textAlign: 'center', py: 8 }}>
          <Typography color="text.secondary">No reports yet. Create one to get started.</Typography>
        </Box>
      ) : (
        <TableContainer component={Paper} variant="outlined">
          <Table>
            <TableHead>
              <TableRow>
                <TableCell>Name</TableCell>
                <TableCell>Type</TableCell>
                <TableCell>Metric</TableCell>
                <TableCell>Created</TableCell>
                <TableCell align="right">Actions</TableCell>
              </TableRow>
            </TableHead>
            <TableBody>
              {reports.map(r => (
                <TableRow key={r.id} hover>
                  <TableCell>
                    <Typography variant="body2" fontWeight={500}>{r.name}</Typography>
                    {r.description && (
                      <Typography variant="caption" color="text.secondary">{r.description}</Typography>
                    )}
                  </TableCell>
                  <TableCell>
                    <Chip label={r.reportType} size="small" variant="outlined"
                      color={r.reportType === 'AGGREGATE' ? 'primary' : 'default'} />
                  </TableCell>
                  <TableCell>
                    {r.metricFunction || 'COUNT'}
                    {r.metricField ? ` (${r.metricField})` : ''}
                  </TableCell>
                  <TableCell>
                    <Typography variant="caption">{new Date(r.createdAt).toLocaleDateString()}</Typography>
                  </TableCell>
                  <TableCell align="right">
                    <Tooltip title="Run">
                      <IconButton size="small" color="primary" onClick={() => handleExecute(r.id)}
                        disabled={executingId === r.id}>
                        {executingId === r.id ? <CircularProgress size={18} /> : <PlayArrow fontSize="small" />}
                      </IconButton>
                    </Tooltip>
                    <Tooltip title="Export CSV">
                      <IconButton size="small" onClick={() => handleExportCsv(r.id)}>
                        <Download fontSize="small" />
                      </IconButton>
                    </Tooltip>
                    <Tooltip title="Edit">
                      <IconButton size="small" onClick={() => handleEdit(r)}>
                        <Edit fontSize="small" />
                      </IconButton>
                    </Tooltip>
                    <Tooltip title="Delete">
                      <IconButton size="small" color="error" onClick={() => handleDelete(r.id)}>
                        <Delete fontSize="small" />
                      </IconButton>
                    </Tooltip>
                  </TableCell>
                </TableRow>
              ))}
            </TableBody>
          </Table>
        </TableContainer>
      )}

      {executionResult && (
        <Paper sx={{ mt: 3, p: 2 }}>
          <Box sx={{ display: 'flex', justifyContent: 'space-between', mb: 2 }}>
            <Typography variant="h6">Results</Typography>
            <Button size="small" onClick={() => setExecutionResult(null)}>Close</Button>
          </Box>
          {executionResult.reportType === 'AGGREGATE' && executionResult.aggregation && (
            <Box>
              <BarChartWidget
                title={`${executionResult.aggregation.metric}${executionResult.aggregation.metricField ? ` of ${executionResult.aggregation.metricField}` : ''}`}
                labels={executionResult.aggregation.results.map(r => r.groupValue || '(all)')}
                values={executionResult.aggregation.results.map(r => r.value || 0)}
              />
              <Typography variant="body2" sx={{ mt: 1 }}>Total: {executionResult.aggregation.total}</Typography>
            </Box>
          )}
          {executionResult.reportType === 'TABULAR' && executionResult.data && (
            <Box sx={{ maxHeight: 400, overflow: 'auto' }}>
              {executionResult.data.length === 0 ? (
                <Typography color="text.secondary">No results</Typography>
              ) : (
                <Table size="small">
                  <TableHead>
                    <TableRow>
                      {Object.keys(executionResult.data[0]).map(col => (
                        <TableCell key={col}>{col}</TableCell>
                      ))}
                    </TableRow>
                  </TableHead>
                  <TableBody>
                    {executionResult.data.map((row, i) => (
                      <TableRow key={i}>
                        {Object.values(row).map((val, j) => (
                          <TableCell key={j}>{val != null ? String(val) : ''}</TableCell>
                        ))}
                      </TableRow>
                    ))}
                  </TableBody>
                </Table>
              )}
              {executionResult.total != null && (
                <Typography variant="caption" sx={{ mt: 1, display: 'block' }}>
                  Showing {executionResult.data.length} of {executionResult.total} records
                </Typography>
              )}
            </Box>
          )}
        </Paper>
      )}

      <ReportBuilderDialog
        open={builderOpen}
        onClose={handleBuilderClose}
        editingReport={editingReport}
      />
    </Box>
  );
};

export default ReportsPage;
