import React, { useEffect, useState } from 'react';
import {
  Container, Typography, Paper, Box, Button, TextField, InputAdornment,
  Table, TableBody, TableCell, TableContainer, TableHead, TableRow,
  TablePagination, Chip, IconButton, Dialog, DialogTitle, DialogContent,
  DialogActions, Grid, MenuItem, CircularProgress, Alert,
} from '@mui/material';
import { Add, Search, Edit, Delete, Visibility } from '@mui/icons-material';
import { useAppDispatch, useAppSelector } from '@/store/hooks';
import { fetchProducts } from '@/store/ecommerce/productSlice';
import { productService } from '@/services/ecommerce/productService';
import { Product } from '@/types/ecommerce/product';
import PriceDisplay from '@/components/ecommerce/common/PriceDisplay';
import StockBadge from '@/components/ecommerce/common/StockBadge';

const ProductManagementPage: React.FC = () => {
  const dispatch = useAppDispatch();
  const { products, loading } = useAppSelector((state) => state.product);
  const [search, setSearch] = useState('');
  const [page, setPage] = useState(0);
  const [rowsPerPage] = useState(20);
  const [editProduct, setEditProduct] = useState<Partial<Product> | null>(null);
  const [dialogOpen, setDialogOpen] = useState(false);
  const [saving, setSaving] = useState(false);
  const [error, setError] = useState('');
  const [success, setSuccess] = useState('');

  useEffect(() => {
    dispatch(fetchProducts({ page, pageSize: rowsPerPage, filters: {} }));
  }, [dispatch, page]);

  const handleSearch = () => {
    dispatch(fetchProducts({ page: 0, pageSize: rowsPerPage, filters: { searchQuery: search } }));
  };

  const handleOpenCreate = () => {
    setEditProduct({ name: '', sku: '', price: 0, stockQuantity: 0, isActive: true });
    setDialogOpen(true);
  };

  const handleOpenEdit = (product: Product) => {
    setEditProduct({ ...product });
    setDialogOpen(true);
  };

  const handleSave = async () => {
    if (!editProduct) return;
    setSaving(true);
    setError('');
    try {
      if ((editProduct as Product).id) {
        await productService.updateProduct((editProduct as Product).id, editProduct);
        setSuccess('Product updated successfully');
      } else {
        await productService.createProduct(editProduct);
        setSuccess('Product created successfully');
      }
      setDialogOpen(false);
      dispatch(fetchProducts({ page, pageSize: rowsPerPage, filters: {} }));
      setTimeout(() => setSuccess(''), 3000);
    } catch (err: any) {
      setError((err as { message?: string })?.message || 'Failed to save product');
    } finally {
      setSaving(false);
    }
  };

  const handleDelete = async (id: number) => {
    if (!window.confirm('Delete this product?')) return;
    try {
      await productService.deleteProduct(id);
      dispatch(fetchProducts({ page, pageSize: rowsPerPage, filters: {} }));
    } catch {
      setError('Failed to delete product');
    }
  };

  return (
    <Container maxWidth="xl" sx={{ py: 4 }}>
      <Box display="flex" justifyContent="space-between" alignItems="center" mb={3}>
        <Typography variant="h4" fontWeight="bold">Product Management</Typography>
        <Button variant="contained" startIcon={<Add />} onClick={handleOpenCreate}>Add Product</Button>
      </Box>

      {error && <Alert severity="error" sx={{ mb: 2 }}>{error}</Alert>}
      {success && <Alert severity="success" sx={{ mb: 2 }}>{success}</Alert>}

      <Paper sx={{ p: 2, mb: 2 }}>
        <Box display="flex" gap={2}>
          <TextField
            size="small" placeholder="Search products..."
            value={search} onChange={(e) => setSearch(e.target.value)}
            onKeyDown={(e) => e.key === 'Enter' && handleSearch()}
            InputProps={{ startAdornment: <InputAdornment position="start"><Search /></InputAdornment> }}
            sx={{ flex: 1 }}
          />
          <Button variant="outlined" onClick={handleSearch}>Search</Button>
        </Box>
      </Paper>

      <TableContainer component={Paper}>
        <Table size="small">
          <TableHead>
            <TableRow>
              <TableCell>SKU</TableCell>
              <TableCell>Name</TableCell>
              <TableCell>Price</TableCell>
              <TableCell>Stock</TableCell>
              <TableCell>Status</TableCell>
              <TableCell>Featured</TableCell>
              <TableCell align="right">Actions</TableCell>
            </TableRow>
          </TableHead>
          <TableBody>
            {loading ? (
              <TableRow><TableCell colSpan={7} align="center"><CircularProgress size={24} /></TableCell></TableRow>
            ) : products.map((p: Product) => (
              <TableRow key={p.id} hover>
                <TableCell><Typography variant="caption">{p.sku}</Typography></TableCell>
                <TableCell><Typography variant="body2" fontWeight="medium">{p.name}</Typography></TableCell>
                <TableCell><PriceDisplay price={p.price} compareAtPrice={p.compareAtPrice} size="small" /></TableCell>
                <TableCell><StockBadge stockQuantity={p.stockQuantity} /></TableCell>
                <TableCell>
                  <Chip label={p.isActive ? 'Active' : 'Inactive'} color={p.isActive ? 'success' : 'default'} size="small" />
                </TableCell>
                <TableCell>
                  {p.isFeatured && <Chip label="Featured" color="primary" size="small" />}
                </TableCell>
                <TableCell align="right">
                  <IconButton size="small" onClick={() => handleOpenEdit(p)}><Edit fontSize="small" /></IconButton>
                  <IconButton size="small" color="error" onClick={() => handleDelete(p.id)}><Delete fontSize="small" /></IconButton>
                </TableCell>
              </TableRow>
            ))}
          </TableBody>
        </Table>
        <TablePagination
          component="div" count={-1} page={page} rowsPerPage={rowsPerPage}
          rowsPerPageOptions={[20]} onPageChange={(_, p) => setPage(p)}
          labelDisplayedRows={({ from, to }) => `${from}–${to}`}
        />
      </TableContainer>

      {/* Create/Edit Dialog */}
      <Dialog open={dialogOpen} onClose={() => setDialogOpen(false)} maxWidth="md" fullWidth>
        <DialogTitle>{(editProduct as Product)?.id ? 'Edit Product' : 'Add Product'}</DialogTitle>
        <DialogContent>
          <Grid container spacing={2} sx={{ mt: 1 }}>
            {[
              { key: 'sku', label: 'SKU', required: true },
              { key: 'name', label: 'Product Name', required: true },
              { key: 'brand', label: 'Brand' },
              { key: 'slug', label: 'Slug' },
            ].map(({ key, label, required }) => (
              <Grid item xs={12} sm={6} key={key}>
                <TextField
                  fullWidth size="small" label={label} required={required}
                  value={(editProduct as any)?.[key] || ''}
                  onChange={(e) => setEditProduct((p) => ({ ...p, [key]: e.target.value }))}
                />
              </Grid>
            ))}
            <Grid item xs={12} sm={6}>
              <TextField
                fullWidth size="small" type="number" label="Price" required
                value={editProduct?.price || ''} inputProps={{ step: '0.01' }}
                onChange={(e) => setEditProduct((p) => ({ ...p, price: parseFloat(e.target.value) }))}
              />
            </Grid>
            <Grid item xs={12} sm={6}>
              <TextField
                fullWidth size="small" type="number" label="Compare At Price"
                value={editProduct?.compareAtPrice || ''} inputProps={{ step: '0.01' }}
                onChange={(e) => setEditProduct((p) => ({ ...p, compareAtPrice: parseFloat(e.target.value) }))}
              />
            </Grid>
            <Grid item xs={12} sm={6}>
              <TextField
                fullWidth size="small" type="number" label="Stock Quantity" required
                value={editProduct?.stockQuantity || ''}
                onChange={(e) => setEditProduct((p) => ({ ...p, stockQuantity: parseInt(e.target.value) }))}
              />
            </Grid>
            <Grid item xs={12} sm={6}>
              <TextField
                fullWidth size="small" select label="Status"
                value={editProduct?.isActive ? 'active' : 'inactive'}
                onChange={(e) => setEditProduct((p) => ({ ...p, isActive: e.target.value === 'active' }))}
              >
                <MenuItem value="active">Active</MenuItem>
                <MenuItem value="inactive">Inactive</MenuItem>
              </TextField>
            </Grid>
            <Grid item xs={12}>
              <TextField
                fullWidth size="small" multiline rows={3} label="Description"
                value={(editProduct as any)?.description || ''}
                onChange={(e) => setEditProduct((p) => ({ ...p, description: e.target.value }))}
              />
            </Grid>
          </Grid>
          {error && <Alert severity="error" sx={{ mt: 2 }}>{error}</Alert>}
        </DialogContent>
        <DialogActions>
          <Button onClick={() => setDialogOpen(false)}>Cancel</Button>
          <Button variant="contained" onClick={handleSave} disabled={saving}>
            {saving ? 'Saving...' : 'Save'}
          </Button>
        </DialogActions>
      </Dialog>
    </Container>
  );
};

export default ProductManagementPage;
