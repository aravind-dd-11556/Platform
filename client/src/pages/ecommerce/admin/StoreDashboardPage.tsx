import React, { useEffect, useState } from 'react';
import {
  Container, Grid, Typography, Paper, Box, CircularProgress,
  Card, CardContent, Divider,
} from '@mui/material';
import {
  ShoppingCart, People, Inventory, TrendingUp, AttachMoney, Assignment,
} from '@mui/icons-material';
import api from '@/services/api';

const ORDER_ENTITY_ID  = parseInt(import.meta.env.VITE_ORDER_ENTITY_ID  || '15', 10);
const PRODUCT_ENTITY_ID = parseInt(import.meta.env.VITE_PRODUCT_ENTITY_ID || '13', 10);
const CUSTOMER_ENTITY_ID = parseInt(import.meta.env.VITE_CUSTOMER_ENTITY_ID || '14', 10);

interface Stats {
  totalOrders: number;
  totalRevenue: number;
  totalProducts: number;
  totalCustomers: number;
  pendingOrders: number;
  lowStockProducts: number;
}

interface RecentOrder {
  id: number;
  order_number: string;
  total_amount: number;
  order_status: string;
  createdAt: string;
}

const MetricCard: React.FC<{
  title: string; value: string | number; icon: React.ReactNode; color: string;
}> = ({ title, value, icon, color }) => (
  <Card elevation={2}>
    <CardContent>
      <Box display="flex" justifyContent="space-between" alignItems="flex-start">
        <Box>
          <Typography variant="body2" color="text.secondary" gutterBottom>{title}</Typography>
          <Typography variant="h4" fontWeight="bold">{value}</Typography>
        </Box>
        <Box sx={{ p: 1.5, borderRadius: 2, bgcolor: color, color: 'white' }}>{icon}</Box>
      </Box>
    </CardContent>
  </Card>
);

const StoreDashboardPage: React.FC = () => {
  const [stats, setStats] = useState<Stats | null>(null);
  const [recentOrders, setRecentOrders] = useState<RecentOrder[]>([]);
  const [loading, setLoading] = useState(true);

  const fmt = (n: number) =>
    new Intl.NumberFormat('en-US', { style: 'currency', currency: 'USD' }).format(n);

  useEffect(() => {
    const load = async () => {
      try {
        const [ordersRes, productsRes, customersRes] = await Promise.all([
          api.get(`/records/${ORDER_ENTITY_ID}`, { params: { page: 0, size: 100 } }),
          api.get(`/records/${PRODUCT_ENTITY_ID}`, { params: { page: 0, size: 1 } }),
          api.get(`/records/${CUSTOMER_ENTITY_ID}`, { params: { page: 0, size: 1 } }),
        ]);

        const orders: RecentOrder[] = ordersRes.data.data || [];
        const totalRevenue = orders.reduce((s: number, o: any) => s + Number(o.total_amount || 0), 0);
        const pendingOrders = orders.filter((o: any) => o.order_status === 'Pending').length;

        setStats({
          totalOrders: ordersRes.data.metadata?.pagination?.total || orders.length,
          totalRevenue,
          totalProducts: productsRes.data.metadata?.pagination?.total || 0,
          totalCustomers: customersRes.data.metadata?.pagination?.total || 0,
          pendingOrders,
          lowStockProducts: 0,
        });

        setRecentOrders(orders.slice(0, 5));
      } catch {
        // silently handle
      } finally {
        setLoading(false);
      }
    };
    load();
  }, []);

  if (loading) {
    return <Container sx={{ py: 8, textAlign: 'center' }}><CircularProgress /></Container>;
  }

  return (
    <Container maxWidth="xl" sx={{ py: 4 }}>
      <Typography variant="h4" fontWeight="bold" gutterBottom>Store Dashboard</Typography>
      <Typography variant="body2" color="text.secondary" mb={4}>
        Overview of your e-commerce store performance
      </Typography>

      {/* Metric Cards */}
      <Grid container spacing={3} mb={4}>
        <Grid item xs={12} sm={6} md={3}>
          <MetricCard
            title="Total Revenue" value={fmt(stats?.totalRevenue || 0)}
            icon={<AttachMoney />} color="#2196f3"
          />
        </Grid>
        <Grid item xs={12} sm={6} md={3}>
          <MetricCard
            title="Total Orders" value={stats?.totalOrders || 0}
            icon={<Assignment />} color="#4caf50"
          />
        </Grid>
        <Grid item xs={12} sm={6} md={3}>
          <MetricCard
            title="Products" value={stats?.totalProducts || 0}
            icon={<Inventory />} color="#ff9800"
          />
        </Grid>
        <Grid item xs={12} sm={6} md={3}>
          <MetricCard
            title="Customers" value={stats?.totalCustomers || 0}
            icon={<People />} color="#9c27b0"
          />
        </Grid>
      </Grid>

      <Grid container spacing={3}>
        {/* Recent Orders */}
        <Grid item xs={12} md={8}>
          <Paper sx={{ p: 3 }}>
            <Typography variant="h6" mb={2}>Recent Orders</Typography>
            <Divider sx={{ mb: 2 }} />
            {recentOrders.length === 0 ? (
              <Typography color="text.secondary">No orders yet</Typography>
            ) : (
              recentOrders.map((order) => (
                <Box key={order.id} display="flex" justifyContent="space-between"
                  alignItems="center" py={1} borderBottom="1px solid" borderColor="divider">
                  <Box>
                    <Typography variant="body2" fontWeight="medium">{order.order_number}</Typography>
                    <Typography variant="caption" color="text.secondary">
                      {new Date(order.createdAt).toLocaleDateString()}
                    </Typography>
                  </Box>
                  <Box textAlign="right">
                    <Typography variant="body2" fontWeight="bold">{fmt(order.total_amount)}</Typography>
                    <Typography variant="caption" color="text.secondary">{order.order_status}</Typography>
                  </Box>
                </Box>
              ))
            )}
          </Paper>
        </Grid>

        {/* Quick Stats */}
        <Grid item xs={12} md={4}>
          <Paper sx={{ p: 3 }}>
            <Typography variant="h6" mb={2}>Quick Stats</Typography>
            <Divider sx={{ mb: 2 }} />
            <Box display="flex" justifyContent="space-between" mb={2}>
              <Box display="flex" alignItems="center" gap={1}>
                <ShoppingCart color="warning" />
                <Typography variant="body2">Pending Orders</Typography>
              </Box>
              <Typography variant="h6" color="warning.main">{stats?.pendingOrders || 0}</Typography>
            </Box>
            <Box display="flex" justifyContent="space-between">
              <Box display="flex" alignItems="center" gap={1}>
                <TrendingUp color="success" />
                <Typography variant="body2">Avg Order Value</Typography>
              </Box>
              <Typography variant="h6" color="success.main">
                {stats?.totalOrders
                  ? fmt((stats.totalRevenue || 0) / stats.totalOrders)
                  : fmt(0)}
              </Typography>
            </Box>
          </Paper>
        </Grid>
      </Grid>
    </Container>
  );
};

export default StoreDashboardPage;
