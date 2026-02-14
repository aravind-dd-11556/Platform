import React, { useEffect, useState } from 'react';
import {
  Box, Typography, Button, Grid, Paper, CircularProgress, Alert, IconButton, Tooltip,
} from '@mui/material';
import { Edit, Refresh, ArrowBack } from '@mui/icons-material';
import { useParams, useNavigate } from 'react-router-dom';
import { dashboardService } from '../../services/dashboardService';
import { DashboardResponse, WidgetData } from '../../types';
import BarChartWidget from '../../components/charts/BarChartWidget';
import LineChartWidget from '../../components/charts/LineChartWidget';
import PieChartWidget from '../../components/charts/PieChartWidget';
import KpiCard from '../../components/charts/KpiCard';

const DashboardViewPage: React.FC = () => {
  const { dashboardId } = useParams<{ dashboardId: string }>();
  const navigate = useNavigate();
  const [dashboard, setDashboard] = useState<DashboardResponse | null>(null);
  const [widgetData, setWidgetData] = useState<WidgetData[]>([]);
  const [loading, setLoading] = useState(true);
  const [dataLoading, setDataLoading] = useState(false);
  const [error, setError] = useState<string | null>(null);

  const id = Number(dashboardId);

  const loadDashboard = async () => {
    try {
      setLoading(true);
      const data = await dashboardService.get(id);
      setDashboard(data);
      setError(null);
    } catch (err) {
      setError((err as { message?: string })?.message || 'Failed to load dashboard');
    } finally {
      setLoading(false);
    }
  };

  const loadData = async () => {
    try {
      setDataLoading(true);
      const data = await dashboardService.getData(id);
      setWidgetData(data);
    } catch (err) {
      setError((err as { message?: string })?.message || 'Failed to load widget data');
    } finally {
      setDataLoading(false);
    }
  };

  useEffect(() => { loadDashboard(); }, [dashboardId]);
  useEffect(() => {
    if (dashboard && dashboard.widgets?.length > 0) { loadData(); }
  }, [dashboard]);

  const renderWidget = (wd: WidgetData, index: number) => {
    const widget = dashboard?.widgets?.find(w => w.id === wd.widgetId);
    const gridWidth = widget?.width || 6;

    if (wd.error) {
      return (
        <Grid item xs={12} md={gridWidth} key={wd.widgetId || index}>
          <Paper sx={{ p: 2, height: '100%' }}>
            <Alert severity="warning">{wd.title}: {wd.error}</Alert>
          </Paper>
        </Grid>
      );
    }

    if (wd.type === 'KPI') {
      return (
        <Grid item xs={12} sm={6} md={Math.min(gridWidth, 3)} key={wd.widgetId || index}>
          <KpiCard title={wd.title} value={wd.value ?? wd.total ?? null} />
        </Grid>
      );
    }

    const chartType = widget?.chartType || 'BAR';
    const labels = wd.labels || [];
    const values = wd.values || [];

    return (
      <Grid item xs={12} md={gridWidth} key={wd.widgetId || index}>
        <Paper sx={{ p: 2, height: '100%' }}>
          {chartType === 'PIE' ? (
            <PieChartWidget title={wd.title} labels={labels} values={values} />
          ) : chartType === 'LINE' ? (
            <LineChartWidget title={wd.title} labels={labels} values={values} />
          ) : (
            <BarChartWidget title={wd.title} labels={labels} values={values} />
          )}
        </Paper>
      </Grid>
    );
  };

  if (loading) return <Box sx={{ p: 3, textAlign: 'center' }}><CircularProgress /></Box>;
  if (!dashboard) return <Alert severity="error" sx={{ m: 3 }}>Dashboard not found</Alert>;

  return (
    <Box sx={{ p: 3 }}>
      <Box sx={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', mb: 3 }}>
        <Box sx={{ display: 'flex', alignItems: 'center', gap: 1 }}>
          <IconButton onClick={() => navigate('/admin/dashboards')}><ArrowBack /></IconButton>
          <Typography variant="h5">{dashboard.name}</Typography>
        </Box>
        <Box sx={{ display: 'flex', gap: 1 }}>
          <Tooltip title="Refresh data">
            <IconButton onClick={loadData} disabled={dataLoading}>
              <Refresh />
            </IconButton>
          </Tooltip>
          <Button
            variant="outlined" startIcon={<Edit />}
            onClick={() => navigate(`/admin/dashboards/${id}/edit`)}
          >
            Edit
          </Button>
        </Box>
      </Box>

      {dashboard.description && (
        <Typography variant="body2" color="text.secondary" sx={{ mb: 2 }}>
          {dashboard.description}
        </Typography>
      )}

      {error && <Alert severity="error" sx={{ mb: 2 }} onClose={() => setError(null)}>{error}</Alert>}

      {dataLoading && (
        <Box sx={{ textAlign: 'center', py: 4 }}><CircularProgress size={32} /></Box>
      )}

      {!dataLoading && widgetData.length === 0 && dashboard.widgets?.length === 0 && (
        <Box sx={{ textAlign: 'center', py: 8 }}>
          <Typography color="text.secondary">
            No widgets configured. Click Edit to add widgets.
          </Typography>
        </Box>
      )}

      <Grid container spacing={2}>
        {widgetData.map((wd, i) => renderWidget(wd, i))}
      </Grid>
    </Box>
  );
};

export default DashboardViewPage;
