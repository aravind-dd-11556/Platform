import React, { useEffect, useState } from 'react';
import {
  Container, Typography, Paper, Box, TextField, InputAdornment,
  Table, TableBody, TableCell, TableContainer, TableHead, TableRow,
  TablePagination, LinearProgress, Button, Dialog, DialogTitle,
  DialogContent, DialogActions, Alert, CircularProgress,
} from '@mui/material';
import { Search, Inventory as InventoryIcon } from '@mui/icons-material';
import { useAppDispatch, useAppSelector } from '@/store/hooks';
import { fetchProducts } from '@/store/ecommerce/productSlice';
import { productService } from '@/services/ecommerce/productService';
import { Product } from '@/types/ecommerce/product';
import StockBadge from '@/components/ecommerce/common/StockBadge';

const InventoryPage: React.FC = () => {
  const dispatch = useAppDispatch();
  const { products, loading } = useAppSelector((state) => state.product);
  const [search, setSearch] = useState('');
  const [page, setPage] = useState(0);
  const rowsPerPage = 20;
  const [adjustProduct, setAdjustProduct] = useState<Product | null>(null);
  const [newQty, setNewQty] = useState('');
  const [saving, setSaving] = useState(false);
  const [error, setError] = useState('');
  const [success, setSuccess] = useState('');

  useEffect(() => {
    dispatch(fetchProducts({ page, pageSize: rowsPerPage, filters: {} }));
  }, [dispatch, page]);

  const filtered = search
    ? products.filter((p: Product) =>
        p.name?.toLowerCase().includes(search.toLowerCase()) ||
        p.sku?.toLowerCase().includes(search.toLowerCase()))
    : products;

  const lowStock = filtered.filter((p: Product) => p.stockQuantity <= (p.lowStockThreshold ?? 10) && p.stockQuantity > 0);
  const outOfStock = filtered.filter((p: Product) => p.stockQuantity === 0);

  const handleAdjust = async () => {
    if (!adjustProduct || !newQty) return;
    setSaving(true);
    try {
      await productService.updateProduct(adjustProduct.id, { stockQuantity: parseInt(newQty) });
      setAdjustProduct(null);
      dispatch(fetchProducts({ page, pageSize: rowsPerPage, filters: {} }));
      setSuccess('Stock updated successfully');
      setTimeout(() => setSuccess(''), 3000);
    } catch {
      setError('Failed to update stock');
    } finally {
      setSaving(false);
    }
  };

  return (
    <Container maxWidth="xl" sx={{ py: 4 }}>
      <Box display="flex" justifyContent="space-between" alignItems="center" mb={3}>
        <Typography variant="h4" fontWeight="bold">Inventory Management</Typography>
      </Box>

      {/* Summary Cards */}
      <Box display="flex" gap={2} mb={3} flexWrap="wrap">
        {[
          { label: 'Total Products', value: filtered.length, color: '#2196f3' },
          { label: 'Low Stock', value: lowStock.length, color: '#ff9800' },
          { label: 'Out of Stock', value: outOfStock.length, color: '#f44336' },
        ].map((item) => (
          <Paper key={item.label} sx={{ p: 2, flex: '1 1 150px', textAlign: 'center', borderTop: `4px solid ${item.color}` }}>
            <Typography variant="h5" fontWeight="bold" sx={{ color: item.color }}>{item.value}</Typography>
            <Typography variant="body2" color="text.secondary">{item.label}</Typography>
          </Paper>
        ))}
      </Box>

      {error && <Alert severity="error" sx={{ mb: 2 }}>{error}</Alert>}
      {success && <Alert severity="success" sx={{ mb: 2 }}>{success}</Alert>}

      <Paper sx={{ p: 2, mb: 2 }}>
        <TextField
          fullWidth size="small" placeholder="Search by name or SKU..."
          value={search} onChange={(e) => setSearch(e.target.value)}
          InputProps={{ startAdornment: <InputAdornment position="start"><Search /></InputAdornment> }}
        />
      </Paper>

      <TableContainer component={Paper}>
        <Table size="small">
          <TableHead>
            <TableRow>
              <TableCell>SKU</TableCell>
              <TableCell>Product Name</TableCell>
              <TableCell>Stock</TableCell>
              <TableCell sx={{ width: 200 }}>Stock Level</TableCell>
              <TableCell>Threshold</TableCell>
              <TableCell>Status</TableCell>
              <TableCell align="right">Adjust</TableCell>
            </TableRow>
          </TableHead>
          <TableBody>
            {loading ? (
              <TableRow><TableCell colSpan={7} align="center"><CircularProgress size={24} /></TableCell></TableRow>
            ) : filtered.map((p: Product) => {
              const threshold = p.lowStockThreshold ?? 10;
              const pct = Math.min(100, (p.stockQuantity / Math.max(threshold * 2, 1)) * 100);
              return (
                <TableRow key={p.id} hover sx={{
                  bgcolor: p.stockQuantity === 0 ? 'error.lighter' :
                           p.stockQuantity <= threshold ? 'warning.lighter' : undefined,
                }}>
                  <TableCell><Typography variant="caption">{p.sku}</Typography></TableCell>
                  <TableCell>{p.name}</TableCell>
                  <TableCell><Typography fontWeight="bold">{p.stockQuantity}</Typography></TableCell>
                  <TableCell>
                    <LinearProgress
                      variant="determinate" value={pct}
                      color={p.stockQuantity === 0 ? 'error' : p.stockQuantity <= threshold ? 'warning' : 'success'}
                      sx={{ height: 8, borderRadius: 4 }}
                    />
                  </TableCell>
                  <TableCell>{threshold}</TableCell>
                  <TableCell><StockBadge stockQuantity={p.stockQuantity} lowStockThreshold={threshold} /></TableCell>
                  <TableCell align="right">
                    <Button size="small" startIcon={<InventoryIcon />}
                      onClick={() => { setAdjustProduct(p); setNewQty(String(p.stockQuantity)); }}>
                      Adjust
                    </Button>
                  </TableCell>
                </TableRow>
              );
            })}
          </TableBody>
        </Table>
        <TablePagination
          component="div" count={-1} page={page} rowsPerPage={rowsPerPage}
          rowsPerPageOptions={[20]} onPageChange={(_, p) => setPage(p)}
          labelDisplayedRows={({ from, to }) => `${from}–${to}`}
        />
      </TableContainer>

      {/* Stock Adjustment Dialog */}
      <Dialog open={!!adjustProduct} onClose={() => setAdjustProduct(null)} maxWidth="xs" fullWidth>
        <DialogTitle>Adjust Stock: {adjustProduct?.name}</DialogTitle>
        <DialogContent>
          <Typography variant="body2" color="text.secondary" mb={2}>
            Current stock: {adjustProduct?.stockQuantity}
          </Typography>
          <TextField
            fullWidth type="number" label="New Quantity"
            value={newQty} onChange={(e) => setNewQty(e.target.value)}
            inputProps={{ min: 0 }}
          />
        </DialogContent>
        <DialogActions>
          <Button onClick={() => setAdjustProduct(null)}>Cancel</Button>
          <Button variant="contained" onClick={handleAdjust} disabled={saving}>
            {saving ? 'Saving...' : 'Update Stock'}
          </Button>
        </DialogActions>
      </Dialog>
    </Container>
  );
};

export default InventoryPage;
