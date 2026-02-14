import React, { useEffect, useState, useRef } from 'react';
import {
  Box, Typography, Button, Paper, CircularProgress, Alert, IconButton,
  Table, TableBody, TableCell, TableContainer, TableHead, TableRow,
  TextField, Chip, Dialog, DialogTitle, DialogContent, DialogActions,
  Tooltip, InputAdornment,
} from '@mui/material';
import {
  CloudUpload, Download, Delete, History, Search,
  Description, UploadFile,
} from '@mui/icons-material';
import { documentService } from '../../services/documentService';
import { DocumentUploadResponse } from '../../types';

const DocumentListPage: React.FC = () => {
  const [documents, setDocuments] = useState<DocumentUploadResponse[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);
  const [searchQuery, setSearchQuery] = useState('');
  const [versionDialog, setVersionDialog] = useState<{ open: boolean; docId: number | null; versions: DocumentUploadResponse[] }>({ open: false, docId: null, versions: [] });
  const [uploadDocId, setUploadDocId] = useState<number | null>(null);
  const fileInputRef = useRef<HTMLInputElement>(null);
  const versionInputRef = useRef<HTMLInputElement>(null);

  const loadDocuments = async () => {
    try {
      setLoading(true);
      const data = searchQuery
        ? await documentService.search(searchQuery)
        : await documentService.list();
      setDocuments(data);
      setError(null);
    } catch (err) {
      setError((err as { message?: string })?.message || 'Failed to load documents');
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => { loadDocuments(); }, []);

  const handleSearch = () => { loadDocuments(); };

  const handleUpload = async (e: React.ChangeEvent<HTMLInputElement>) => {
    const file = e.target.files?.[0];
    if (!file) return;
    try {
      await documentService.upload(file);
      loadDocuments();
    } catch (err) {
      setError((err as { message?: string })?.message || 'Upload failed');
    }
    e.target.value = '';
  };

  const handleVersionUpload = async (e: React.ChangeEvent<HTMLInputElement>) => {
    const file = e.target.files?.[0];
    if (!file || !uploadDocId) return;
    try {
      await documentService.uploadVersion(uploadDocId, file);
      setUploadDocId(null);
      loadDocuments();
    } catch (err) {
      setError((err as { message?: string })?.message || 'Version upload failed');
    }
    e.target.value = '';
  };

  const handleDownload = async (id: number) => {
    try {
      await documentService.download(id);
    } catch (err) {
      setError((err as { message?: string })?.message || 'Download failed');
    }
  };

  const handleDelete = async (id: number) => {
    if (!window.confirm('Delete this document?')) return;
    try {
      await documentService.delete(id);
      loadDocuments();
    } catch (err) {
      setError((err as { message?: string })?.message || 'Delete failed');
    }
  };

  const handleShowVersions = async (id: number) => {
    try {
      const versions = await documentService.getVersions(id);
      setVersionDialog({ open: true, docId: id, versions });
    } catch (err) {
      setError((err as { message?: string })?.message || 'Failed to load versions');
    }
  };

  const formatSize = (bytes: number): string => {
    if (bytes < 1024) return bytes + ' B';
    if (bytes < 1024 * 1024) return (bytes / 1024).toFixed(1) + ' KB';
    return (bytes / (1024 * 1024)).toFixed(1) + ' MB';
  };

  return (
    <Box sx={{ p: 3 }}>
      <Box sx={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', mb: 3 }}>
        <Typography variant="h5">Documents</Typography>
        <Button variant="contained" startIcon={<CloudUpload />} onClick={() => fileInputRef.current?.click()}>
          Upload
        </Button>
        <input ref={fileInputRef} type="file" hidden onChange={handleUpload} />
        <input ref={versionInputRef} type="file" hidden onChange={handleVersionUpload} />
      </Box>

      {error && <Alert severity="error" sx={{ mb: 2 }} onClose={() => setError(null)}>{error}</Alert>}

      <Box sx={{ mb: 2 }}>
        <TextField
          size="small"
          placeholder="Search documents..."
          value={searchQuery}
          onChange={e => setSearchQuery(e.target.value)}
          onKeyDown={e => e.key === 'Enter' && handleSearch()}
          InputProps={{
            endAdornment: (
              <InputAdornment position="end">
                <IconButton size="small" onClick={handleSearch}><Search /></IconButton>
              </InputAdornment>
            ),
          }}
          sx={{ width: 350 }}
        />
      </Box>

      {loading ? (
        <Box sx={{ textAlign: 'center', py: 4 }}><CircularProgress /></Box>
      ) : (
        <TableContainer component={Paper}>
          <Table size="small">
            <TableHead>
              <TableRow>
                <TableCell>Name</TableCell>
                <TableCell>Size</TableCell>
                <TableCell>Type</TableCell>
                <TableCell>Version</TableCell>
                <TableCell>Folder</TableCell>
                <TableCell>Uploaded</TableCell>
                <TableCell align="right">Actions</TableCell>
              </TableRow>
            </TableHead>
            <TableBody>
              {documents.length === 0 ? (
                <TableRow>
                  <TableCell colSpan={7} sx={{ textAlign: 'center', py: 4 }}>
                    <Description sx={{ fontSize: 48, color: 'text.disabled', mb: 1 }} />
                    <Typography color="text.secondary">No documents yet. Click Upload to add one.</Typography>
                  </TableCell>
                </TableRow>
              ) : (
                documents.map(doc => (
                  <TableRow key={doc.id} hover>
                    <TableCell>
                      <Box sx={{ display: 'flex', alignItems: 'center', gap: 1 }}>
                        <Description fontSize="small" color="action" />
                        <Box>
                          <Typography variant="body2" fontWeight={500}>{doc.fileName}</Typography>
                          {doc.description && (
                            <Typography variant="caption" color="text.secondary">{doc.description}</Typography>
                          )}
                        </Box>
                      </Box>
                    </TableCell>
                    <TableCell>{formatSize(doc.fileSize)}</TableCell>
                    <TableCell>
                      <Chip label={doc.mimeType?.split('/')[1] || 'file'} size="small" variant="outlined" />
                    </TableCell>
                    <TableCell>v{doc.versionNumber}</TableCell>
                    <TableCell>{doc.folderPath || '-'}</TableCell>
                    <TableCell>
                      <Typography variant="caption">
                        {doc.createdAt ? new Date(doc.createdAt).toLocaleDateString() : '-'}
                      </Typography>
                    </TableCell>
                    <TableCell align="right">
                      <Tooltip title="Download">
                        <IconButton size="small" onClick={() => handleDownload(doc.id)}><Download /></IconButton>
                      </Tooltip>
                      <Tooltip title="Upload New Version">
                        <IconButton size="small" onClick={() => { setUploadDocId(doc.id); versionInputRef.current?.click(); }}>
                          <UploadFile />
                        </IconButton>
                      </Tooltip>
                      <Tooltip title="Version History">
                        <IconButton size="small" onClick={() => handleShowVersions(doc.id)}><History /></IconButton>
                      </Tooltip>
                      <Tooltip title="Delete">
                        <IconButton size="small" color="error" onClick={() => handleDelete(doc.id)}><Delete /></IconButton>
                      </Tooltip>
                    </TableCell>
                  </TableRow>
                ))
              )}
            </TableBody>
          </Table>
        </TableContainer>
      )}

      {/* Version History Dialog */}
      <Dialog open={versionDialog.open} onClose={() => setVersionDialog({ open: false, docId: null, versions: [] })} maxWidth="sm" fullWidth>
        <DialogTitle>Version History</DialogTitle>
        <DialogContent>
          {versionDialog.versions.map(v => (
            <Box key={v.id} sx={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', py: 1, borderBottom: '1px solid', borderColor: 'divider' }}>
              <Box>
                <Typography variant="body2" fontWeight={v.isLatest ? 600 : 400}>
                  v{v.versionNumber} {v.isLatest && <Chip label="Latest" size="small" color="primary" sx={{ ml: 1 }} />}
                </Typography>
                <Typography variant="caption" color="text.secondary">
                  {v.fileName} — {formatSize(v.fileSize)} — {new Date(v.createdAt).toLocaleString()}
                </Typography>
              </Box>
              <IconButton size="small" onClick={() => handleDownload(v.id)}><Download /></IconButton>
            </Box>
          ))}
        </DialogContent>
        <DialogActions>
          <Button onClick={() => setVersionDialog({ open: false, docId: null, versions: [] })}>Close</Button>
        </DialogActions>
      </Dialog>
    </Box>
  );
};

export default DocumentListPage;
