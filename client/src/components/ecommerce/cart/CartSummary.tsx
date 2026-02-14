// CartSummary Component

import React from 'react';
import { Paper, Typography, Box, Divider, Button } from '@mui/material';
import { useNavigate } from 'react-router-dom';

interface CartSummaryProps {
  subtotal: number;
  itemCount: number;
}

export const CartSummary: React.FC<CartSummaryProps> = ({ subtotal, itemCount }) => {
  const navigate = useNavigate();
  const taxRate = 0.08; // 8%
  const shippingCost = subtotal > 50 ? 0 : 9.99;
  const tax = subtotal * taxRate;
  const total = subtotal + tax + shippingCost;

  const handleCheckout = () => {
    navigate('/store/checkout');
  };

  return (
    <Paper sx={{ p: 3 }}>
      <Typography variant="h6" gutterBottom>
        Order Summary
      </Typography>
      <Divider sx={{ my: 2 }} />

      <Box sx={{ display: 'flex', justifyContent: 'space-between', mb: 1 }}>
        <Typography>Items ({itemCount})</Typography>
        <Typography>${subtotal.toFixed(2)}</Typography>
      </Box>

      <Box sx={{ display: 'flex', justifyContent: 'space-between', mb: 1 }}>
        <Typography>Shipping</Typography>
        <Typography>{shippingCost === 0 ? 'FREE' : `$${shippingCost.toFixed(2)}`}</Typography>
      </Box>

      {subtotal < 50 && (
        <Typography variant="caption" color="text.secondary" sx={{ display: 'block', mb: 1 }}>
          Free shipping on orders over $50
        </Typography>
      )}

      <Box sx={{ display: 'flex', justifyContent: 'space-between', mb: 1 }}>
        <Typography>Tax (8%)</Typography>
        <Typography>${tax.toFixed(2)}</Typography>
      </Box>

      <Divider sx={{ my: 2 }} />

      <Box sx={{ display: 'flex', justifyContent: 'space-between', mb: 3 }}>
        <Typography variant="h6">Total</Typography>
        <Typography variant="h6" color="primary">
          ${total.toFixed(2)}
        </Typography>
      </Box>

      <Button variant="contained" fullWidth size="large" onClick={handleCheckout}>
        Proceed to Checkout
      </Button>
    </Paper>
  );
};
