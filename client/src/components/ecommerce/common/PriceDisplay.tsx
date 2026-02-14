import React from 'react';
import { Typography, Box } from '@mui/material';

interface PriceDisplayProps {
  price: number;
  compareAtPrice?: number;
  currency?: string;
  size?: 'small' | 'medium' | 'large';
}

const PriceDisplay: React.FC<PriceDisplayProps> = ({
  price,
  compareAtPrice,
  currency = 'USD',
  size = 'medium',
}) => {
  const formatter = new Intl.NumberFormat('en-US', { style: 'currency', currency });

  const variantMap = { small: 'body2', medium: 'h6', large: 'h5' } as const;
  const variant = variantMap[size];

  const hasDiscount = compareAtPrice && compareAtPrice > price;

  return (
    <Box display="flex" alignItems="center" gap={1}>
      <Typography variant={variant} color="primary" fontWeight="bold">
        {formatter.format(price)}
      </Typography>
      {hasDiscount && (
        <Typography variant={variant} color="text.secondary" sx={{ textDecoration: 'line-through' }}>
          {formatter.format(compareAtPrice!)}
        </Typography>
      )}
    </Box>
  );
};

export default PriceDisplay;
