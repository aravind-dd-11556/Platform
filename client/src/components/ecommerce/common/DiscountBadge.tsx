import React from 'react';
import { Chip } from '@mui/material';
import { LocalOffer } from '@mui/icons-material';

interface DiscountBadgeProps {
  price: number;
  compareAtPrice: number;
}

const DiscountBadge: React.FC<DiscountBadgeProps> = ({ price, compareAtPrice }) => {
  if (!compareAtPrice || compareAtPrice <= price) return null;
  const pct = Math.round(((compareAtPrice - price) / compareAtPrice) * 100);
  return (
    <Chip
      icon={<LocalOffer fontSize="small" />}
      label={`${pct}% OFF`}
      color="error"
      size="small"
      sx={{ fontWeight: 'bold' }}
    />
  );
};

export default DiscountBadge;
