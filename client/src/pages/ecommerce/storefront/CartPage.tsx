// CartPage - Shopping cart view

import React, { useEffect } from 'react';
import { Container, Typography, Box, Button, Grid, Paper } from '@mui/material';
import { ShoppingBag, ArrowBack } from '@mui/icons-material';
import { useNavigate } from 'react-router-dom';
import { CartItem } from '@/components/ecommerce/cart/CartItem';
import { CartSummary } from '@/components/ecommerce/cart/CartSummary';
import { useAppSelector, useAppDispatch } from '@/store/hooks';
import { fetchCart } from '@/store/ecommerce/cartSlice';

const CartPage: React.FC = () => {
  const navigate = useNavigate();
  const dispatch = useAppDispatch();
  const { cart, loading } = useAppSelector((state) => state.cart);

  useEffect(() => {
    dispatch(fetchCart());
  }, [dispatch]);

  if (loading) {
    return (
      <Container maxWidth="lg" sx={{ py: 4, textAlign: 'center' }}>
        <Typography>Loading cart...</Typography>
      </Container>
    );
  }

  if (!cart || cart.items.length === 0) {
    return (
      <Container maxWidth="lg" sx={{ py: 8, textAlign: 'center' }}>
        <ShoppingBag sx={{ fontSize: 64, color: 'text.secondary', mb: 2 }} />
        <Typography variant="h5" gutterBottom>
          Your cart is empty
        </Typography>
        <Typography variant="body1" color="text.secondary" gutterBottom>
          Add some products to get started
        </Typography>
        <Button
          variant="contained"
          startIcon={<ArrowBack />}
          onClick={() => navigate('/store')}
          sx={{ mt: 2 }}
        >
          Continue Shopping
        </Button>
      </Container>
    );
  }

  return (
    <Container maxWidth="lg" sx={{ py: 4 }}>
      <Box sx={{ mb: 3, display: 'flex', alignItems: 'center', justifyContent: 'space-between' }}>
        <Typography variant="h4">Shopping Cart</Typography>
        <Button startIcon={<ArrowBack />} onClick={() => navigate('/store')}>
          Continue Shopping
        </Button>
      </Box>

      <Grid container spacing={3}>
        <Grid item xs={12} md={8}>
          {cart.items.map((item) => (
            <CartItem key={item.id} item={item} />
          ))}
        </Grid>

        <Grid item xs={12} md={4}>
          <CartSummary subtotal={cart.subtotal} itemCount={cart.itemCount} />
        </Grid>
      </Grid>
    </Container>
  );
};

export default CartPage;
