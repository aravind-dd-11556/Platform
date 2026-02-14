import React from 'react';
import {
  Drawer, Box, Typography, IconButton, Button, Divider, Stack,
} from '@mui/material';
import { Close, ShoppingCart } from '@mui/icons-material';
import { useNavigate } from 'react-router-dom';
import { useAppSelector, useAppDispatch } from '@/store/hooks';
import { removeFromCart } from '@/store/ecommerce/cartSlice';
import PriceDisplay from '../common/PriceDisplay';

interface MiniCartProps {
  open: boolean;
  onClose: () => void;
}

const MiniCart: React.FC<MiniCartProps> = ({ open, onClose }) => {
  const navigate = useNavigate();
  const dispatch = useAppDispatch();
  const { cart } = useAppSelector((state) => state.cart);

  const items = cart?.items ?? [];
  const subtotal = items.reduce((sum, item) => sum + (item.lineTotal ?? 0), 0);

  const handleCheckout = () => {
    onClose();
    navigate('/store/checkout');
  };

  return (
    <Drawer anchor="right" open={open} onClose={onClose}>
      <Box sx={{ width: 360, display: 'flex', flexDirection: 'column', height: '100%' }}>
        {/* Header */}
        <Box sx={{ p: 2, display: 'flex', alignItems: 'center', justifyContent: 'space-between' }}>
          <Box display="flex" alignItems="center" gap={1}>
            <ShoppingCart />
            <Typography variant="h6">Cart ({items.length})</Typography>
          </Box>
          <IconButton onClick={onClose}><Close /></IconButton>
        </Box>
        <Divider />

        {/* Items */}
        <Box sx={{ flex: 1, overflowY: 'auto', p: 2 }}>
          {items.length === 0 ? (
            <Typography color="text.secondary" textAlign="center" mt={4}>
              Your cart is empty
            </Typography>
          ) : (
            <Stack spacing={2}>
              {items.map((item) => (
                <Box key={item.id} display="flex" gap={2} alignItems="flex-start">
                  <Box
                    component="img"
                    src={(item.product as any)?.imageUrl || '/placeholder-product.png'}
                    alt={item.product?.name}
                    sx={{ width: 60, height: 60, objectFit: 'cover', borderRadius: 1 }}
                    onError={(e: any) => { e.target.src = '/placeholder-product.png'; }}
                  />
                  <Box flex={1}>
                    <Typography variant="body2" fontWeight="medium" noWrap>
                      {item.product?.name}
                    </Typography>
                    <Typography variant="caption" color="text.secondary">
                      Qty: {item.quantity}
                    </Typography>
                    <PriceDisplay price={item.lineTotal} size="small" />
                  </Box>
                  <IconButton
                    size="small"
                    onClick={() => dispatch(removeFromCart(item.id))}
                  >
                    <Close fontSize="small" />
                  </IconButton>
                </Box>
              ))}
            </Stack>
          )}
        </Box>

        {/* Footer */}
        {items.length > 0 && (
          <>
            <Divider />
            <Box sx={{ p: 2 }}>
              <Box display="flex" justifyContent="space-between" mb={2}>
                <Typography variant="subtitle1">Subtotal</Typography>
                <PriceDisplay price={subtotal} size="medium" />
              </Box>
              <Button
                fullWidth variant="contained" size="large"
                onClick={handleCheckout}
              >
                Checkout
              </Button>
              <Button
                fullWidth variant="outlined" size="small" sx={{ mt: 1 }}
                onClick={() => { onClose(); navigate('/store/cart'); }}
              >
                View Cart
              </Button>
            </Box>
          </>
        )}
      </Box>
    </Drawer>
  );
};

export default MiniCart;
