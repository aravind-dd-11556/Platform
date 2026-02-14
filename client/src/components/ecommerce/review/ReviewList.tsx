import React, { useEffect, useState } from 'react';
import { Box, Typography, Rating, LinearProgress, Stack, Divider } from '@mui/material';
import api from '@/services/api';
import ReviewCard, { ReviewData } from './ReviewCard';

const REVIEW_ENTITY_ID = parseInt(import.meta.env.VITE_REVIEW_ENTITY_ID || '22', 10);

interface ReviewListProps {
  productId: number;
}

const ReviewList: React.FC<ReviewListProps> = ({ productId }) => {
  const [reviews, setReviews] = useState<ReviewData[]>([]);
  const [loading, setLoading] = useState(true);

  useEffect(() => {
    const fetchReviews = async () => {
      try {
        const response = await api.get(`/records/${REVIEW_ENTITY_ID}`, {
          params: {
            filter: JSON.stringify({
              operator: 'AND',
              conditions: [
                { field: 'product', operator: 'EQUALS', value: productId },
                { field: 'is_approved', operator: 'EQUALS', value: true },
              ],
            }),
          },
        });
        setReviews(response.data.data || []);
      } catch {
        // silently fail
      } finally {
        setLoading(false);
      }
    };
    fetchReviews();
  }, [productId]);

  if (loading) return <LinearProgress />;
  if (reviews.length === 0) {
    return <Typography color="text.secondary">No reviews yet. Be the first to review!</Typography>;
  }

  const avg = reviews.reduce((s, r) => s + (r.rating || 0), 0) / reviews.length;
  const counts = [5, 4, 3, 2, 1].map((star) => ({
    star,
    count: reviews.filter((r) => r.rating === star).length,
  }));

  return (
    <Box>
      {/* Summary */}
      <Box display="flex" gap={4} mb={3}>
        <Box textAlign="center">
          <Typography variant="h3" fontWeight="bold">{avg.toFixed(1)}</Typography>
          <Rating value={avg} readOnly precision={0.1} />
          <Typography variant="caption" color="text.secondary">{reviews.length} reviews</Typography>
        </Box>
        <Box flex={1}>
          {counts.map(({ star, count }) => (
            <Box key={star} display="flex" alignItems="center" gap={1}>
              <Typography variant="body2" sx={{ minWidth: 16 }}>{star}</Typography>
              <LinearProgress
                variant="determinate"
                value={reviews.length ? (count / reviews.length) * 100 : 0}
                sx={{ flex: 1, height: 8, borderRadius: 4 }}
              />
              <Typography variant="body2" sx={{ minWidth: 24 }}>{count}</Typography>
            </Box>
          ))}
        </Box>
      </Box>
      <Divider sx={{ mb: 2 }} />
      <Stack spacing={2}>
        {reviews.map((r) => <ReviewCard key={r.id} review={r} />)}
      </Stack>
    </Box>
  );
};

export default ReviewList;
