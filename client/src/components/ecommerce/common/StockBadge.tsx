import React from 'react';
import { Chip } from '@mui/material';

interface StockBadgeProps {
  stockQuantity: number;
  lowStockThreshold?: number;
}

const StockBadge: React.FC<StockBadgeProps> = ({ stockQuantity, lowStockThreshold = 10 }) => {
  if (stockQuantity === 0) {
    return <Chip label="Out of Stock" color="error" size="small" />;
  }
  if (stockQuantity <= lowStockThreshold) {
    return <Chip label={`Only ${stockQuantity} left`} color="warning" size="small" />;
  }
  return <Chip label="In Stock" color="success" size="small" />;
};

export default StockBadge;
