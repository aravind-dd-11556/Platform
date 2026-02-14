// ProductCard Component

import React from 'react';
import { Card, CardContent, CardMedia, Typography, Button, Box, Chip } from '@mui/material';
import { ShoppingCart, Visibility } from '@mui/icons-material';
import { Product } from '@/types/ecommerce';
import { useNavigate } from 'react-router-dom';
import { useAppDispatch } from '@/store/hooks';
import { addToCart } from '@/store/ecommerce/cartSlice';

interface ProductCardProps {
  product: Product;
}

export const ProductCard: React.FC<ProductCardProps> = ({ product }) => {
  const navigate = useNavigate();
  const dispatch = useAppDispatch();

  const handleAddToCart = (e: React.MouseEvent) => {
    e.stopPropagation();
    dispatch(addToCart({ productId: product.id, quantity: 1 }));
  };

  const handleViewDetails = () => {
    navigate(`/store/products/${product.id}`);
  };

  const isOutOfStock = product.stockQuantity <= 0;
  const isLowStock = product.stockQuantity > 0 && product.stockQuantity <= (product.lowStockThreshold || 10);

  return (
    <Card
      sx={{
        height: '100%',
        display: 'flex',
        flexDirection: 'column',
        cursor: 'pointer',
        '&:hover': { boxShadow: 6 },
        position: 'relative',
      }}
      onClick={handleViewDetails}
    >
      {product.isFeatured && (
        <Chip
          label="Featured"
          color="primary"
          size="small"
          sx={{ position: 'absolute', top: 8, right: 8, zIndex: 1 }}
        />
      )}

      <CardMedia
        component="img"
        height="200"
        image={product.imageUrl || '/placeholder-product.png'}
        alt={product.name}
        sx={{ objectFit: 'cover' }}
      />

      <CardContent sx={{ flexGrow: 1, display: 'flex', flexDirection: 'column' }}>
        <Typography variant="h6" gutterBottom noWrap>
          {product.name}
        </Typography>

        {product.brand && (
          <Typography variant="body2" color="text.secondary" gutterBottom>
            {product.brand}
          </Typography>
        )}

        <Box sx={{ mt: 'auto' }}>
          <Box sx={{ display: 'flex', alignItems: 'baseline', gap: 1, mb: 1 }}>
            <Typography variant="h5" color="primary">
              ${product.price.toFixed(2)}
            </Typography>
            {product.compareAtPrice && product.compareAtPrice > product.price && (
              <Typography variant="body2" color="text.secondary" sx={{ textDecoration: 'line-through' }}>
                ${product.compareAtPrice.toFixed(2)}
              </Typography>
            )}
          </Box>

          {isOutOfStock ? (
            <Chip label="Out of Stock" color="error" size="small" />
          ) : isLowStock ? (
            <Chip label={`Only ${product.stockQuantity} left`} color="warning" size="small" />
          ) : (
            <Typography variant="caption" color="success.main">
              In Stock
            </Typography>
          )}
        </Box>

        <Box sx={{ display: 'flex', gap: 1, mt: 2 }}>
          <Button
            variant="contained"
            startIcon={<ShoppingCart />}
            fullWidth
            disabled={isOutOfStock}
            onClick={handleAddToCart}
            size="small"
          >
            Add to Cart
          </Button>
          <Button variant="outlined" startIcon={<Visibility />} onClick={handleViewDetails} size="small">
            View
          </Button>
        </Box>
      </CardContent>
    </Card>
  );
};
