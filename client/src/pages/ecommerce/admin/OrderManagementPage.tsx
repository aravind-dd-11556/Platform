import React, { useEffect, useState } from 'react';
import {
  Container, Typography, Paper, Box, TextField, InputAdornment,
  Table, TableBody, TableCell, TableContainer, TableHead, TableRow,
  TablePagination, Chip, Button, Select, MenuItem, FormControl,
  InputLabel, CircularProgress, Alert, Dialog, DialogTitle, DialogContent,
  DialogActions, Stack, Divider,
} from '@mui/material';
import { Search, FilterList } from '@mui/icons-material';
import { orderService } from '@/services/ecommerce/orderService';
import { Order, OrderStatus } from '@/types/ecommerce/order';

const STATUS_COLORS: Record<string, 'default' | 'primary' | 'success' | 'warning' | 'error'> = {
  Draft: 'default', Pending: 'warning', Paid: 'success', Processing: 'primary',
  Shipped: 'primary', Delivered: 'success', Cancelled: 'error', Refunded: 'default',
};

const ALL_STATUSES = ['Draft', 'Pending', 'Paid', 'Processing', 'Shipped', 'Delivered', 'Cancelled', 'Refunded'];

const OrderManagementPage: React.FC = () => {
  const [orders, setOrders] = useState<Order[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [page, setPage] = useState(0);
  const [total, setTotal] = useState(0);
  const [statusFilter, setStatusFilter] = useState('');
  const [search, setSearch] = useState('');
  const [selectedOrder, setSelectedOrder] = useState<Order | null>(null);
  const [updatingStatus, setUpdatingStatus] = useState(false);
  const [newStatus, setNewStatus] = useState('');
  const rowsPerPage = 20;

  const fmt = (n: number) =>
    new Intl.NumberFormat('en-US', { style: 'currency', currency: 'USD' }).format(n);

  const loadOrders = async () => {
    setLoading(true);
    try {
      const res = await orderService.getAllOrders(page, rowsPerPage, statusFilter || undefined);
      setOrders(res.orders);
      setTotal(res.totalCount);
    } catch {
      setError('Failed to load orders');
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => { loadOrders(); }, [page, statusFilter]);

  const handleUpdateStatus = async () => {
    if (!selectedOrder || !newStatus) return;
    setUpdatingStatus(true);
    try {
      await orderService.updateOrderStatus(selectedOrder.id, newStatus as OrderStatus, 'order_status');
      setSelectedOrder(null);
      await loadOrders();
    } catch {
      setError('Failed to update order status');
    } finally {
      setUpdatingStatus(false);
    }
  };

  const filtered = search
    ? orders.filter((o) => o.orderNumber?.toLowerCase().includes(search.toLowerCase()))
    : orders;

  return (
    <Container maxWidth="xl" sx={{ py: 4 }}>
      <Typography variant="h4" fontWeight="bold" mb={3}>Order Management</Typography>

      {error && <Alert severity="error" sx={{ mb: 2 }}>{error}</Alert>}

      {/* Filters */}
      <Paper sx={{ p: 2, mb: 2 }}>
        <Box display="flex" gap={2} flexWrap="wrap">
          <TextField
            size="small" placeholder="Search by order number..."
            value={search} onChange={(e) => setSearch(e.target.value)}
            InputProps={{ startAdornment: <InputAdornment position="start"><Search /></InputAdornment> }}
            sx={{ flex: 1, minWidth: 200 }}
          />
          <FormControl size="small" sx={{ minWidth: 160 }}>
            <InputLabel>Status Filter</InputLabel>
            <Select value={statusFilter} label="Status Filter" onChange={(e) => setStatusFilter(e.target.value)}>
              <MenuItem value="">All</MenuItem>
              {ALL_STATUSES.map((s) => <MenuItem key={s} value={s}>{s}</MenuItem>)}
            </Select>
          </FormControl>
          <Button startIcon={<FilterList />} variant="outlined" onClick={loadOrders}>Refresh</Button>
        </Box>
      </Paper>

      <TableContainer component={Paper}>
        <Table size="small">
          <TableHead>
            <TableRow>
              <TableCell>Order #</TableCell>
              <TableCell>Date</TableCell>
              <TableCell>Customer</TableCell>
              <TableCell>Items</TableCell>
              <TableCell>Total</TableCell>
              <TableCell>Status</TableCell>
              <TableCell>Payment</TableCell>
              <TableCell align="right">Actions</TableCell>
            </TableRow>
          </TableHead>
          <TableBody>
            {loading ? (
              <TableRow><TableCell colSpan={8} align="center"><CircularProgress size={24} /></TableCell></TableRow>
            ) : filtered.map((order) => (
              <TableRow key={order.id} hover>
                <TableCell><strong>{order.orderNumber}</strong></TableCell>
                <TableCell>
                  <Typography variant="caption">
                    {new Date(order.orderedAt || order.createdAt).toLocaleDateString()}
                  </Typography>
                </TableCell>
                <TableCell>
                  <Typography variant="caption">{(order.customer as any)?.name || `#${order.customerId}`}</Typography>
                </TableCell>
                <TableCell>{order.items?.length ?? 0}</TableCell>
                <TableCell>{fmt(order.totalAmount)}</TableCell>
                <TableCell>
                  <Chip label={order.orderStatus} color={STATUS_COLORS[order.orderStatus] || 'default'} size="small" />
                </TableCell>
                <TableCell>
                  <Chip label={order.paymentStatus} variant="outlined" size="small" />
                </TableCell>
                <TableCell align="right">
                  <Button size="small" onClick={() => { setSelectedOrder(order); setNewStatus(order.orderStatus); }}>
                    Update
                  </Button>
                </TableCell>
              </TableRow>
            ))}
          </TableBody>
        </Table>
        <TablePagination
          component="div" count={total} page={page} rowsPerPage={rowsPerPage}
          rowsPerPageOptions={[20]} onPageChange={(_, p) => setPage(p)}
        />
      </TableContainer>

      {/* Update Status Dialog */}
      <Dialog open={!!selectedOrder} onClose={() => setSelectedOrder(null)} maxWidth="sm" fullWidth>
        <DialogTitle>Update Order #{selectedOrder?.orderNumber}</DialogTitle>
        <DialogContent>
          <Stack spacing={2} sx={{ mt: 2 }}>
            <Box>
              <Typography variant="body2" color="text.secondary">Customer</Typography>
              <Typography variant="body1">{(selectedOrder?.customer as any)?.name || `#${selectedOrder?.customerId}`}</Typography>
            </Box>
            <Box>
              <Typography variant="body2" color="text.secondary">Total</Typography>
              <Typography variant="body1">{fmt(selectedOrder?.totalAmount || 0)}</Typography>
            </Box>
            <Divider />
            <FormControl fullWidth size="small">
              <InputLabel>Order Status</InputLabel>
              <Select value={newStatus} label="Order Status" onChange={(e) => setNewStatus(e.target.value)}>
                {ALL_STATUSES.map((s) => <MenuItem key={s} value={s}>{s}</MenuItem>)}
              </Select>
            </FormControl>
          </Stack>
        </DialogContent>
        <DialogActions>
          <Button onClick={() => setSelectedOrder(null)}>Cancel</Button>
          <Button variant="contained" onClick={handleUpdateStatus} disabled={updatingStatus}>
            {updatingStatus ? 'Updating...' : 'Update Status'}
          </Button>
        </DialogActions>
      </Dialog>
    </Container>
  );
};

export default OrderManagementPage;
