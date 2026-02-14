import React, { useEffect } from 'react';
import { useParams, useNavigate } from 'react-router-dom';
import {
  Container, Typography, Grid, Box, Breadcrumbs, Link, CircularProgress,
} from '@mui/material';
import { useAppDispatch, useAppSelector } from '@/store/hooks';
import { fetchProducts, fetchCategories, setFilters } from '@/store/ecommerce/productSlice';
import { ProductGrid } from '@/components/ecommerce/product/ProductGrid';
import { ProductFilters } from '@/components/ecommerce/product/ProductFilters';

const CategoryPage: React.FC = () => {
  const { categoryId } = useParams<{ categoryId: string }>();
  const navigate = useNavigate();
  const dispatch = useAppDispatch();
  const { products, loading, categories } = useAppSelector((state) => state.product);

  const category = categories?.find((c: any) => c.id === Number(categoryId));

  useEffect(() => {
    if (categoryId) {
      dispatch(setFilters({ categoryId: Number(categoryId) }));
      dispatch(fetchProducts({ page: 0, pageSize: 20, filters: { categoryId: Number(categoryId) } }));
    }
    dispatch(fetchCategories());
  }, [dispatch, categoryId]);

  return (
    <Container maxWidth="xl" sx={{ py: 4 }}>
      {/* Breadcrumbs */}
      <Breadcrumbs sx={{ mb: 2 }}>
        <Link color="inherit" sx={{ cursor: 'pointer' }} onClick={() => navigate('/store')}>Shop</Link>
        <Typography color="text.primary">{category?.name || 'Category'}</Typography>
      </Breadcrumbs>

      <Typography variant="h4" fontWeight="bold" gutterBottom>
        {category?.name || 'Category'}
      </Typography>
      {category?.description && (
        <Typography color="text.secondary" mb={3}>{category.description}</Typography>
      )}

      <Grid container spacing={3}>
        <Grid item xs={12} md={3}>
          <ProductFilters />
        </Grid>
        <Grid item xs={12} md={9}>
          {loading ? (
            <Box textAlign="center" py={8}><CircularProgress /></Box>
          ) : (
            <>
              <Typography variant="body2" color="text.secondary" mb={2}>
                {products.length} product(s) found
              </Typography>
              <ProductGrid products={products} loading={loading} />
            </>
          )}
        </Grid>
      </Grid>
    </Container>
  );
};

export default CategoryPage;
