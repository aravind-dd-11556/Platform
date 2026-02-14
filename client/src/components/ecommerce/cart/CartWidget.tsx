// CartWidget Component - Badge with cart item count in header

import React, { useEffect } from 'react';
import { Badge, IconButton } from '@mui/material';
import { ShoppingCart } from '@mui/icons-material';
import { useNavigate } from 'react-router-dom';
import { useAppSelector, useAppDispatch } from '@/store/hooks';
import { fetchCart } from '@/store/ecommerce/cartSlice';

export const CartWidget: React.FC = () => {
  const navigate = useNavigate();
  const dispatch = useAppDispatch();
  const { itemCount } = useAppSelector((state) => state.cart);
  const { token } = useAppSelector((state) => state.auth);

  useEffect(() => {
    if (token) {
      dispatch(fetchCart());
    }
  }, [dispatch, token]);

  const handleCartClick = () => {
    navigate('/store/cart');
  };

  return (
    <IconButton color="inherit" onClick={handleCartClick}>
      <Badge badgeContent={itemCount} color="error">
        <ShoppingCart />
      </Badge>
    </IconButton>
  );
};
