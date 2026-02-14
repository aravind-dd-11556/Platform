import React from 'react';
import {
  Box, Typography, Divider, Stack, Paper,
} from '@mui/material';
import { Cart } from '@/types/ecommerce/cart';

interface OrderSummaryProps {
  cart: Cart;
  shipping?: number;
  tax?: number;
  discount?: number;
}

const OrderSummary: React.FC<OrderSummaryProps> = ({
  cart,
  shipping = 0,
  tax = 0,
  discount = 0,
}) => {
  const fmt = (n: number) => new Intl.NumberFormat('en-US', { style: 'currency', currency: 'USD' }).format(n);
  const subtotal = cart.subtotal ?? 0;
  const total = subtotal + shipping + tax - discount;

  return (
    <Paper variant="outlined" sx={{ p: 2 }}>
      <Typography variant="h6" mb={2}>Order Summary</Typography>
      <Stack spacing={1}>
        {cart.items?.map((item) => (
          <Box key={item.id} display="flex" justifyContent="space-between">
            <Typography variant="body2" color="text.secondary">
              {item.product?.name} × {item.quantity}
            </Typography>
            <Typography variant="body2">{fmt(item.lineTotal)}</Typography>
          </Box>
        ))}
      </Stack>
      <Divider sx={{ my: 2 }} />
      <Stack spacing={0.5}>
        <Box display="flex" justifyContent="space-between">
          <Typography variant="body2">Subtotal</Typography>
          <Typography variant="body2">{fmt(subtotal)}</Typography>
        </Box>
        <Box display="flex" justifyContent="space-between">
          <Typography variant="body2">Shipping</Typography>
          <Typography variant="body2">{shipping === 0 ? 'Free' : fmt(shipping)}</Typography>
        </Box>
        <Box display="flex" justifyContent="space-between">
          <Typography variant="body2">Tax</Typography>
          <Typography variant="body2">{fmt(tax)}</Typography>
        </Box>
        {discount > 0 && (
          <Box display="flex" justifyContent="space-between">
            <Typography variant="body2" color="error">Discount</Typography>
            <Typography variant="body2" color="error">-{fmt(discount)}</Typography>
          </Box>
        )}
      </Stack>
      <Divider sx={{ my: 2 }} />
      <Box display="flex" justifyContent="space-between">
        <Typography variant="subtitle1" fontWeight="bold">Total</Typography>
        <Typography variant="subtitle1" fontWeight="bold" color="primary">{fmt(total)}</Typography>
      </Box>
    </Paper>
  );
};

export default OrderSummary;
