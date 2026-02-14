import React, { useEffect, useState } from 'react';
import { useParams, useNavigate } from 'react-router-dom';
import {
  Container, Grid, Box, Typography, Button, Divider,
  TextField, CircularProgress, Alert, Breadcrumbs, Link, Tabs, Tab,
} from '@mui/material';
import { ShoppingCart, ArrowBack } from '@mui/icons-material';
import { useAppDispatch, useAppSelector } from '@/store/hooks';
import { addToCart } from '@/store/ecommerce/cartSlice';
import { productService } from '@/services/ecommerce/productService';
import { Product } from '@/types/ecommerce/product';
import PriceDisplay from '@/components/ecommerce/common/PriceDisplay';
import StockBadge from '@/components/ecommerce/common/StockBadge';
import DiscountBadge from '@/components/ecommerce/common/DiscountBadge';
import ReviewList from '@/components/ecommerce/review/ReviewList';

const ProductDetailPage: React.FC = () => {
  const { productId } = useParams<{ productId: string }>();
  const navigate = useNavigate();
  const dispatch = useAppDispatch();
  const { user } = useAppSelector((state) => state.auth);

  const [product, setProduct] = useState<Product | null>(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [quantity, setQuantity] = useState(1);
  const [tab, setTab] = useState(0);
  const [addingToCart, setAddingToCart] = useState(false);
  const [cartSuccess, setCartSuccess] = useState(false);

  useEffect(() => {
    if (!productId) return;
    setLoading(true);
    productService.getProduct(Number(productId))
      .then(setProduct)
      .catch(() => setError('Product not found'))
      .finally(() => setLoading(false));
  }, [productId]);

  const handleAddToCart = async () => {
    if (!product) return;
    setAddingToCart(true);
    try {
      await dispatch(addToCart({ productId: product.id, quantity })).unwrap();
      setCartSuccess(true);
      setTimeout(() => setCartSuccess(false), 3000);
    } catch (err: any) {
      setError((err as { message?: string })?.message || 'Failed to add to cart');
    } finally {
      setAddingToCart(false);
    }
  };

  if (loading) {
    return (
      <Container sx={{ py: 8, textAlign: 'center' }}>
        <CircularProgress />
      </Container>
    );
  }

  if (error || !product) {
    return (
      <Container sx={{ py: 4 }}>
        <Alert severity="error">{error || 'Product not found'}</Alert>
        <Button startIcon={<ArrowBack />} onClick={() => navigate('/store')} sx={{ mt: 2 }}>
          Back to Products
        </Button>
      </Container>
    );
  }

  const imageUrl = (product as any).imageUrl || '/placeholder-product.png';

  return (
    <Container maxWidth="lg" sx={{ py: 4 }}>
      {/* Breadcrumbs */}
      <Breadcrumbs sx={{ mb: 3 }}>
        <Link color="inherit" sx={{ cursor: 'pointer' }} onClick={() => navigate('/store')}>Shop</Link>
        {product.category && (
          <Link color="inherit" sx={{ cursor: 'pointer' }}
            onClick={() => navigate(`/store/category/${(product.category as any)?.id}`)}>
            {(product.category as any)?.name}
          </Link>
        )}
        <Typography color="text.primary">{product.name}</Typography>
      </Breadcrumbs>

      <Grid container spacing={4}>
        {/* Product Image */}
        <Grid item xs={12} md={5}>
          <Box
            component="img"
            src={imageUrl}
            alt={product.name}
            sx={{ width: '100%', borderRadius: 2, objectFit: 'cover', maxHeight: 480 }}
            onError={(e: any) => { e.target.src = '/placeholder-product.png'; }}
          />
        </Grid>

        {/* Product Details */}
        <Grid item xs={12} md={7}>
          <Typography variant="h4" fontWeight="bold" gutterBottom>{product.name}</Typography>
          {product.brand && (
            <Typography variant="body2" color="text.secondary" mb={1}>Brand: {product.brand}</Typography>
          )}

          <Box display="flex" alignItems="center" gap={2} mb={2}>
            <PriceDisplay price={product.price} compareAtPrice={product.compareAtPrice} size="large" />
            {product.compareAtPrice && product.compareAtPrice > product.price && (
              <DiscountBadge price={product.price} compareAtPrice={product.compareAtPrice} />
            )}
          </Box>

          <StockBadge stockQuantity={product.stockQuantity} lowStockThreshold={product.lowStockThreshold} />

          <Divider sx={{ my: 3 }} />

          {product.description && (
            <Typography variant="body1" color="text.secondary" mb={3}>
              {product.description}
            </Typography>
          )}

          {/* Quantity + Add to Cart */}
          {product.stockQuantity > 0 && (
            <Box display="flex" alignItems="center" gap={2} mb={3}>
              <TextField
                type="number" label="Qty" size="small"
                value={quantity}
                onChange={(e) => setQuantity(Math.max(1, Math.min(product.stockQuantity, Number(e.target.value))))}
                inputProps={{ min: 1, max: product.stockQuantity }}
                sx={{ width: 80 }}
              />
              <Button
                variant="contained" size="large"
                startIcon={<ShoppingCart />}
                onClick={handleAddToCart}
                disabled={addingToCart}
                sx={{ flex: 1 }}
              >
                {addingToCart ? 'Adding...' : 'Add to Cart'}
              </Button>
            </Box>
          )}

          {cartSuccess && <Alert severity="success" sx={{ mb: 2 }}>Added to cart!</Alert>}

          {product.sku && (
            <Typography variant="caption" color="text.secondary">SKU: {product.sku}</Typography>
          )}
        </Grid>
      </Grid>

      {/* Tabs: Description / Reviews */}
      <Box sx={{ mt: 6 }}>
        <Tabs value={tab} onChange={(_, v) => setTab(v)}>
          <Tab label="Description" />
          <Tab label="Reviews" />
        </Tabs>
        <Divider />
        <Box sx={{ pt: 3 }}>
          {tab === 0 && (
            <Typography variant="body1" color="text.secondary">
              {product.description || 'No description available.'}
            </Typography>
          )}
          {tab === 1 && <ReviewList productId={product.id} />}
        </Box>
      </Box>
    </Container>
  );
};

export default ProductDetailPage;
