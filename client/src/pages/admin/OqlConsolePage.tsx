import { useState } from 'react';
import {
  Box, Typography, TextField, Button, Paper, Chip, Table,
  TableHead, TableRow, TableCell, TableBody, TableContainer,
  CircularProgress, Tabs, Tab,
} from '@mui/material';
import PlayArrowIcon from '@mui/icons-material/PlayArrow';
import CheckCircleIcon from '@mui/icons-material/CheckCircle';
import InfoIcon from '@mui/icons-material/Info';
import { oqlService, type OqlQueryResponse, type OqlExplainResult } from '@/services/oqlService';

const EXAMPLE_QUERIES = [
  "SELECT * FROM Customer LIMIT 10",
  "SELECT name, email FROM Contact WHERE status = 'Active' ORDER BY name ASC",
  "SELECT * FROM Lead WHERE source = 'Web' AND status != 'Closed' LIMIT 20",
  "SELECT * FROM Account WHERE industry LIKE 'Tech' ORDER BY name DESC LIMIT 5",
];

export default function OqlConsolePage() {
  const [query, setQuery] = useState('');
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [tab, setTab] = useState(0); // 0=results, 1=explain
  const [queryResult, setQueryResult] = useState<OqlQueryResponse | null>(null);
  const [explainResult, setExplainResult] = useState<OqlExplainResult | null>(null);
  const [validationMsg, setValidationMsg] = useState<string | null>(null);

  const handleExecute = async () => {
    if (!query.trim()) return;
    setLoading(true);
    setError(null);
    setQueryResult(null);
    setExplainResult(null);
    setValidationMsg(null);
    setTab(0);
    try {
      const result = await oqlService.executeQuery(query);
      setQueryResult(result);
    } catch (err) {
      setError((err as { message?: string })?.message || 'Query execution failed');
    } finally {
      setLoading(false);
    }
  };

  const handleValidate = async () => {
    if (!query.trim()) return;
    setLoading(true);
    setError(null);
    setValidationMsg(null);
    try {
      const result = await oqlService.validateQuery(query);
      if (result.valid) {
        setValidationMsg('Query is valid.');
      } else {
        setError(result.errors.join('; '));
      }
    } catch (err) {
      setError((err as { message?: string })?.message || 'Validation failed');
    } finally {
      setLoading(false);
    }
  };

  const handleExplain = async () => {
    if (!query.trim()) return;
    setLoading(true);
    setError(null);
    setExplainResult(null);
    setQueryResult(null);
    setValidationMsg(null);
    setTab(1);
    try {
      const result = await oqlService.explainQuery(query);
      setExplainResult(result);
    } catch (err) {
      setError((err as { message?: string })?.message || 'Explain failed');
    } finally {
      setLoading(false);
    }
  };

  // Derive columns from first result row
  const columns = queryResult?.data && queryResult.data.length > 0
    ? Object.keys(queryResult.data[0])
    : [];

  return (
    <Box>
      <Typography variant="h5" sx={{ mb: 2 }}>OQL Console</Typography>
      <Typography variant="body2" color="text.secondary" sx={{ mb: 2 }}>
        Object Query Language — use SQL-like syntax to query your entities.
      </Typography>

      {/* Example Queries */}
      <Box sx={{ display: 'flex', flexWrap: 'wrap', gap: 1, mb: 2 }}>
        {EXAMPLE_QUERIES.map((eq, i) => (
          <Chip key={i} label={eq} size="small" variant="outlined" clickable
            onClick={() => setQuery(eq)} sx={{ fontFamily: 'monospace', fontSize: 11 }} />
        ))}
      </Box>

      {/* Query Input */}
      <Paper variant="outlined" sx={{ p: 2, mb: 2 }}>
        <TextField
          value={query} onChange={(e) => setQuery(e.target.value)}
          multiline fullWidth minRows={3} maxRows={8}
          placeholder="SELECT * FROM EntityName WHERE field = 'value' ORDER BY field ASC LIMIT 20"
          InputProps={{ sx: { fontFamily: 'monospace', fontSize: 13 } }}
        />
        <Box sx={{ display: 'flex', gap: 1, mt: 1.5 }}>
          <Button variant="contained" size="small" startIcon={<PlayArrowIcon />}
            onClick={handleExecute} disabled={loading || !query.trim()}>
            Run
          </Button>
          <Button variant="outlined" size="small" startIcon={<CheckCircleIcon />}
            onClick={handleValidate} disabled={loading || !query.trim()}>
            Validate
          </Button>
          <Button variant="outlined" size="small" startIcon={<InfoIcon />}
            onClick={handleExplain} disabled={loading || !query.trim()}>
            Explain
          </Button>
        </Box>
      </Paper>

      {/* Status Messages */}
      {loading && (
        <Box sx={{ display: 'flex', justifyContent: 'center', py: 3 }}>
          <CircularProgress size={28} />
        </Box>
      )}
      {error && (
        <Typography color="error" variant="body2" sx={{ mb: 2, fontFamily: 'monospace' }}>
          {error}
        </Typography>
      )}
      {validationMsg && (
        <Typography color="success.main" variant="body2" sx={{ mb: 2 }}>
          {validationMsg}
        </Typography>
      )}

      {/* Results / Explain Tabs */}
      {(queryResult || explainResult) && (
        <Paper variant="outlined">
          <Tabs value={tab} onChange={(_, v) => setTab(v)} sx={{ borderBottom: 1, borderColor: 'divider' }}>
            <Tab label="Results" />
            <Tab label="Explain" />
          </Tabs>

          {tab === 0 && queryResult && (
            <Box>
              <Box sx={{ px: 2, py: 1, display: 'flex', gap: 2 }}>
                <Typography variant="body2">
                  Entity: <strong>{queryResult.entityName}</strong> (ID: {queryResult.entityId})
                </Typography>
                <Typography variant="body2">
                  Rows: <strong>{queryResult.data.length}</strong> of {queryResult.total}
                </Typography>
                <Typography variant="body2">
                  Page: {queryResult.page} | Size: {queryResult.pageSize}
                  {queryResult.hasMore && ' | More available'}
                </Typography>
              </Box>
              <TableContainer sx={{ maxHeight: 500 }}>
                <Table size="small" stickyHeader>
                  <TableHead>
                    <TableRow>
                      {columns.map((col) => (
                        <TableCell key={col} sx={{ fontWeight: 'bold', fontSize: 12 }}>{col}</TableCell>
                      ))}
                    </TableRow>
                  </TableHead>
                  <TableBody>
                    {queryResult.data.map((row, ri) => (
                      <TableRow key={ri} hover>
                        {columns.map((col) => (
                          <TableCell key={col} sx={{ fontSize: 12 }}>
                            {row[col] != null ? String(row[col]) : ''}
                          </TableCell>
                        ))}
                      </TableRow>
                    ))}
                    {queryResult.data.length === 0 && (
                      <TableRow>
                        <TableCell colSpan={columns.length || 1} align="center">
                          <Typography variant="body2" color="text.secondary">No results</Typography>
                        </TableCell>
                      </TableRow>
                    )}
                  </TableBody>
                </Table>
              </TableContainer>
            </Box>
          )}

          {tab === 1 && explainResult && (
            <Box sx={{ p: 2 }}>
              <Typography variant="subtitle2" sx={{ mb: 1 }}>Query Execution Plan</Typography>
              <pre style={{ margin: 0, fontSize: 12, whiteSpace: 'pre-wrap', fontFamily: 'monospace' }}>
                {JSON.stringify(explainResult, null, 2)}
              </pre>
            </Box>
          )}
        </Paper>
      )}
    </Box>
  );
}
