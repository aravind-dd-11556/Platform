import { useEffect, useState } from 'react';
import { useParams, useNavigate } from 'react-router-dom';
import {
  Box,
  Typography,
  Button,
  Paper,
  CircularProgress,
  Breadcrumbs,
  Link,
} from '@mui/material';
import { useAppDispatch, useAppSelector } from '@/store/hooks';
import { fetchFields } from '@/store/fieldSlice';
import { createRecord, updateRecord } from '@/store/recordSlice';
import { recordService } from '@/services/recordService';
import DynamicForm from '@/components/records/DynamicForm';
import RecordShareDialog from '@/components/security/RecordShareDialog';
import CommentsPanel from '@/components/comments/CommentsPanel';
import { Share as ShareIcon, PictureAsPdf as PdfIcon } from '@mui/icons-material';
import api from '@/services/api';

export default function RecordForm() {
  const { entityId, recordId } = useParams();
  const navigate = useNavigate();
  const dispatch = useAppDispatch();
  const numericEntityId = Number(entityId);
  const numericRecordId = recordId ? Number(recordId) : null;
  const isEdit = numericRecordId !== null;

  const { entities } = useAppSelector((state) => state.entities);
  const { fields } = useAppSelector((state) => state.fields);
  const entity = entities.find((e) => e.id === numericEntityId);

  const [values, setValues] = useState<Record<string, unknown>>({});
  const [errors, setErrors] = useState<Record<string, string>>({});
  const [loading, setLoading] = useState(false);
  const [fetching, setFetching] = useState(false);
  const [submitError, setSubmitError] = useState('');
  const [showShareDialog, setShowShareDialog] = useState(false);

  useEffect(() => {
    dispatch(fetchFields(numericEntityId));
  }, [dispatch, numericEntityId]);

  useEffect(() => {
    if (isEdit) {
      setFetching(true);
      recordService
        .getRecord(numericEntityId, numericRecordId!)
        .then((data) => setValues(data))
        .catch(() => setSubmitError('Failed to load record'))
        .finally(() => setFetching(false));
    }
  }, [numericEntityId, numericRecordId, isEdit]);

  const handleChange = (name: string, value: unknown) => {
    setValues((prev) => ({ ...prev, [name]: value }));
    setErrors((prev) => {
      const next = { ...prev };
      delete next[name];
      return next;
    });
    setSubmitError('');
  };

  const validate = (): boolean => {
    const newErrors: Record<string, string> = {};
    for (const field of fields) {
      if (field.required) {
        const val = values[field.name];
        if (val === undefined || val === null || val === '') {
          newErrors[field.name] = `${field.label} is required`;
        }
      }
    }
    setErrors(newErrors);
    return Object.keys(newErrors).length === 0;
  };

  const handleSubmit = async () => {
    if (!validate()) return;

    // Only send field values, exclude metadata
    const fieldData: Record<string, unknown> = {};
    for (const field of fields) {
      if (values[field.name] !== undefined) {
        fieldData[field.name] = values[field.name];
      }
    }

    setLoading(true);
    try {
      if (isEdit) {
        await dispatch(
          updateRecord({ entityId: numericEntityId, recordId: numericRecordId!, fields: fieldData })
        ).unwrap();
      } else {
        await dispatch(
          createRecord({ entityId: numericEntityId, fields: fieldData })
        ).unwrap();
      }
      navigate(`/entities/${entityId}`);
    } catch (err: unknown) {
      const msg =
        (err as { message?: string })?.message || 'Failed to save record';
      setSubmitError(msg);
    } finally {
      setLoading(false);
    }
  };

  if (fetching) {
    return (
      <Box sx={{ display: 'flex', justifyContent: 'center', py: 6 }}>
        <CircularProgress />
      </Box>
    );
  }

  return (
    <Box>
      <Breadcrumbs sx={{ mb: 2 }}>
        <Link
          underline="hover"
          color="inherit"
          sx={{ cursor: 'pointer' }}
          onClick={() => navigate('/entities')}
        >
          Entities
        </Link>
        <Link
          underline="hover"
          color="inherit"
          sx={{ cursor: 'pointer' }}
          onClick={() => navigate(`/entities/${entityId}`)}
        >
          {entity?.label || 'Entity'}
        </Link>
        <Typography color="text.primary">{isEdit ? 'Edit Record' : 'New Record'}</Typography>
      </Breadcrumbs>

      <Typography variant="h5" sx={{ mb: 3 }}>
        {isEdit ? 'Edit Record' : 'Create Record'}
      </Typography>

      <Paper variant="outlined" sx={{ p: 3, mb: 3 }}>
        <DynamicForm fields={fields} values={values} onChange={handleChange} errors={errors} />
      </Paper>

      {submitError && (
        <Typography color="error" variant="body2" sx={{ mb: 2 }}>
          {submitError}
        </Typography>
      )}

      <Box sx={{ display: 'flex', gap: 2 }}>
        <Button variant="contained" onClick={handleSubmit} disabled={loading}>
          {loading ? <CircularProgress size={20} /> : isEdit ? 'Update' : 'Create'}
        </Button>
        <Button onClick={() => navigate(`/entities/${entityId}`)}>Cancel</Button>
        {isEdit && (
          <Box sx={{ display: 'flex', gap: 1, ml: 'auto' }}>
            <Button
              variant="outlined"
              startIcon={<PdfIcon />}
              onClick={() => {
                api.get(`/entities/${numericEntityId}/records/${numericRecordId}/pdf`, { responseType: 'blob' })
                  .then(r => {
                    const url = window.URL.createObjectURL(new Blob([r.data]));
                    const link = document.createElement('a');
                    link.href = url;
                    link.setAttribute('download', `record_${numericRecordId}.pdf`);
                    document.body.appendChild(link);
                    link.click();
                    link.remove();
                    window.URL.revokeObjectURL(url);
                  });
              }}
            >
              PDF
            </Button>
            <Button
              variant="outlined"
              startIcon={<ShareIcon />}
              onClick={() => setShowShareDialog(true)}
            >
              Share
            </Button>
          </Box>
        )}
      </Box>

      {isEdit && numericRecordId && (
        <Box sx={{ mt: 3 }}>
          <CommentsPanel entityId={numericEntityId} recordId={numericRecordId} />
        </Box>
      )}

      {isEdit && numericRecordId && (
        <RecordShareDialog
          open={showShareDialog}
          entityId={numericEntityId}
          recordId={numericRecordId}
          onClose={() => setShowShareDialog(false)}
        />
      )}
    </Box>
  );
}
