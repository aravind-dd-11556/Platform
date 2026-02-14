import React from 'react';
import { Box, Typography, Rating, Chip, Avatar, Paper } from '@mui/material';
import { VerifiedUser } from '@mui/icons-material';

export interface ReviewData {
  id: number;
  rating: number;
  title?: string;
  comment?: string;
  isVerifiedPurchase?: boolean;
  isApproved?: boolean;
  createdAt: string;
  customer?: { name?: string };
}

interface ReviewCardProps {
  review: ReviewData;
}

const ReviewCard: React.FC<ReviewCardProps> = ({ review }) => {
  const name = review.customer?.name || 'Anonymous';
  const initials = name.charAt(0).toUpperCase();

  return (
    <Paper variant="outlined" sx={{ p: 2 }}>
      <Box display="flex" alignItems="flex-start" gap={2}>
        <Avatar sx={{ bgcolor: 'primary.main' }}>{initials}</Avatar>
        <Box flex={1}>
          <Box display="flex" alignItems="center" gap={1} flexWrap="wrap">
            <Typography variant="subtitle2">{name}</Typography>
            {review.isVerifiedPurchase && (
              <Chip icon={<VerifiedUser fontSize="small" />} label="Verified Purchase" size="small" color="success" />
            )}
            <Typography variant="caption" color="text.secondary" ml="auto">
              {new Date(review.createdAt).toLocaleDateString()}
            </Typography>
          </Box>
          <Rating value={review.rating} readOnly size="small" sx={{ mt: 0.5 }} />
          {review.title && (
            <Typography variant="subtitle2" mt={1}>{review.title}</Typography>
          )}
          {review.comment && (
            <Typography variant="body2" color="text.secondary" mt={0.5}>
              {review.comment}
            </Typography>
          )}
        </Box>
      </Box>
    </Paper>
  );
};

export default ReviewCard;
