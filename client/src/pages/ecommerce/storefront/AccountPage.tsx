import React, { useState } from 'react';
import {
  Container, Grid, Typography, Paper, Box, Tabs, Tab, Avatar,
  List, ListItem, ListItemIcon, ListItemText, Divider, Button, TextField, Alert,
} from '@mui/material';
import {
  Person, ShoppingBag, LocationOn, Security, Edit, Save,
} from '@mui/icons-material';
import { useAppSelector } from '@/store/hooks';
import { useNavigate } from 'react-router-dom';

const AccountPage: React.FC = () => {
  const navigate = useNavigate();
  const { user } = useAppSelector((state) => state.auth);
  const [tab, setTab] = useState(0);
  const [editing, setEditing] = useState(false);
  const [saveSuccess, setSaveSuccess] = useState(false);

  const [form, setForm] = useState({
    firstName: (user as any)?.firstName || '',
    lastName: (user as any)?.lastName || '',
    email: user?.email || '',
    phone: '',
  });

  const handleSave = () => {
    // In a real app, call user update API
    setSaveSuccess(true);
    setEditing(false);
    setTimeout(() => setSaveSuccess(false), 3000);
  };

  const initials = user?.email?.charAt(0).toUpperCase() || 'U';

  return (
    <Container maxWidth="lg" sx={{ py: 4 }}>
      <Typography variant="h4" fontWeight="bold" gutterBottom>My Account</Typography>

      <Grid container spacing={3}>
        {/* Sidebar */}
        <Grid item xs={12} md={3}>
          <Paper sx={{ p: 3, textAlign: 'center', mb: 2 }}>
            <Avatar sx={{ width: 80, height: 80, mx: 'auto', mb: 2, bgcolor: 'primary.main', fontSize: 32 }}>
              {initials}
            </Avatar>
            <Typography variant="subtitle1" fontWeight="bold">{user?.email}</Typography>
            <Typography variant="caption" color="text.secondary">Customer</Typography>
          </Paper>
          <Paper>
            <List disablePadding>
              {[
                { icon: <Person />, label: 'Profile', tab: 0 },
                { icon: <ShoppingBag />, label: 'My Orders', tab: 1 },
                { icon: <LocationOn />, label: 'Addresses', tab: 2 },
                { icon: <Security />, label: 'Security', tab: 3 },
              ].map((item) => (
                <React.Fragment key={item.tab}>
                  <ListItem
                    button selected={tab === item.tab}
                    onClick={() => setTab(item.tab)}
                    sx={{ borderRadius: 1 }}
                  >
                    <ListItemIcon sx={{ minWidth: 36 }}>{item.icon}</ListItemIcon>
                    <ListItemText primary={item.label} />
                  </ListItem>
                  <Divider />
                </React.Fragment>
              ))}
            </List>
          </Paper>
        </Grid>

        {/* Content */}
        <Grid item xs={12} md={9}>
          <Paper sx={{ p: 3 }}>
            {/* Profile Tab */}
            {tab === 0 && (
              <Box>
                <Box display="flex" justifyContent="space-between" alignItems="center" mb={3}>
                  <Typography variant="h6">Profile Information</Typography>
                  {!editing ? (
                    <Button startIcon={<Edit />} onClick={() => setEditing(true)}>Edit</Button>
                  ) : (
                    <Button startIcon={<Save />} variant="contained" onClick={handleSave}>Save</Button>
                  )}
                </Box>
                {saveSuccess && <Alert severity="success" sx={{ mb: 2 }}>Profile updated successfully!</Alert>}
                <Grid container spacing={2}>
                  {['firstName', 'lastName'].map((k) => (
                    <Grid item xs={12} sm={6} key={k}>
                      <TextField
                        fullWidth
                        label={k === 'firstName' ? 'First Name' : 'Last Name'}
                        value={(form as any)[k]}
                        onChange={(e) => setForm((f) => ({ ...f, [k]: e.target.value }))}
                        disabled={!editing}
                        size="small"
                      />
                    </Grid>
                  ))}
                  <Grid item xs={12} sm={6}>
                    <TextField fullWidth label="Email" value={form.email} disabled size="small" />
                  </Grid>
                  <Grid item xs={12} sm={6}>
                    <TextField
                      fullWidth label="Phone" value={form.phone}
                      onChange={(e) => setForm((f) => ({ ...f, phone: e.target.value }))}
                      disabled={!editing} size="small"
                    />
                  </Grid>
                </Grid>
              </Box>
            )}

            {/* Orders Tab */}
            {tab === 1 && (
              <Box>
                <Typography variant="h6" mb={2}>My Orders</Typography>
                <Button variant="contained" onClick={() => navigate('/store/orders')}>
                  View Order History
                </Button>
              </Box>
            )}

            {/* Addresses Tab */}
            {tab === 2 && (
              <Box>
                <Typography variant="h6" mb={2}>Saved Addresses</Typography>
                <Typography color="text.secondary">
                  Address management will be available after placing your first order.
                </Typography>
              </Box>
            )}

            {/* Security Tab */}
            {tab === 3 && (
              <Box>
                <Typography variant="h6" mb={2}>Security</Typography>
                <Button variant="outlined" onClick={() => navigate('/settings/change-password')}>
                  Change Password
                </Button>
                <Box mt={2}>
                  <Button variant="outlined" onClick={() => navigate('/settings/mfa')}>
                    Set Up Two-Factor Authentication
                  </Button>
                </Box>
              </Box>
            )}
          </Paper>
        </Grid>
      </Grid>
    </Container>
  );
};

export default AccountPage;
