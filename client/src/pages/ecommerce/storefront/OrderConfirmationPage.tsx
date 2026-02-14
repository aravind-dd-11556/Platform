import React from 'react';
import { useLocation, useNavigate } from 'react-router-dom';
import {
  Container, Box, Typography, Button, Paper, Stack, Divider, Chip,
} from '@mui/material';
import { CheckCircle, Home, ShoppingBag } from '@mui/icons-material';
import { Order } from '@/types/ecommerce/order';

const OrderConfirmationPage: React.FC = () => {
  const navigate = useNavigate();
  const location = useLocation();
  const order = location.state?.order as Order | undefined;

  const fmt = (n: number) =>
    new Intl.NumberFormat('en-US', { style: 'currency', currency: order?.currency || 'USD' }).format(n);

  return (
    <Container maxWidth="sm" sx={{ py: 6 }}>
      <Box textAlign="center" mb={4}>
        <CheckCircle color="success" sx={{ fontSize: 72, mb: 2 }} />
        <Typography variant="h4" fontWeight="bold" gutterBottom>Order Confirmed!</Typography>
        <Typography variant="body1" color="text.secondary">
          Thank you for your purchase. We've received your order and will process it shortly.
        </Typography>
      </Box>

      {order && (
        <Paper variant="outlined" sx={{ p: 3, mb: 3 }}>
          <Box display="flex" justifyContent="space-between" alignItems="center" mb={2}>
            <Typography variant="h6">Order #{order.orderNumber}</Typography>
            <Chip label={order.orderStatus} color="primary" size="small" />
          </Box>
          <Divider sx={{ mb: 2 }} />

          <Stack spacing={1} mb={2}>
            {order.items?.map((item) => (
              <Box key={item.id} display="flex" justifyContent="space-between">
                <Typography variant="body2">
                  {item.productName} × {item.quantity}
                </Typography>
                <Typography variant="body2">{fmt(item.lineTotal)}</Typography>
              </Box>
            ))}
          </Stack>
          <Divider sx={{ mb: 2 }} />

          <Stack spacing={0.5}>
            <Box display="flex" justifyContent="space-between">
              <Typography variant="body2">Subtotal</Typography>
              <Typography variant="body2">{fmt(order.subtotalAmount)}</Typography>
            </Box>
            <Box display="flex" justifyContent="space-between">
              <Typography variant="body2">Tax</Typography>
              <Typography variant="body2">{fmt(order.taxAmount)}</Typography>
            </Box>
            <Box display="flex" justifyContent="space-between">
              <Typography variant="body2">Shipping</Typography>
              <Typography variant="body2">{order.shippingAmount === 0 ? 'Free' : fmt(order.shippingAmount)}</Typography>
            </Box>
            <Divider />
            <Box display="flex" justifyContent="space-between">
              <Typography variant="subtitle1" fontWeight="bold">Total</Typography>
              <Typography variant="subtitle1" fontWeight="bold" color="primary">{fmt(order.totalAmount)}</Typography>
            </Box>
          </Stack>

          <Divider sx={{ my: 2 }} />
          <Typography variant="body2" color="text.secondary">
            Shipping to: {order.shippingAddressLine1}, {order.shippingCity}, {order.shippingCountry}
          </Typography>
        </Paper>
      )}

      <Stack direction="row" spacing={2} justifyContent="center">
        <Button variant="outlined" startIcon={<Home />} onClick={() => navigate('/store')}>
          Continue Shopping
        </Button>
        <Button variant="contained" startIcon={<ShoppingBag />} onClick={() => navigate('/store/orders')}>
          View My Orders
        </Button>
      </Stack>
    </Container>
  );
};

export default OrderConfirmationPage;
