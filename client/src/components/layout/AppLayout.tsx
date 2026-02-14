import { useEffect, useState } from 'react';
import { Outlet, useNavigate, useParams, useLocation } from 'react-router-dom';
import {
  Box, Drawer, AppBar, Toolbar, Typography,
  List, ListItemButton, ListItemIcon, ListItemText,
  Divider, IconButton, CircularProgress, Menu, MenuItem,
} from '@mui/material';
import {
  Add as AddIcon,
  TableChart as EntityIcon,
  Storage as StorageIcon,
  AccountCircle as AccountCircleIcon,
  Security as SecurityIcon,
  VpnKey as VpnKeyIcon,
  PersonAdd as PersonAddIcon,
  Language as OAuthIcon,
  Business as OrgIcon,
  Lock as LockIcon,
  Key as KeyIcon,
  Cached as CachedIcon,
  EventNote as EventNoteIcon,
  AutoFixHigh as AutoFixHighIcon,
  ThumbUp as ThumbUpIcon,
  Hub as HubIcon,
  Terminal as TerminalIcon,
  Dashboard as DashboardIcon,
  Assessment as AssessmentIcon,
  Assignment as AssignmentIcon,
  Description as DescriptionIcon,
  FileCopy as FileCopyIcon,
  Draw as DrawIcon,
  Verified as VerifiedIcon,
  Public as PublicIcon,
  Science as ScienceIcon,
  BarChart as BarChartIcon,
  CreditCard as CreditCardIcon,
  AccountTree as AccountTreeIcon,
  CloudQueue as CloudQueueIcon,
  Webhook as WebhookIcon,
  Code as CodeIcon,
  CorporateFare as DepartmentIcon,
  Map as MapIcon,
  Group as GroupIcon,
  Storefront as StorefrontIcon,
  ShoppingCart as CartIcon,
  Inventory2 as InventoryIcon,
  People as PeopleIcon,
  Person as PersonIcon,
  History as HistoryIcon,
  Category as CategoryIcon,
} from '@mui/icons-material';
import { useAppDispatch, useAppSelector } from '@/store/hooks';
import { fetchEntities } from '@/store/entitySlice';
import { logout } from '@/store/authSlice';
import EntityFormDialog from '@/pages/EntityFormDialog';
import GlobalSearchBar from './GlobalSearchBar';
import PortalSwitcherComponent from '@/components/PortalSwitcherComponent';
import { CartWidget } from '@/components/ecommerce/cart/CartWidget';

const DRAWER_WIDTH = 260;

export default function AppLayout() {
  const dispatch = useAppDispatch();
  const navigate = useNavigate();
  const location = useLocation();
  const { entityId } = useParams();
  const { entities, loading } = useAppSelector((state) => state.entities);
  const { user } = useAppSelector((state) => state.auth);
  const [showEntityDialog, setShowEntityDialog] = useState(false);
  const [anchorEl, setAnchorEl] = useState<null | HTMLElement>(null);

  const isAdmin = user?.roles?.some((r) => r.roleName === 'ADMIN');

  useEffect(() => {
    dispatch(fetchEntities());
  }, [dispatch]);

  const isActive = (path: string) => location.pathname === path;

  return (
    <Box sx={{ display: 'flex', minHeight: '100vh' }}>
      <AppBar position="fixed" sx={{ zIndex: (theme) => theme.zIndex.drawer + 1 }}>
        <Toolbar>
          <StorageIcon sx={{ mr: 1.5 }} />
          <Typography variant="h6" noWrap component="div">
            Universal SaaS Platform
          </Typography>
          <GlobalSearchBar />
          <Box sx={{ mr: 2 }}>
            <PortalSwitcherComponent />
          </Box>
          <CartWidget />
          <IconButton color="inherit" onClick={(e) => setAnchorEl(e.currentTarget)}>
            <AccountCircleIcon />
          </IconButton>
          <Menu
            anchorEl={anchorEl}
            open={Boolean(anchorEl)}
            onClose={() => setAnchorEl(null)}
            anchorOrigin={{ vertical: 'bottom', horizontal: 'right' }}
            transformOrigin={{ vertical: 'top', horizontal: 'right' }}
          >
            {user && (
              <MenuItem disabled sx={{ opacity: '1 !important' }}>
                <Box>
                  <Typography variant="body2" fontWeight="bold">{user.username}</Typography>
                  <Typography variant="caption" color="text.secondary">{user.email}</Typography>
                </Box>
              </MenuItem>
            )}
            <Divider />
            <MenuItem onClick={() => { setAnchorEl(null); dispatch(logout()); navigate('/login'); }}>
              Logout
            </MenuItem>
          </Menu>
        </Toolbar>
      </AppBar>

      <Drawer
        variant="permanent"
        sx={{
          width: DRAWER_WIDTH,
          flexShrink: 0,
          '& .MuiDrawer-paper': { width: DRAWER_WIDTH, boxSizing: 'border-box' },
        }}
      >
        <Toolbar />
        <Box sx={{ overflow: 'auto' }}>
          {/* Entities Section */}
          <Box sx={{ display: 'flex', alignItems: 'center', px: 2, py: 1.5 }}>
            <Typography variant="subtitle2" color="text.secondary" sx={{ flexGrow: 1 }}>
              ENTITIES
            </Typography>
            <IconButton size="small" onClick={() => setShowEntityDialog(true)} title="Create Entity">
              <AddIcon fontSize="small" />
            </IconButton>
          </Box>
          <Divider />
          {loading ? (
            <Box sx={{ display: 'flex', justifyContent: 'center', py: 3 }}>
              <CircularProgress size={24} />
            </Box>
          ) : (
            <List disablePadding>
              {entities.map((entity) => (
                <ListItemButton
                  key={entity.id}
                  selected={entityId === String(entity.id)}
                  onClick={() => navigate(`/entities/${entity.id}`)}
                >
                  <ListItemIcon sx={{ minWidth: 36 }}>
                    <EntityIcon fontSize="small" />
                  </ListItemIcon>
                  <ListItemText
                    primary={entity.label}
                    secondary={entity.name}
                    primaryTypographyProps={{ variant: 'body2' }}
                    secondaryTypographyProps={{ variant: 'caption' }}
                  />
                </ListItemButton>
              ))}
              {entities.length === 0 && !loading && (
                <Typography variant="body2" color="text.secondary" sx={{ px: 2, py: 2 }}>
                  No entities yet. Click + to create one.
                </Typography>
              )}
            </List>
          )}

          {/* E-Commerce Store */}
          <Divider sx={{ mt: 2 }} />
          <Box sx={{ px: 2, py: 1.5 }}>
            <Typography variant="subtitle2" color="text.secondary">STORE</Typography>
          </Box>
          <List disablePadding>
            <ListItemButton selected={location.pathname === '/store'} onClick={() => navigate('/store')}>
              <ListItemIcon sx={{ minWidth: 36 }}><StorefrontIcon fontSize="small" /></ListItemIcon>
              <ListItemText primary="Shop" primaryTypographyProps={{ variant: 'body2' }} />
            </ListItemButton>
            <ListItemButton selected={isActive('/store/cart')} onClick={() => navigate('/store/cart')}>
              <ListItemIcon sx={{ minWidth: 36 }}><CartIcon fontSize="small" /></ListItemIcon>
              <ListItemText primary="Cart" primaryTypographyProps={{ variant: 'body2' }} />
            </ListItemButton>
            <ListItemButton selected={isActive('/store/orders')} onClick={() => navigate('/store/orders')}>
              <ListItemIcon sx={{ minWidth: 36 }}><HistoryIcon fontSize="small" /></ListItemIcon>
              <ListItemText primary="My Orders" primaryTypographyProps={{ variant: 'body2' }} />
            </ListItemButton>
            <ListItemButton selected={isActive('/store/account')} onClick={() => navigate('/store/account')}>
              <ListItemIcon sx={{ minWidth: 36 }}><PersonIcon fontSize="small" /></ListItemIcon>
              <ListItemText primary="My Account" primaryTypographyProps={{ variant: 'body2' }} />
            </ListItemButton>
            <ListItemButton selected={isActive('/store/admin')} onClick={() => navigate('/store/admin')}>
              <ListItemIcon sx={{ minWidth: 36 }}><DashboardIcon fontSize="small" /></ListItemIcon>
              <ListItemText primary="Store Dashboard" primaryTypographyProps={{ variant: 'body2' }} />
            </ListItemButton>
            <ListItemButton selected={isActive('/store/admin/products')} onClick={() => navigate('/store/admin/products')}>
              <ListItemIcon sx={{ minWidth: 36 }}><CategoryIcon fontSize="small" /></ListItemIcon>
              <ListItemText primary="Products" primaryTypographyProps={{ variant: 'body2' }} />
            </ListItemButton>
            <ListItemButton selected={isActive('/store/admin/orders')} onClick={() => navigate('/store/admin/orders')}>
              <ListItemIcon sx={{ minWidth: 36 }}><AssignmentIcon fontSize="small" /></ListItemIcon>
              <ListItemText primary="Orders" primaryTypographyProps={{ variant: 'body2' }} />
            </ListItemButton>
            <ListItemButton selected={isActive('/store/admin/customers')} onClick={() => navigate('/store/admin/customers')}>
              <ListItemIcon sx={{ minWidth: 36 }}><PeopleIcon fontSize="small" /></ListItemIcon>
              <ListItemText primary="Customers" primaryTypographyProps={{ variant: 'body2' }} />
            </ListItemButton>
            <ListItemButton selected={isActive('/store/admin/inventory')} onClick={() => navigate('/store/admin/inventory')}>
              <ListItemIcon sx={{ minWidth: 36 }}><InventoryIcon fontSize="small" /></ListItemIcon>
              <ListItemText primary="Inventory" primaryTypographyProps={{ variant: 'body2' }} />
            </ListItemButton>
          </List>

          {/* Settings Section */}
          <Divider sx={{ mt: 2 }} />
          <Box sx={{ px: 2, py: 1.5 }}>
            <Typography variant="subtitle2" color="text.secondary">SETTINGS</Typography>
          </Box>
          <List disablePadding>
            <ListItemButton selected={isActive('/settings/change-password')} onClick={() => navigate('/settings/change-password')}>
              <ListItemIcon sx={{ minWidth: 36 }}><LockIcon fontSize="small" /></ListItemIcon>
              <ListItemText primary="Change Password" primaryTypographyProps={{ variant: 'body2' }} />
            </ListItemButton>
            <ListItemButton selected={isActive('/settings/mfa')} onClick={() => navigate('/settings/mfa')}>
              <ListItemIcon sx={{ minWidth: 36 }}><KeyIcon fontSize="small" /></ListItemIcon>
              <ListItemText primary="MFA Setup" primaryTypographyProps={{ variant: 'body2' }} />
            </ListItemButton>
            <ListItemButton selected={isActive('/settings/api-keys')} onClick={() => navigate('/settings/api-keys')}>
              <ListItemIcon sx={{ minWidth: 36 }}><VpnKeyIcon fontSize="small" /></ListItemIcon>
              <ListItemText primary="API Keys" primaryTypographyProps={{ variant: 'body2' }} />
            </ListItemButton>
            <ListItemButton selected={isActive('/settings/subscription')} onClick={() => navigate('/settings/subscription')}>
              <ListItemIcon sx={{ minWidth: 36 }}><CreditCardIcon fontSize="small" /></ListItemIcon>
              <ListItemText primary="Subscription" primaryTypographyProps={{ variant: 'body2' }} />
            </ListItemButton>
          </List>

          {/* Admin Section */}
          {isAdmin && (
            <>
              <Divider sx={{ mt: 2 }} />
              <Box sx={{ px: 2, py: 1.5 }}>
                <Typography variant="subtitle2" color="text.secondary">ADMIN</Typography>
              </Box>
              <List disablePadding>
                <ListItemButton selected={isActive('/admin/security-policy')} onClick={() => navigate('/admin/security-policy')}>
                  <ListItemIcon sx={{ minWidth: 36 }}><SecurityIcon fontSize="small" /></ListItemIcon>
                  <ListItemText primary="Security Policy" primaryTypographyProps={{ variant: 'body2' }} />
                </ListItemButton>
                <ListItemButton selected={isActive('/admin/invitations')} onClick={() => navigate('/admin/invitations')}>
                  <ListItemIcon sx={{ minWidth: 36 }}><PersonAddIcon fontSize="small" /></ListItemIcon>
                  <ListItemText primary="User Invitations" primaryTypographyProps={{ variant: 'body2' }} />
                </ListItemButton>
                <ListItemButton selected={isActive('/admin/oauth-providers')} onClick={() => navigate('/admin/oauth-providers')}>
                  <ListItemIcon sx={{ minWidth: 36 }}><OAuthIcon fontSize="small" /></ListItemIcon>
                  <ListItemText primary="OAuth Providers" primaryTypographyProps={{ variant: 'body2' }} />
                </ListItemButton>
                <ListItemButton selected={isActive('/admin/organizations')} onClick={() => navigate('/admin/organizations')}>
                  <ListItemIcon sx={{ minWidth: 36 }}><OrgIcon fontSize="small" /></ListItemIcon>
                  <ListItemText primary="Organizations" primaryTypographyProps={{ variant: 'body2' }} />
                </ListItemButton>
                <ListItemButton selected={isActive('/admin/cache')} onClick={() => navigate('/admin/cache')}>
                  <ListItemIcon sx={{ minWidth: 36 }}><CachedIcon fontSize="small" /></ListItemIcon>
                  <ListItemText primary="Cache" primaryTypographyProps={{ variant: 'body2' }} />
                </ListItemButton>
                <ListItemButton selected={isActive('/admin/events')} onClick={() => navigate('/admin/events')}>
                  <ListItemIcon sx={{ minWidth: 36 }}><EventNoteIcon fontSize="small" /></ListItemIcon>
                  <ListItemText primary="Event Log" primaryTypographyProps={{ variant: 'body2' }} />
                </ListItemButton>
                <ListItemButton selected={isActive('/admin/automation')} onClick={() => navigate('/admin/automation')}>
                  <ListItemIcon sx={{ minWidth: 36 }}><AutoFixHighIcon fontSize="small" /></ListItemIcon>
                  <ListItemText primary="Automation Rules" primaryTypographyProps={{ variant: 'body2' }} />
                </ListItemButton>
                <ListItemButton selected={isActive('/admin/approvals')} onClick={() => navigate('/admin/approvals')}>
                  <ListItemIcon sx={{ minWidth: 36 }}><ThumbUpIcon fontSize="small" /></ListItemIcon>
                  <ListItemText primary="Approvals" primaryTypographyProps={{ variant: 'body2' }} />
                </ListItemButton>
                <ListItemButton selected={isActive('/admin/graphql')} onClick={() => navigate('/admin/graphql')}>
                  <ListItemIcon sx={{ minWidth: 36 }}><HubIcon fontSize="small" /></ListItemIcon>
                  <ListItemText primary="GraphQL" primaryTypographyProps={{ variant: 'body2' }} />
                </ListItemButton>
                <ListItemButton selected={isActive('/admin/oql')} onClick={() => navigate('/admin/oql')}>
                  <ListItemIcon sx={{ minWidth: 36 }}><TerminalIcon fontSize="small" /></ListItemIcon>
                  <ListItemText primary="OQL Console" primaryTypographyProps={{ variant: 'body2' }} />
                </ListItemButton>
                <ListItemButton selected={isActive('/admin/dashboards')} onClick={() => navigate('/admin/dashboards')}>
                  <ListItemIcon sx={{ minWidth: 36 }}><DashboardIcon fontSize="small" /></ListItemIcon>
                  <ListItemText primary="Dashboards" primaryTypographyProps={{ variant: 'body2' }} />
                </ListItemButton>
                <ListItemButton selected={isActive('/admin/reports')} onClick={() => navigate('/admin/reports')}>
                  <ListItemIcon sx={{ minWidth: 36 }}><AssessmentIcon fontSize="small" /></ListItemIcon>
                  <ListItemText primary="Reports" primaryTypographyProps={{ variant: 'body2' }} />
                </ListItemButton>
                <ListItemButton selected={isActive('/admin/forms')} onClick={() => navigate('/admin/forms')}>
                  <ListItemIcon sx={{ minWidth: 36 }}><AssignmentIcon fontSize="small" /></ListItemIcon>
                  <ListItemText primary="Forms" primaryTypographyProps={{ variant: 'body2' }} />
                </ListItemButton>
                <ListItemButton selected={isActive('/admin/documents')} onClick={() => navigate('/admin/documents')}>
                  <ListItemIcon sx={{ minWidth: 36 }}><DescriptionIcon fontSize="small" /></ListItemIcon>
                  <ListItemText primary="Documents" primaryTypographyProps={{ variant: 'body2' }} />
                </ListItemButton>
                <ListItemButton selected={isActive('/admin/document-templates')} onClick={() => navigate('/admin/document-templates')}>
                  <ListItemIcon sx={{ minWidth: 36 }}><FileCopyIcon fontSize="small" /></ListItemIcon>
                  <ListItemText primary="Templates" primaryTypographyProps={{ variant: 'body2' }} />
                </ListItemButton>
                <ListItemButton selected={isActive('/admin/signatures')} onClick={() => navigate('/admin/signatures')}>
                  <ListItemIcon sx={{ minWidth: 36 }}><DrawIcon fontSize="small" /></ListItemIcon>
                  <ListItemText primary="E-Signatures" primaryTypographyProps={{ variant: 'body2' }} />
                </ListItemButton>
                <ListItemButton selected={isActive('/admin/licenses')} onClick={() => navigate('/admin/licenses')}>
                  <ListItemIcon sx={{ minWidth: 36 }}><VerifiedIcon fontSize="small" /></ListItemIcon>
                  <ListItemText primary="Licenses" primaryTypographyProps={{ variant: 'body2' }} />
                </ListItemButton>
                <ListItemButton selected={isActive('/admin/portals')} onClick={() => navigate('/admin/portals')}>
                  <ListItemIcon sx={{ minWidth: 36 }}><PublicIcon fontSize="small" /></ListItemIcon>
                  <ListItemText primary="Portals" primaryTypographyProps={{ variant: 'body2' }} />
                </ListItemButton>
                <ListItemButton selected={isActive('/admin/sandboxes')} onClick={() => navigate('/admin/sandboxes')}>
                  <ListItemIcon sx={{ minWidth: 36 }}><ScienceIcon fontSize="small" /></ListItemIcon>
                  <ListItemText primary="Sandboxes" primaryTypographyProps={{ variant: 'body2' }} />
                </ListItemButton>
                <ListItemButton selected={isActive('/admin/blueprints')} onClick={() => navigate('/admin/blueprints')}>
                  <ListItemIcon sx={{ minWidth: 36 }}><AccountTreeIcon fontSize="small" /></ListItemIcon>
                  <ListItemText primary="Blueprints" primaryTypographyProps={{ variant: 'body2' }} />
                </ListItemButton>
                <ListItemButton selected={isActive('/admin/usage')} onClick={() => navigate('/admin/usage')}>
                  <ListItemIcon sx={{ minWidth: 36 }}><BarChartIcon fontSize="small" /></ListItemIcon>
                  <ListItemText primary="Usage" primaryTypographyProps={{ variant: 'body2' }} />
                </ListItemButton>
                <ListItemButton selected={isActive('/admin/infrastructure')} onClick={() => navigate('/admin/infrastructure')}>
                  <ListItemIcon sx={{ minWidth: 36 }}><CloudQueueIcon fontSize="small" /></ListItemIcon>
                  <ListItemText primary="Infrastructure" primaryTypographyProps={{ variant: 'body2' }} />
                </ListItemButton>
                <ListItemButton selected={isActive('/admin/webhooks')} onClick={() => navigate('/admin/webhooks')}>
                  <ListItemIcon sx={{ minWidth: 36 }}><WebhookIcon fontSize="small" /></ListItemIcon>
                  <ListItemText primary="Webhooks" primaryTypographyProps={{ variant: 'body2' }} />
                </ListItemButton>
                <ListItemButton selected={isActive('/developer')} onClick={() => navigate('/developer')}>
                  <ListItemIcon sx={{ minWidth: 36 }}><CodeIcon fontSize="small" /></ListItemIcon>
                  <ListItemText primary="Developer Portal" primaryTypographyProps={{ variant: 'body2' }} />
                </ListItemButton>
                <ListItemButton selected={isActive('/admin/departments')} onClick={() => navigate('/admin/departments')}>
                  <ListItemIcon sx={{ minWidth: 36 }}><DepartmentIcon fontSize="small" /></ListItemIcon>
                  <ListItemText primary="Departments" primaryTypographyProps={{ variant: 'body2' }} />
                </ListItemButton>
                <ListItemButton selected={isActive('/admin/territories')} onClick={() => navigate('/admin/territories')}>
                  <ListItemIcon sx={{ minWidth: 36 }}><MapIcon fontSize="small" /></ListItemIcon>
                  <ListItemText primary="Territories" primaryTypographyProps={{ variant: 'body2' }} />
                </ListItemButton>
                <ListItemButton selected={isActive('/admin/teams')} onClick={() => navigate('/admin/teams')}>
                  <ListItemIcon sx={{ minWidth: 36 }}><GroupIcon fontSize="small" /></ListItemIcon>
                  <ListItemText primary="Teams" primaryTypographyProps={{ variant: 'body2' }} />
                </ListItemButton>
              </List>
            </>
          )}
        </Box>
      </Drawer>

      <Box component="main" sx={{ flexGrow: 1, p: 3 }}>
        <Toolbar />
        <Outlet />
      </Box>

      <EntityFormDialog
        open={showEntityDialog}
        onClose={() => setShowEntityDialog(false)}
      />
    </Box>
  );
}
