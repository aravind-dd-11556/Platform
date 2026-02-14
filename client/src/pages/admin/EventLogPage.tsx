import { useState, useEffect, Fragment } from 'react';
import {
  Box, Typography, Card, CardContent,
  Table, TableHead, TableRow, TableCell, TableBody,
  Alert, CircularProgress, Chip, TablePagination,
  TextField, MenuItem, Button, IconButton, Collapse,
} from '@mui/material';
import RefreshIcon from '@mui/icons-material/Refresh';
import ExpandMoreIcon from '@mui/icons-material/ExpandMore';
import ExpandLessIcon from '@mui/icons-material/ExpandLess';
import { eventService, type EventQueryParams } from '@/services/eventService';
import type { PlatformEventResponse, PaginationInfo } from '@/types';

const EVENT_TYPES = [
  'ENTITY_CREATED', 'ENTITY_UPDATED', 'ENTITY_DELETED',
  'FIELD_CREATED', 'FIELD_UPDATED', 'FIELD_DELETED',
  'RECORD_CREATED', 'RECORD_UPDATED', 'RECORD_DELETED',
  'USER_REGISTERED', 'USER_LOGIN', 'USER_UPDATED', 'USER_DELETED',
  'ROLE_ASSIGNED', 'ROLE_REVOKED',
  'HEALTH_CHECK', 'CONFIG_UPDATED',
];

const STATUS_COLORS: Record<string, 'success' | 'warning' | 'error' | 'default'> = {
  PUBLISHED: 'success',
  PENDING: 'warning',
  FAILED: 'error',
  DEAD_LETTER: 'error',
};

export default function EventLogPage() {
  const [events, setEvents] = useState<PlatformEventResponse[]>([]);
  const [summary, setSummary] = useState<Record<string, number> | null>(null);
  const [pagination, setPagination] = useState<PaginationInfo | null>(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);
  const [expandedRow, setExpandedRow] = useState<string | null>(null);

  const [page, setPage] = useState(0);
  const [size, setSize] = useState(20);
  const [filterType, setFilterType] = useState('');
  const [filterStatus, setFilterStatus] = useState('');

  const loadEvents = async () => {
    setLoading(true);
    setError(null);
    try {
      const params: EventQueryParams = { page, size, sortBy: 'createdAt', sortDir: 'desc' };
      if (filterType) params.eventType = filterType;
      if (filterStatus) params.eventStatus = filterStatus;

      const response = await eventService.listEvents(params);
      setEvents(response.data || []);
      setPagination(response.metadata?.pagination ?? null);
    } catch {
      setError('Failed to load events');
    } finally {
      setLoading(false);
    }
  };

  const loadSummary = async () => {
    try {
      const data = await eventService.getSummary();
      setSummary(data);
    } catch {
      /* ignore */
    }
  };

  useEffect(() => {
    loadEvents();
    loadSummary();
  }, [page, size, filterType, filterStatus]);

  return (
    <Box>
      <Box sx={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', mb: 3 }}>
        <Typography variant="h5">Event Log</Typography>
        <Button startIcon={<RefreshIcon />} onClick={() => { loadEvents(); loadSummary(); }}>
          Refresh
        </Button>
      </Box>

      {error && <Alert severity="error" sx={{ mb: 2 }}>{error}</Alert>}

      {summary && Object.keys(summary).length > 0 && (
        <Card sx={{ mb: 3 }}>
          <CardContent>
            <Typography variant="h6" gutterBottom>Event Summary</Typography>
            <Box sx={{ display: 'flex', gap: 1, flexWrap: 'wrap' }}>
              {Object.entries(summary).map(([type, count]) => (
                <Chip key={type} label={`${type}: ${count}`} variant="outlined" size="small" />
              ))}
            </Box>
          </CardContent>
        </Card>
      )}

      <Box sx={{ display: 'flex', gap: 2, mb: 2 }}>
        <TextField
          select
          label="Event Type"
          value={filterType}
          onChange={(e) => { setFilterType(e.target.value); setPage(0); }}
          size="small"
          sx={{ minWidth: 200 }}
        >
          <MenuItem value="">All</MenuItem>
          {EVENT_TYPES.map((t) => <MenuItem key={t} value={t}>{t}</MenuItem>)}
        </TextField>
        <TextField
          select
          label="Status"
          value={filterStatus}
          onChange={(e) => { setFilterStatus(e.target.value); setPage(0); }}
          size="small"
          sx={{ minWidth: 150 }}
        >
          <MenuItem value="">All</MenuItem>
          <MenuItem value="PUBLISHED">PUBLISHED</MenuItem>
          <MenuItem value="PENDING">PENDING</MenuItem>
          <MenuItem value="FAILED">FAILED</MenuItem>
          <MenuItem value="DEAD_LETTER">DEAD_LETTER</MenuItem>
        </TextField>
      </Box>

      <Card>
        <CardContent sx={{ p: 0 }}>
          {loading ? (
            <Box sx={{ display: 'flex', justifyContent: 'center', py: 4 }}>
              <CircularProgress />
            </Box>
          ) : (
            <>
              <Table size="small">
                <TableHead>
                  <TableRow>
                    <TableCell sx={{ width: 40 }} />
                    <TableCell>Event Type</TableCell>
                    <TableCell>Status</TableCell>
                    <TableCell>Source</TableCell>
                    <TableCell>Entity ID</TableCell>
                    <TableCell>Record ID</TableCell>
                    <TableCell>Created At</TableCell>
                  </TableRow>
                </TableHead>
                <TableBody>
                  {events.map((event) => (
                    <Fragment key={event.id}>
                      <TableRow hover>
                        <TableCell>
                          <IconButton
                            size="small"
                            onClick={() => setExpandedRow(expandedRow === event.id ? null : event.id)}
                          >
                            {expandedRow === event.id
                              ? <ExpandLessIcon fontSize="small" />
                              : <ExpandMoreIcon fontSize="small" />}
                          </IconButton>
                        </TableCell>
                        <TableCell>{event.eventType}</TableCell>
                        <TableCell>
                          <Chip
                            label={event.eventStatus}
                            size="small"
                            color={STATUS_COLORS[event.eventStatus] ?? 'default'}
                          />
                        </TableCell>
                        <TableCell>{event.source}</TableCell>
                        <TableCell>{event.entityId ?? '-'}</TableCell>
                        <TableCell>{event.recordId ?? '-'}</TableCell>
                        <TableCell>
                          {event.createdAt
                            ? new Date(event.createdAt).toLocaleString()
                            : '-'}
                        </TableCell>
                      </TableRow>
                      <TableRow>
                        <TableCell colSpan={7} sx={{ py: 0, borderBottom: expandedRow === event.id ? undefined : 'none' }}>
                          <Collapse in={expandedRow === event.id}>
                            <Box sx={{ p: 2 }}>
                              <Typography variant="body2" fontWeight="bold" gutterBottom>
                                Payload:
                              </Typography>
                              <Box
                                component="pre"
                                sx={{ fontSize: 12, maxHeight: 200, overflow: 'auto', bgcolor: 'grey.50', p: 1, borderRadius: 1 }}
                              >
                                {JSON.stringify(event.payload, null, 2) || '{}'}
                              </Box>
                              {event.errorMessage && (
                                <>
                                  <Typography variant="body2" fontWeight="bold" color="error" sx={{ mt: 1 }}>
                                    Error:
                                  </Typography>
                                  <Typography variant="body2">{event.errorMessage}</Typography>
                                </>
                              )}
                              <Typography variant="caption" color="text.secondary" sx={{ mt: 1, display: 'block' }}>
                                Correlation ID: {event.correlationId ?? '-'} | User ID: {event.userId ?? '-'} | Retries: {event.retryCount}
                              </Typography>
                            </Box>
                          </Collapse>
                        </TableCell>
                      </TableRow>
                    </Fragment>
                  ))}
                  {events.length === 0 && (
                    <TableRow>
                      <TableCell colSpan={7} align="center">
                        <Typography variant="body2" color="text.secondary" sx={{ py: 3 }}>
                          No events found
                        </Typography>
                      </TableCell>
                    </TableRow>
                  )}
                </TableBody>
              </Table>
              {pagination && (
                <TablePagination
                  component="div"
                  count={pagination.total}
                  page={page}
                  rowsPerPage={size}
                  onPageChange={(_, p) => setPage(p)}
                  onRowsPerPageChange={(e) => {
                    setSize(parseInt(e.target.value, 10));
                    setPage(0);
                  }}
                  rowsPerPageOptions={[10, 20, 50]}
                />
              )}
            </>
          )}
        </CardContent>
      </Card>
    </Box>
  );
}
