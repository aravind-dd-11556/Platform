import { useState, useRef } from 'react';
import {
  Dialog,
  DialogTitle,
  DialogContent,
  DialogActions,
  Button,
  Typography,
  Box,
  LinearProgress,
  Alert,
  Table,
  TableBody,
  TableCell,
  TableContainer,
  TableHead,
  TableRow,
  Paper,
} from '@mui/material';
import { Upload as UploadIcon, Download as DownloadIcon } from '@mui/icons-material';
import { csvService, ImportJobStatus } from '@/services/csvService';

interface ImportDialogProps {
  open: boolean;
  entityId: number;
  onClose: () => void;
  onComplete: () => void;
}

export default function ImportDialog({ open, entityId, onClose, onComplete }: ImportDialogProps) {
  const [file, setFile] = useState<File | null>(null);
  const [uploading, setUploading] = useState(false);
  const [jobStatus, setJobStatus] = useState<ImportJobStatus | null>(null);
  const [error, setError] = useState('');
  const fileRef = useRef<HTMLInputElement>(null);

  const handleFileSelect = (e: React.ChangeEvent<HTMLInputElement>) => {
    const selected = e.target.files?.[0];
    if (selected) {
      if (!selected.name.endsWith('.csv')) {
        setError('Please select a CSV file');
        return;
      }
      setFile(selected);
      setError('');
      setJobStatus(null);
    }
  };

  const handleImport = async () => {
    if (!file) return;
    setUploading(true);
    setError('');
    try {
      const result = await csvService.importCsv(entityId, file);
      // Poll for status
      const status = await csvService.getImportStatus(entityId, result.jobId);
      setJobStatus(status);
      if (status.status === 'COMPLETED' && status.errorRows === 0) {
        onComplete();
      }
    } catch (err) {
      setError((err as { message?: string })?.message || 'Import failed');
    } finally {
      setUploading(false);
    }
  };

  const handleDownloadTemplate = async () => {
    try {
      await csvService.downloadTemplate(entityId);
    } catch {
      setError('Failed to download template');
    }
  };

  const handleClose = () => {
    setFile(null);
    setJobStatus(null);
    setError('');
    onClose();
  };

  return (
    <Dialog open={open} onClose={handleClose} maxWidth="md" fullWidth>
      <DialogTitle>Import Records from CSV</DialogTitle>
      <DialogContent>
        <Box sx={{ mb: 2 }}>
          <Button
            variant="outlined"
            size="small"
            startIcon={<DownloadIcon />}
            onClick={handleDownloadTemplate}
          >
            Download Template
          </Button>
        </Box>

        <Box
          sx={{
            border: '2px dashed',
            borderColor: 'divider',
            borderRadius: 1,
            p: 3,
            textAlign: 'center',
            cursor: 'pointer',
            '&:hover': { borderColor: 'primary.main' },
          }}
          onClick={() => fileRef.current?.click()}
        >
          <input
            ref={fileRef}
            type="file"
            accept=".csv"
            hidden
            onChange={handleFileSelect}
          />
          <UploadIcon sx={{ fontSize: 40, color: 'text.secondary', mb: 1 }} />
          <Typography variant="body1">
            {file ? file.name : 'Click to select a CSV file'}
          </Typography>
          {file && (
            <Typography variant="body2" color="text.secondary">
              {(file.size / 1024).toFixed(1)} KB
            </Typography>
          )}
        </Box>

        {uploading && (
          <Box sx={{ mt: 2 }}>
            <LinearProgress />
            <Typography variant="body2" sx={{ mt: 1 }}>Processing...</Typography>
          </Box>
        )}

        {error && (
          <Alert severity="error" sx={{ mt: 2 }}>{error}</Alert>
        )}

        {jobStatus && (
          <Box sx={{ mt: 2 }}>
            <Alert severity={jobStatus.errorRows > 0 ? 'warning' : 'success'} sx={{ mb: 1 }}>
              Import {jobStatus.status.toLowerCase()}: {jobStatus.successRows} of {jobStatus.totalRows} records imported successfully
              {jobStatus.errorRows > 0 && `, ${jobStatus.errorRows} failed`}
            </Alert>

            {jobStatus.errorDetails && jobStatus.errorDetails.length > 0 && (
              <TableContainer component={Paper} variant="outlined" sx={{ maxHeight: 200 }}>
                <Table size="small" stickyHeader>
                  <TableHead>
                    <TableRow>
                      <TableCell>Row</TableCell>
                      <TableCell>Error</TableCell>
                    </TableRow>
                  </TableHead>
                  <TableBody>
                    {jobStatus.errorDetails.map((err, i) => (
                      <TableRow key={i}>
                        <TableCell>{err.row}</TableCell>
                        <TableCell>{err.error}</TableCell>
                      </TableRow>
                    ))}
                  </TableBody>
                </Table>
              </TableContainer>
            )}
          </Box>
        )}
      </DialogContent>
      <DialogActions>
        <Button onClick={handleClose}>Close</Button>
        <Button
          variant="contained"
          onClick={handleImport}
          disabled={!file || uploading}
          startIcon={<UploadIcon />}
        >
          Import
        </Button>
      </DialogActions>
    </Dialog>
  );
}
