import React, { useEffect, useState } from 'react';
import { useNavigate } from 'react-router-dom';
import {
  Container, Typography, Table, TableBody, TableCell, TableContainer,
  TableHead, TableRow, Paper, Chip, Button, CircularProgress,
  Alert, Box, TablePagination,
} from '@mui/material';
import { Visibility } from '@mui/icons-material';
import { useAppSelector } from '@/store/hooks';
import { orderService } from '@/services/ecommerce/orderService';
import { Order, OrderStatus } from '@/types/ecommerce/order';

const STATUS_COLORS: Record<OrderStatus, 'default' | 'primary' | 'success' | 'warning' | 'error'> = {
  Pending: 'warning',
  Processing: 'primary',
  Shipped: 'primary',
  Delivered: 'success',
  Cancelled: 'error',
  Refunded: 'default',
};

const OrderHistoryPage: React.FC = () => {
  const navigate = useNavigate();
  const { user } = useAppSelector((state) => state.auth);

  const [orders, setOrders] = useState<Order[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [page, setPage] = useState(0);
  const [total, setTotal] = useState(0);
  const rowsPerPage = 10;

  const fmt = (n: number) =>
    new Intl.NumberFormat('en-US', { style: 'currency', currency: 'USD' }).format(n);

  useEffect(() => {
    if (!user?.id) return;
    setLoading(true);
    orderService.getMyOrders(page, rowsPerPage)
      .then((res) => {
        setOrders(res.orders);
        setTotal(res.totalCount);
      })
      .catch(() => setError('Failed to load orders'))
      .finally(() => setLoading(false));
  }, [user, page]);

  return (
    <Container maxWidth="lg" sx={{ py: 4 }}>
      <Typography variant="h4" fontWeight="bold" gutterBottom>My Orders</Typography>

      {error && <Alert severity="error" sx={{ mb: 2 }}>{error}</Alert>}

      {loading ? (
        <Box textAlign="center" py={8}><CircularProgress /></Box>
      ) : orders.length === 0 ? (
        <Paper sx={{ p: 4, textAlign: 'center' }}>
          <Typography color="text.secondary" mb={2}>You haven't placed any orders yet.</Typography>
          <Button variant="contained" onClick={() => navigate('/store')}>Start Shopping</Button>
        </Paper>
      ) : (
        <Paper>
          <TableContainer>
            <Table>
              <TableHead>
                <TableRow>
                  <TableCell>Order #</TableCell>
                  <TableCell>Date</TableCell>
                  <TableCell>Items</TableCell>
                  <TableCell>Total</TableCell>
                  <TableCell>Status</TableCell>
                  <TableCell>Payment</TableCell>
                  <TableCell align="right">Actions</TableCell>
                </TableRow>
              </TableHead>
              <TableBody>
                {orders.map((order) => (
                  <TableRow key={order.id} hover>
                    <TableCell><strong>{order.orderNumber}</strong></TableCell>
                    <TableCell>
                      {order.orderedAt
                        ? new Date(order.orderedAt).toLocaleDateString()
                        : new Date(order.createdAt).toLocaleDateString()}
                    </TableCell>
                    <TableCell>{order.items?.length ?? 0} item(s)</TableCell>
                    <TableCell>{fmt(order.totalAmount)}</TableCell>
                    <TableCell>
                      <Chip
                        label={order.orderStatus}
                        color={STATUS_COLORS[order.orderStatus] || 'default'}
                        size="small"
                      />
                    </TableCell>
                    <TableCell>
                      <Chip label={order.paymentStatus} variant="outlined" size="small" />
                    </TableCell>
                    <TableCell align="right">
                      <Button
                        size="small" startIcon={<Visibility />}
                        onClick={() => navigate(`/store/orders/${order.id}`)}
                      >
                        View
                      </Button>
                    </TableCell>
                  </TableRow>
                ))}
              </TableBody>
            </Table>
          </TableContainer>
          <TablePagination
            component="div"
            count={total}
            page={page}
            rowsPerPage={rowsPerPage}
            rowsPerPageOptions={[10]}
            onPageChange={(_, p) => setPage(p)}
          />
        </Paper>
      )}
    </Container>
  );
};

export default OrderHistoryPage;
