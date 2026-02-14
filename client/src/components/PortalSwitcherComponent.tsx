import React, { useEffect, useState } from 'react';
import {
  Button, Menu, MenuItem, Chip, Box, Typography, Divider, ListItemIcon, ListItemText,
} from '@mui/material';
import {
  SwapHoriz, Science, Public, Business, CheckCircle,
} from '@mui/icons-material';
import { portalService } from '../services/portalService';
import { sandboxService } from '../services/sandboxService';
import { PortalResponse, SandboxResponse } from '../types';

interface PortalSwitcherComponentProps {
  onSwitch?: () => void;
}

const PortalSwitcherComponent: React.FC<PortalSwitcherComponentProps> = ({ onSwitch }) => {
  const [anchorEl, setAnchorEl] = useState<null | HTMLElement>(null);
  const [portals, setPortals] = useState<PortalResponse[]>([]);
  const [sandboxes, setSandboxes] = useState<SandboxResponse[]>([]);
  const [currentContext, setCurrentContext] = useState<string>('Production');
  const [loading, setLoading] = useState(false);

  const open = Boolean(anchorEl);

  const loadData = async () => {
    try {
      const [portalData, sandboxData] = await Promise.all([
        portalService.list().catch(() => []),
        sandboxService.list().catch(() => []),
      ]);
      setPortals(portalData);
      setSandboxes(sandboxData);
    } catch (err) {
      console.error('Failed to load portal/sandbox data:', err);
    }
  };

  useEffect(() => { loadData(); }, []);

  const handleClick = (event: React.MouseEvent<HTMLElement>) => {
    setAnchorEl(event.currentTarget);
  };

  const handleClose = () => {
    setAnchorEl(null);
  };

  const handleSwitchToProduction = async () => {
    try {
      setLoading(true);
      await sandboxService.switchToProduction();
      setCurrentContext('Production');
      handleClose();
      onSwitch?.();
    } catch (err) {
      console.error('Failed to switch to production:', err);
      alert('Failed to switch to production');
    } finally {
      setLoading(false);
    }
  };

  const handleSwitchToSandbox = async (sandbox: SandboxResponse) => {
    try {
      setLoading(true);
      await sandboxService.switchToSandbox(sandbox.id);
      setCurrentContext(`Sandbox: ${sandbox.sandboxName}`);
      handleClose();
      onSwitch?.();
    } catch (err) {
      console.error('Failed to switch to sandbox:', err);
      alert(`Failed to switch to sandbox: ${sandbox.sandboxName}`);
    } finally {
      setLoading(false);
    }
  };

  const getContextColor = () => {
    if (currentContext === 'Production') return 'default';
    if (currentContext.startsWith('Sandbox:')) return 'warning';
    return 'info';
  };

  return (
    <Box>
      <Button
        variant="outlined"
        size="small"
        startIcon={<SwapHoriz />}
        onClick={handleClick}
        disabled={loading}
        sx={{ borderRadius: 2 }}
      >
        <Chip
          label={currentContext}
          size="small"
          color={getContextColor()}
          sx={{ fontWeight: 'bold' }}
        />
      </Button>

      <Menu
        anchorEl={anchorEl}
        open={open}
        onClose={handleClose}
        PaperProps={{
          sx: { minWidth: 250 },
        }}
      >
        <MenuItem onClick={handleSwitchToProduction}>
          <ListItemIcon>
            <Business fontSize="small" />
          </ListItemIcon>
          <ListItemText>Production</ListItemText>
          {currentContext === 'Production' && (
            <CheckCircle fontSize="small" color="success" />
          )}
        </MenuItem>

        {sandboxes.length > 0 && <Divider />}

        {sandboxes.length > 0 && (
          <Box sx={{ px: 2, py: 1 }}>
            <Typography variant="caption" color="text.secondary" fontWeight="bold">
              SANDBOXES
            </Typography>
          </Box>
        )}

        {sandboxes.map(sandbox => (
          <MenuItem key={sandbox.id} onClick={() => handleSwitchToSandbox(sandbox)}>
            <ListItemIcon>
              <Science fontSize="small" />
            </ListItemIcon>
            <ListItemText
              primary={sandbox.sandboxName}
              secondary={sandbox.sandboxType}
            />
            {currentContext === `Sandbox: ${sandbox.sandboxName}` && (
              <CheckCircle fontSize="small" color="success" />
            )}
          </MenuItem>
        ))}

        {portals.length > 0 && <Divider />}

        {portals.length > 0 && (
          <Box sx={{ px: 2, py: 1 }}>
            <Typography variant="caption" color="text.secondary" fontWeight="bold">
              PORTALS
            </Typography>
          </Box>
        )}

        {portals.map(portal => (
          <MenuItem key={portal.id} disabled>
            <ListItemIcon>
              <Public fontSize="small" />
            </ListItemIcon>
            <ListItemText
              primary={portal.portalName}
              secondary={portal.portalType}
            />
          </MenuItem>
        ))}

        {sandboxes.length === 0 && portals.length === 0 && (
          <MenuItem disabled>
            <Typography variant="caption" color="text.secondary">
              No sandboxes or portals available
            </Typography>
          </MenuItem>
        )}
      </Menu>
    </Box>
  );
};

export default PortalSwitcherComponent;
