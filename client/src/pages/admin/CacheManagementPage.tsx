import { useState, useEffect } from 'react';
import {
  Box, Typography, Button, Card, CardContent,
  Table, TableHead, TableRow, TableCell, TableBody,
  Alert, CircularProgress, Chip,
} from '@mui/material';
import RefreshIcon from '@mui/icons-material/Refresh';
import DeleteSweepIcon from '@mui/icons-material/DeleteSweep';
import { cacheService } from '@/services/cacheService';
import type { CacheStats } from '@/types';

export default function CacheManagementPage() {
  const [stats, setStats] = useState<CacheStats | null>(null);
  const [loading, setLoading] = useState(true);
  const [message, setMessage] = useState<{ type: 'success' | 'error'; text: string } | null>(null);

  const loadStats = async () => {
    setLoading(true);
    try {
      const data = await cacheService.getStats();
      setStats(data);
    } catch {
      setMessage({ type: 'error', text: 'Failed to load cache stats' });
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => { loadStats(); }, []);

  const handleEvict = async (cacheName: string) => {
    try {
      await cacheService.evictCache(cacheName);
      setMessage({ type: 'success', text: `Cache '${cacheName}' evicted` });
      loadStats();
    } catch {
      setMessage({ type: 'error', text: `Failed to evict cache '${cacheName}'` });
    }
  };

  const handleEvictAll = async () => {
    try {
      await cacheService.evictAll();
      setMessage({ type: 'success', text: 'All caches evicted' });
      loadStats();
    } catch {
      setMessage({ type: 'error', text: 'Failed to evict all caches' });
    }
  };

  if (loading) {
    return (
      <Box sx={{ display: 'flex', justifyContent: 'center', py: 6 }}>
        <CircularProgress />
      </Box>
    );
  }

  return (
    <Box>
      <Box sx={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', mb: 3 }}>
        <Typography variant="h5">Cache Management</Typography>
        <Box>
          <Button startIcon={<RefreshIcon />} onClick={loadStats} sx={{ mr: 1 }}>
            Refresh
          </Button>
          <Button
            variant="contained"
            color="warning"
            startIcon={<DeleteSweepIcon />}
            onClick={handleEvictAll}
          >
            Evict All
          </Button>
        </Box>
      </Box>

      {message && (
        <Alert severity={message.type} onClose={() => setMessage(null)} sx={{ mb: 2 }}>
          {message.text}
        </Alert>
      )}

      {/* Redis Info */}
      <Card sx={{ mb: 3 }}>
        <CardContent>
          <Typography variant="h6" gutterBottom>Redis Info</Typography>
          <Box sx={{ display: 'flex', gap: 3 }}>
            <Box>
              <Typography variant="body2" color="text.secondary">Used Memory</Typography>
              <Typography variant="h6">{stats?.usedMemory ?? 'N/A'}</Typography>
            </Box>
            <Box>
              <Typography variant="body2" color="text.secondary">Peak Memory</Typography>
              <Typography variant="h6">{stats?.peakMemory ?? 'N/A'}</Typography>
            </Box>
            <Box>
              <Typography variant="body2" color="text.secondary">Active Caches</Typography>
              <Typography variant="h6">{stats?.cacheNames?.length ?? 0}</Typography>
            </Box>
          </Box>
        </CardContent>
      </Card>

      {/* Cache Table */}
      <Card>
        <CardContent>
          <Typography variant="h6" gutterBottom>Cache Entries</Typography>
          <Table size="small">
            <TableHead>
              <TableRow>
                <TableCell>Cache Name</TableCell>
                <TableCell align="right">Key Count</TableCell>
                <TableCell align="right">Actions</TableCell>
              </TableRow>
            </TableHead>
            <TableBody>
              {stats?.cacheNames?.map((name) => (
                <TableRow key={name}>
                  <TableCell>
                    <Chip label={name} size="small" variant="outlined" />
                  </TableCell>
                  <TableCell align="right">
                    {stats.keyCounts?.[name] != null
                      ? stats.keyCounts[name] >= 0
                        ? stats.keyCounts[name]
                        : 'error'
                      : '-'}
                  </TableCell>
                  <TableCell align="right">
                    <Button size="small" color="warning" onClick={() => handleEvict(name)}>
                      Evict
                    </Button>
                  </TableCell>
                </TableRow>
              ))}
              {(!stats?.cacheNames || stats.cacheNames.length === 0) && (
                <TableRow>
                  <TableCell colSpan={3} align="center">
                    <Typography variant="body2" color="text.secondary">No caches found</Typography>
                  </TableCell>
                </TableRow>
              )}
            </TableBody>
          </Table>
        </CardContent>
      </Card>
    </Box>
  );
}
