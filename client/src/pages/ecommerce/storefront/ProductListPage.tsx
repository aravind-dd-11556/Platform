// ProductListPage - Main storefront

import React, { useEffect } from 'react';
import { Container, Grid, Typography, TextField, InputAdornment } from '@mui/material';
import { Search } from '@mui/icons-material';
import { ProductGrid } from '@/components/ecommerce/product/ProductGrid';
import { ProductFilters } from '@/components/ecommerce/product/ProductFilters';
import { useAppSelector, useAppDispatch } from '@/store/hooks';
import { fetchProducts, searchProducts, fetchCategories } from '@/store/ecommerce/productSlice';

const ProductListPage: React.FC = () => {
  const dispatch = useAppDispatch();
  const { products, loading, filters } = useAppSelector((state) => state.product);
  const [searchQuery, setSearchQuery] = React.useState('');

  useEffect(() => {
    dispatch(fetchProducts({ page: 0, pageSize: 20, filters }));
    dispatch(fetchCategories());
  }, [dispatch, filters]);

  const handleSearch = (event: React.ChangeEvent<HTMLInputElement>) => {
    const query = event.target.value;
    setSearchQuery(query);
    if (query.length > 2) {
      dispatch(searchProducts(query));
    } else if (query.length === 0) {
      dispatch(fetchProducts({ page: 0, pageSize: 20, filters }));
    }
  };

  return (
    <Container maxWidth="xl" sx={{ py: 4 }}>
      <Typography variant="h4" gutterBottom>
        Shop Products
      </Typography>

      <TextField
        fullWidth
        placeholder="Search products..."
        value={searchQuery}
        onChange={handleSearch}
        InputProps={{
          startAdornment: (
            <InputAdornment position="start">
              <Search />
            </InputAdornment>
          ),
        }}
        sx={{ mb: 3 }}
      />

      <Grid container spacing={3}>
        <Grid item xs={12} md={3}>
          <ProductFilters />
        </Grid>
        <Grid item xs={12} md={9}>
          <ProductGrid products={products} loading={loading} />
        </Grid>
      </Grid>
    </Container>
  );
};

export default ProductListPage;
