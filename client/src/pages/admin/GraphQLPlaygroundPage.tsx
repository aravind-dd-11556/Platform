import { useState, useEffect } from 'react';
import {
  Box, Typography, TextField, Button, Paper, Divider,
  Accordion, AccordionSummary, AccordionDetails, IconButton,
  Tooltip, CircularProgress,
} from '@mui/material';
import PlayArrowIcon from '@mui/icons-material/PlayArrow';
import ExpandMoreIcon from '@mui/icons-material/ExpandMore';
import RefreshIcon from '@mui/icons-material/Refresh';
import ContentCopyIcon from '@mui/icons-material/ContentCopy';
import { graphqlService } from '@/services/graphqlService';

const DEFAULT_QUERY = `{
  __schema {
    queryType { name }
    types {
      name
      fields { name }
    }
  }
}`;

export default function GraphQLPlaygroundPage() {
  const [query, setQuery] = useState(DEFAULT_QUERY);
  const [variables, setVariables] = useState('');
  const [result, setResult] = useState<string | null>(null);
  const [schema, setSchema] = useState<string | null>(null);
  const [loading, setLoading] = useState(false);
  const [schemaLoading, setSchemaLoading] = useState(false);
  const [error, setError] = useState<string | null>(null);

  const loadSchema = async () => {
    setSchemaLoading(true);
    try {
      const sdl = await graphqlService.getSchema();
      setSchema(sdl);
    } catch {
      setSchema('Failed to load schema');
    } finally {
      setSchemaLoading(false);
    }
  };

  useEffect(() => { loadSchema(); }, []);

  const handleExecute = async () => {
    setLoading(true);
    setError(null);
    setResult(null);
    try {
      let vars: Record<string, unknown> | undefined;
      if (variables.trim()) {
        try {
          vars = JSON.parse(variables);
        } catch {
          setError('Invalid JSON in variables');
          setLoading(false);
          return;
        }
      }
      const response = await graphqlService.executeQuery(query, vars);
      setResult(JSON.stringify(response, null, 2));
    } catch (err) {
      const msg = (err as { message?: string })?.message || 'Query execution failed';
      setError(msg);
    } finally {
      setLoading(false);
    }
  };

  const handleRefreshSchema = async () => {
    setSchemaLoading(true);
    try {
      await graphqlService.refreshSchema();
      await loadSchema();
    } catch {
      setSchema('Failed to refresh schema');
    } finally {
      setSchemaLoading(false);
    }
  };

  const handleCopy = () => {
    if (result) navigator.clipboard.writeText(result);
  };

  return (
    <Box>
      <Typography variant="h5" sx={{ mb: 3 }}>GraphQL Playground</Typography>

      <Box sx={{ display: 'flex', gap: 2, height: 'calc(100vh - 200px)' }}>
        {/* Left: Query Editor */}
        <Box sx={{ flex: 1, display: 'flex', flexDirection: 'column' }}>
          <Paper variant="outlined" sx={{ flex: 1, display: 'flex', flexDirection: 'column', p: 2 }}>
            <Box sx={{ display: 'flex', alignItems: 'center', mb: 1 }}>
              <Typography variant="subtitle2" sx={{ flexGrow: 1 }}>Query</Typography>
              <Button
                variant="contained" size="small" startIcon={<PlayArrowIcon />}
                onClick={handleExecute} disabled={loading || !query.trim()}
              >
                {loading ? 'Running...' : 'Run'}
              </Button>
            </Box>
            <TextField
              value={query} onChange={(e) => setQuery(e.target.value)}
              multiline fullWidth
              InputProps={{ sx: { fontFamily: 'monospace', fontSize: 13 } }}
              sx={{ flex: 1, '& .MuiInputBase-root': { height: '100%', alignItems: 'flex-start' } }}
            />

            <Accordion sx={{ mt: 1 }}>
              <AccordionSummary expandIcon={<ExpandMoreIcon />}>
                <Typography variant="body2">Variables (JSON)</Typography>
              </AccordionSummary>
              <AccordionDetails sx={{ p: 0 }}>
                <TextField
                  value={variables} onChange={(e) => setVariables(e.target.value)}
                  multiline fullWidth minRows={3} placeholder='{ "key": "value" }'
                  InputProps={{ sx: { fontFamily: 'monospace', fontSize: 13 } }}
                />
              </AccordionDetails>
            </Accordion>
          </Paper>
        </Box>

        {/* Right: Results */}
        <Box sx={{ flex: 1, display: 'flex', flexDirection: 'column' }}>
          <Paper variant="outlined" sx={{ flex: 1, display: 'flex', flexDirection: 'column', p: 2, overflow: 'hidden' }}>
            <Box sx={{ display: 'flex', alignItems: 'center', mb: 1 }}>
              <Typography variant="subtitle2" sx={{ flexGrow: 1 }}>Response</Typography>
              {result && (
                <Tooltip title="Copy">
                  <IconButton size="small" onClick={handleCopy}><ContentCopyIcon fontSize="small" /></IconButton>
                </Tooltip>
              )}
            </Box>
            {loading && (
              <Box sx={{ display: 'flex', justifyContent: 'center', alignItems: 'center', flex: 1 }}>
                <CircularProgress size={32} />
              </Box>
            )}
            {error && (
              <Typography color="error" variant="body2" sx={{ fontFamily: 'monospace', whiteSpace: 'pre-wrap' }}>
                {error}
              </Typography>
            )}
            {result && (
              <Box sx={{ flex: 1, overflow: 'auto' }}>
                <pre style={{ margin: 0, fontSize: 13, whiteSpace: 'pre-wrap', wordBreak: 'break-word' }}>
                  {result}
                </pre>
              </Box>
            )}
            {!loading && !error && !result && (
              <Typography color="text.secondary" variant="body2" sx={{ mt: 2 }}>
                Click "Run" to execute your GraphQL query.
              </Typography>
            )}
          </Paper>
        </Box>
      </Box>

      {/* Schema Section */}
      <Divider sx={{ my: 3 }} />
      <Box sx={{ display: 'flex', alignItems: 'center', mb: 1 }}>
        <Typography variant="h6" sx={{ flexGrow: 1 }}>Schema (SDL)</Typography>
        <Button size="small" startIcon={<RefreshIcon />} onClick={handleRefreshSchema} disabled={schemaLoading}>
          Refresh Schema
        </Button>
      </Box>
      <Paper variant="outlined" sx={{ p: 2, maxHeight: 400, overflow: 'auto' }}>
        {schemaLoading ? (
          <CircularProgress size={24} />
        ) : (
          <pre style={{ margin: 0, fontSize: 12, whiteSpace: 'pre-wrap' }}>
            {schema || 'No schema loaded'}
          </pre>
        )}
      </Paper>
    </Box>
  );
}
