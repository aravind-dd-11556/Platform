import { useEffect, useState, useCallback } from 'react';
import {
  Dialog,
  DialogTitle,
  DialogContent,
  DialogActions,
  Button,
  TextField,
  MenuItem,
  List,
  ListItem,
  ListItemText,
  ListItemSecondaryAction,
  IconButton,
  Typography,
  Box,
  CircularProgress,
  Alert,
  Divider,
  Chip,
} from '@mui/material';
import { Delete as DeleteIcon, PersonAdd as PersonAddIcon } from '@mui/icons-material';
import { recordSharingService } from '@/services/recordSharingService';
import type { RecordShare } from '@/types';

interface Props {
  open: boolean;
  entityId: number;
  recordId: number;
  onClose: () => void;
}

export default function RecordShareDialog({ open, entityId, recordId, onClose }: Props) {
  const [shares, setShares] = useState<RecordShare[]>([]);
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState('');
  const [shareType, setShareType] = useState<'user' | 'role'>('user');
  const [shareId, setShareId] = useState('');
  const [accessType, setAccessType] = useState('ALLOW');
  const [adding, setAdding] = useState(false);

  const loadShares = useCallback(async () => {
    if (!open) return;
    setLoading(true);
    setError('');
    try {
      const data = await recordSharingService.getShares(entityId, recordId);
      setShares(data);
    } catch {
      setError('Failed to load shares');
    } finally {
      setLoading(false);
    }
  }, [open, entityId, recordId]);

  useEffect(() => {
    loadShares();
  }, [loadShares]);

  const handleAdd = async () => {
    if (!shareId.trim()) return;
    setAdding(true);
    setError('');
    try {
      const request =
        shareType === 'user'
          ? { userId: Number(shareId), accessType }
          : { roleId: Number(shareId), accessType };
      await recordSharingService.shareRecord(entityId, recordId, request);
      setShareId('');
      await loadShares();
    } catch {
      setError('Failed to share record');
    } finally {
      setAdding(false);
    }
  };

  const handleRemove = async (shareIdToRemove: number) => {
    try {
      await recordSharingService.unshareRecord(entityId, recordId, shareIdToRemove);
      setShares((prev) => prev.filter((s) => s.id !== shareIdToRemove));
    } catch {
      setError('Failed to remove share');
    }
  };

  return (
    <Dialog open={open} onClose={onClose} maxWidth="sm" fullWidth>
      <DialogTitle>Share Record</DialogTitle>
      <DialogContent>
        {error && <Alert severity="error" sx={{ mb: 2 }}>{error}</Alert>}

        <Typography variant="subtitle2" sx={{ mb: 1 }}>
          Add Access
        </Typography>
        <Box sx={{ display: 'flex', gap: 1, mb: 2, alignItems: 'flex-start' }}>
          <TextField
            select
            size="small"
            value={shareType}
            onChange={(e) => setShareType(e.target.value as 'user' | 'role')}
            sx={{ minWidth: 100 }}
          >
            <MenuItem value="user">User ID</MenuItem>
            <MenuItem value="role">Role ID</MenuItem>
          </TextField>
          <TextField
            size="small"
            placeholder={shareType === 'user' ? 'User ID' : 'Role ID'}
            value={shareId}
            onChange={(e) => setShareId(e.target.value)}
            type="number"
            sx={{ flex: 1 }}
          />
          <TextField
            select
            size="small"
            value={accessType}
            onChange={(e) => setAccessType(e.target.value)}
            sx={{ minWidth: 100 }}
          >
            <MenuItem value="ALLOW">Allow</MenuItem>
            <MenuItem value="DENY">Deny</MenuItem>
          </TextField>
          <Button
            variant="contained"
            size="small"
            startIcon={adding ? <CircularProgress size={14} /> : <PersonAddIcon />}
            onClick={handleAdd}
            disabled={adding || !shareId.trim()}
          >
            Add
          </Button>
        </Box>

        <Divider sx={{ mb: 2 }} />

        <Typography variant="subtitle2" sx={{ mb: 1 }}>
          Current Shares
        </Typography>

        {loading ? (
          <Box sx={{ display: 'flex', justifyContent: 'center', py: 2 }}>
            <CircularProgress size={24} />
          </Box>
        ) : shares.length === 0 ? (
          <Typography variant="body2" color="text.secondary" sx={{ py: 1 }}>
            No shares configured. Only the owner and admins can access this record.
          </Typography>
        ) : (
          <List dense>
            {shares.map((share) => (
              <ListItem key={share.id}>
                <ListItemText
                  primary={
                    <Box sx={{ display: 'flex', alignItems: 'center', gap: 1 }}>
                      <Typography variant="body2">
                        {share.userId
                          ? `User: ${share.username || share.userId}`
                          : `Role: ${share.roleName || share.roleId}`}
                      </Typography>
                      <Chip
                        label={share.accessType}
                        size="small"
                        color={share.accessType === 'ALLOW' ? 'success' : 'error'}
                      />
                    </Box>
                  }
                  secondary={share.createdAt ? `Shared at ${share.createdAt}` : undefined}
                />
                <ListItemSecondaryAction>
                  <IconButton edge="end" size="small" onClick={() => handleRemove(share.id)}>
                    <DeleteIcon fontSize="small" />
                  </IconButton>
                </ListItemSecondaryAction>
              </ListItem>
            ))}
          </List>
        )}
      </DialogContent>
      <DialogActions>
        <Button onClick={onClose}>Close</Button>
      </DialogActions>
    </Dialog>
  );
}
