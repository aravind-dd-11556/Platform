// CartItem Component

import React from 'react';
import {
  Box,
  Card,
  CardContent,
  CardMedia,
  Typography,
  IconButton,
  TextField,
  Button,
} from '@mui/material';
import { Add, Remove, Delete } from '@mui/icons-material';
import { CartItem as ICartItem } from '@/types/ecommerce';
import { useAppDispatch } from '@/store/hooks';
import { updateCartItem, removeFromCart } from '@/store/ecommerce/cartSlice';

interface CartItemProps {
  item: ICartItem;
}

export const CartItem: React.FC<CartItemProps> = ({ item }) => {
  const dispatch = useAppDispatch();

  const handleQuantityChange = (newQuantity: number) => {
    if (newQuantity > 0) {
      dispatch(updateCartItem({ cartItemId: item.id, quantity: newQuantity }));
    }
  };

  const handleRemove = () => {
    dispatch(removeFromCart(item.id));
  };

  return (
    <Card sx={{ display: 'flex', mb: 2 }}>
      <CardMedia
        component="img"
        sx={{ width: 120, objectFit: 'cover' }}
        image={item.product.imageUrl || '/placeholder-product.png'}
        alt={item.product.name}
      />
      <CardContent sx={{ flex: 1, display: 'flex', flexDirection: 'column' }}>
        <Box sx={{ display: 'flex', justifyContent: 'space-between' }}>
          <div>
            <Typography variant="h6">{item.product.name}</Typography>
            {item.product.brand && (
              <Typography variant="body2" color="text.secondary">
                {item.product.brand}
              </Typography>
            )}
            <Typography variant="h6" color="primary" sx={{ mt: 1 }}>
              ${item.product.price.toFixed(2)}
            </Typography>
          </div>
          <IconButton onClick={handleRemove} color="error">
            <Delete />
          </IconButton>
        </Box>

        <Box sx={{ display: 'flex', alignItems: 'center', gap: 1, mt: 2 }}>
          <IconButton
            size="small"
            onClick={() => handleQuantityChange(item.quantity - 1)}
            disabled={item.quantity <= 1}
          >
            <Remove />
          </IconButton>
          <TextField
            size="small"
            value={item.quantity}
            inputProps={{ style: { textAlign: 'center' }, readOnly: true }}
            sx={{ width: 60 }}
          />
          <IconButton size="small" onClick={() => handleQuantityChange(item.quantity + 1)}>
            <Add />
          </IconButton>
          <Typography variant="body2" sx={{ ml: 'auto' }}>
            Subtotal: <strong>${(item.product.price * item.quantity).toFixed(2)}</strong>
          </Typography>
        </Box>
      </CardContent>
    </Card>
  );
};
