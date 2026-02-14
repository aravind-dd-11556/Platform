import { useState, useEffect, useCallback } from 'react';
import {
  Box,
  Typography,
  TextField,
  Button,
  Card,
  CardContent,
  IconButton,
  Divider,
  CircularProgress,
  Pagination,
  Chip,
  FormControlLabel,
  Checkbox,
} from '@mui/material';
import {
  Send as SendIcon,
  Edit as EditIcon,
  Delete as DeleteIcon,
  Close as CloseIcon,
  Comment as CommentIcon,
} from '@mui/icons-material';
import { commentService } from '@/services/commentService';
import { CommentResponse } from '@/types';

interface CommentsPanelProps {
  entityId: number;
  recordId: number;
}

export default function CommentsPanel({ entityId, recordId }: CommentsPanelProps) {
  const [comments, setComments] = useState<CommentResponse[]>([]);
  const [totalPages, setTotalPages] = useState(0);
  const [page, setPage] = useState(0);
  const [loading, setLoading] = useState(false);
  const [newComment, setNewComment] = useState('');
  const [isInternal, setIsInternal] = useState(false);
  const [submitting, setSubmitting] = useState(false);
  const [editingId, setEditingId] = useState<number | null>(null);
  const [editContent, setEditContent] = useState('');

  const loadComments = useCallback(async () => {
    setLoading(true);
    try {
      const data = await commentService.list(entityId, recordId, page, 10);
      setComments(data.content);
      setTotalPages(data.totalPages);
    } catch {
      // silently fail
    } finally {
      setLoading(false);
    }
  }, [entityId, recordId, page]);

  useEffect(() => {
    loadComments();
  }, [loadComments]);

  const handleSubmit = async () => {
    if (!newComment.trim()) return;
    setSubmitting(true);
    try {
      await commentService.create(entityId, recordId, {
        content: newComment.trim(),
        isInternal,
      });
      setNewComment('');
      setIsInternal(false);
      setPage(0);
      await loadComments();
    } catch {
      // silently fail
    } finally {
      setSubmitting(false);
    }
  };

  const handleUpdate = async (commentId: number) => {
    if (!editContent.trim()) return;
    try {
      await commentService.update(entityId, recordId, commentId, {
        content: editContent.trim(),
      });
      setEditingId(null);
      setEditContent('');
      await loadComments();
    } catch {
      // silently fail
    }
  };

  const handleDelete = async (commentId: number) => {
    try {
      await commentService.delete(entityId, recordId, commentId);
      await loadComments();
    } catch {
      // silently fail
    }
  };

  const formatDate = (dateStr: string) => {
    const d = new Date(dateStr);
    return d.toLocaleString();
  };

  return (
    <Card variant="outlined">
      <CardContent>
        <Box sx={{ display: 'flex', alignItems: 'center', gap: 1, mb: 2 }}>
          <CommentIcon color="action" />
          <Typography variant="h6">Comments</Typography>
        </Box>

        {/* New Comment Input */}
        <Box sx={{ mb: 2 }}>
          <TextField
            fullWidth
            multiline
            minRows={2}
            maxRows={6}
            placeholder="Add a comment..."
            value={newComment}
            onChange={(e) => setNewComment(e.target.value)}
            size="small"
            onKeyDown={(e) => {
              if (e.key === 'Enter' && (e.metaKey || e.ctrlKey)) {
                handleSubmit();
              }
            }}
          />
          <Box sx={{ display: 'flex', alignItems: 'center', justifyContent: 'space-between', mt: 1 }}>
            <FormControlLabel
              control={
                <Checkbox
                  size="small"
                  checked={isInternal}
                  onChange={(e) => setIsInternal(e.target.checked)}
                />
              }
              label={<Typography variant="body2">Internal note</Typography>}
            />
            <Button
              variant="contained"
              size="small"
              endIcon={<SendIcon />}
              onClick={handleSubmit}
              disabled={submitting || !newComment.trim()}
            >
              {submitting ? <CircularProgress size={16} /> : 'Post'}
            </Button>
          </Box>
        </Box>

        <Divider sx={{ mb: 2 }} />

        {/* Comment List */}
        {loading ? (
          <Box sx={{ display: 'flex', justifyContent: 'center', py: 2 }}>
            <CircularProgress size={24} />
          </Box>
        ) : comments.length === 0 ? (
          <Typography variant="body2" color="text.secondary" sx={{ py: 2, textAlign: 'center' }}>
            No comments yet. Be the first to add one.
          </Typography>
        ) : (
          <>
            {comments.map((comment) => (
              <Box
                key={comment.id}
                sx={{
                  mb: 1.5,
                  p: 1.5,
                  borderRadius: 1,
                  bgcolor: comment.isInternal ? 'action.hover' : 'transparent',
                  border: '1px solid',
                  borderColor: 'divider',
                }}
              >
                {editingId === comment.id ? (
                  <Box>
                    <TextField
                      fullWidth
                      multiline
                      minRows={2}
                      value={editContent}
                      onChange={(e) => setEditContent(e.target.value)}
                      size="small"
                    />
                    <Box sx={{ display: 'flex', gap: 1, mt: 1 }}>
                      <Button size="small" variant="contained" onClick={() => handleUpdate(comment.id)}>
                        Save
                      </Button>
                      <Button
                        size="small"
                        onClick={() => {
                          setEditingId(null);
                          setEditContent('');
                        }}
                        startIcon={<CloseIcon />}
                      >
                        Cancel
                      </Button>
                    </Box>
                  </Box>
                ) : (
                  <>
                    <Box sx={{ display: 'flex', alignItems: 'center', justifyContent: 'space-between', mb: 0.5 }}>
                      <Box sx={{ display: 'flex', alignItems: 'center', gap: 1 }}>
                        <Typography variant="subtitle2">
                          {comment.createdByUsername || `User #${comment.createdBy}`}
                        </Typography>
                        <Typography variant="caption" color="text.secondary">
                          {formatDate(comment.createdAt)}
                        </Typography>
                        {comment.isInternal && (
                          <Chip label="Internal" size="small" color="warning" variant="outlined" />
                        )}
                      </Box>
                      <Box>
                        <IconButton
                          size="small"
                          onClick={() => {
                            setEditingId(comment.id);
                            setEditContent(comment.content);
                          }}
                        >
                          <EditIcon fontSize="small" />
                        </IconButton>
                        <IconButton size="small" onClick={() => handleDelete(comment.id)} color="error">
                          <DeleteIcon fontSize="small" />
                        </IconButton>
                      </Box>
                    </Box>
                    <Typography variant="body2" sx={{ whiteSpace: 'pre-wrap' }}>
                      {comment.content}
                    </Typography>
                  </>
                )}
              </Box>
            ))}

            {totalPages > 1 && (
              <Box sx={{ display: 'flex', justifyContent: 'center', mt: 2 }}>
                <Pagination
                  count={totalPages}
                  page={page + 1}
                  onChange={(_, p) => setPage(p - 1)}
                  size="small"
                />
              </Box>
            )}
          </>
        )}
      </CardContent>
    </Card>
  );
}
