import React, { useState } from 'react';
import {
  Box, Typography, Rating, TextField, Button, Alert,
} from '@mui/material';
import api from '@/services/api';

const REVIEW_ENTITY_ID = parseInt(import.meta.env.VITE_REVIEW_ENTITY_ID || '22', 10);

interface ReviewFormProps {
  productId: number;
  customerId: number;
  orderId?: number;
  onSuccess?: () => void;
}

const ReviewForm: React.FC<ReviewFormProps> = ({ productId, customerId, orderId, onSuccess }) => {
  const [rating, setRating] = useState<number | null>(null);
  const [title, setTitle] = useState('');
  const [comment, setComment] = useState('');
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState('');
  const [submitted, setSubmitted] = useState(false);

  const handleSubmit = async () => {
    if (!rating) { setError('Please select a rating'); return; }
    setLoading(true);
    setError('');
    try {
      await api.post(`/records/${REVIEW_ENTITY_ID}`, {
        product: productId,
        customer: customerId,
        order: orderId,
        rating,
        title,
        comment,
        is_verified_purchase: !!orderId,
        is_approved: false,
      });
      setSubmitted(true);
      onSuccess?.();
    } catch (err: any) {
      setError((err as { message?: string })?.message || 'Failed to submit review');
    } finally {
      setLoading(false);
    }
  };

  if (submitted) {
    return (
      <Alert severity="success">
        Thank you for your review! It will be visible after approval.
      </Alert>
    );
  }

  return (
    <Box>
      <Typography variant="h6" mb={2}>Write a Review</Typography>
      {error && <Alert severity="error" sx={{ mb: 2 }}>{error}</Alert>}
      <Box mb={2}>
        <Typography variant="body2" mb={0.5}>Your Rating *</Typography>
        <Rating value={rating} onChange={(_, v) => setRating(v)} size="large" />
      </Box>
      <TextField
        fullWidth label="Review Title" value={title}
        onChange={(e) => setTitle(e.target.value)}
        sx={{ mb: 2 }} size="small"
      />
      <TextField
        fullWidth multiline rows={4} label="Your Comment"
        value={comment} onChange={(e) => setComment(e.target.value)}
        sx={{ mb: 2 }} size="small"
      />
      <Button variant="contained" onClick={handleSubmit} disabled={loading}>
        {loading ? 'Submitting...' : 'Submit Review'}
      </Button>
    </Box>
  );
};

export default ReviewForm;
