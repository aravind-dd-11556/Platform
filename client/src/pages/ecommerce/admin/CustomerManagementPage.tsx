import React, { useEffect, useState } from 'react';
import {
  Container, Typography, Paper, Box, TextField, InputAdornment,
  Table, TableBody, TableCell, TableContainer, TableHead, TableRow,
  TablePagination, Chip, CircularProgress, Alert,
} from '@mui/material';
import { Search } from '@mui/icons-material';
import api from '@/services/api';

const CUSTOMER_ENTITY_ID = parseInt(import.meta.env.VITE_CUSTOMER_ENTITY_ID || '14', 10);

interface Customer {
  id: number;
  customer_type?: string;
  phone?: string;
  loyalty_points?: number;
  total_orders?: number;
  total_spent?: number;
  last_order_date?: string;
  createdAt: string;
  [key: string]: any;
}

const TYPE_COLORS: Record<string, 'default' | 'primary' | 'warning'> = {
  Retail: 'default', Wholesale: 'primary', VIP: 'warning',
};

const CustomerManagementPage: React.FC = () => {
  const [customers, setCustomers] = useState<Customer[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [search, setSearch] = useState('');
  const [page, setPage] = useState(0);
  const [total, setTotal] = useState(0);
  const rowsPerPage = 20;

  const fmt = (n: number) =>
    new Intl.NumberFormat('en-US', { style: 'currency', currency: 'USD' }).format(n);

  const loadCustomers = async () => {
    setLoading(true);
    try {
      const response = await api.get(`/records/${CUSTOMER_ENTITY_ID}`, {
        params: {
          page,
          size: rowsPerPage,
          sortBy: 'createdAt',
          sortDir: 'DESC',
        },
      });
      setCustomers(response.data.data || []);
      setTotal(response.data.metadata?.pagination?.total || 0);
    } catch {
      setError('Failed to load customers');
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => { loadCustomers(); }, [page]);

  const filtered = search
    ? customers.filter((c) =>
        JSON.stringify(c).toLowerCase().includes(search.toLowerCase()))
    : customers;

  return (
    <Container maxWidth="xl" sx={{ py: 4 }}>
      <Typography variant="h4" fontWeight="bold" mb={3}>Customer Management</Typography>

      {error && <Alert severity="error" sx={{ mb: 2 }}>{error}</Alert>}

      <Paper sx={{ p: 2, mb: 2 }}>
        <TextField
          fullWidth size="small" placeholder="Search customers..."
          value={search} onChange={(e) => setSearch(e.target.value)}
          InputProps={{ startAdornment: <InputAdornment position="start"><Search /></InputAdornment> }}
        />
      </Paper>

      <TableContainer component={Paper}>
        <Table size="small">
          <TableHead>
            <TableRow>
              <TableCell>ID</TableCell>
              <TableCell>Type</TableCell>
              <TableCell>Phone</TableCell>
              <TableCell>Loyalty Points</TableCell>
              <TableCell>Total Orders</TableCell>
              <TableCell>Total Spent</TableCell>
              <TableCell>Last Order</TableCell>
              <TableCell>Joined</TableCell>
            </TableRow>
          </TableHead>
          <TableBody>
            {loading ? (
              <TableRow><TableCell colSpan={8} align="center"><CircularProgress size={24} /></TableCell></TableRow>
            ) : filtered.map((c) => (
              <TableRow key={c.id} hover>
                <TableCell>{c.id}</TableCell>
                <TableCell>
                  {c.customer_type && (
                    <Chip label={c.customer_type} color={TYPE_COLORS[c.customer_type] || 'default'} size="small" />
                  )}
                </TableCell>
                <TableCell>{c.phone || '-'}</TableCell>
                <TableCell>{c.loyalty_points || 0}</TableCell>
                <TableCell>{c.total_orders || 0}</TableCell>
                <TableCell>{fmt(c.total_spent || 0)}</TableCell>
                <TableCell>
                  {c.last_order_date
                    ? new Date(c.last_order_date).toLocaleDateString()
                    : '-'}
                </TableCell>
                <TableCell>
                  <Typography variant="caption">
                    {new Date(c.createdAt).toLocaleDateString()}
                  </Typography>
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
    </Container>
  );
};

export default CustomerManagementPage;
