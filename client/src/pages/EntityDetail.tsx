import { useEffect, useState, useCallback, useRef } from 'react';
import { useParams, useNavigate } from 'react-router-dom';
import {
  Box,
  Typography,
  Tabs,
  Tab,
  Button,
  IconButton,
  Chip,
  InputAdornment,
  TextField,
} from '@mui/material';
import {
  Add as AddIcon,
  Delete as DeleteIcon,
  Search as SearchIcon,
  Upload as UploadIcon,
  Download as DownloadIcon,
} from '@mui/icons-material';
import { useAppDispatch, useAppSelector } from '@/store/hooks';
import { deleteEntity, fetchEntities } from '@/store/entitySlice';
import { fetchFields, deleteField } from '@/store/fieldSlice';
import { fetchRecords, deleteRecord } from '@/store/recordSlice';
import { fetchViews, setActiveView } from '@/store/viewSlice';
import DataTable, { type Column } from '@/components/common/DataTable';
import ViewToolbar from '@/components/views/ViewToolbar';
import KanbanView from '@/components/views/KanbanView';
import CalendarView from '@/components/views/CalendarView';
import TimelineView from '@/components/views/TimelineView';
import GalleryView from '@/components/views/GalleryView';
import ChartView from '@/components/views/ChartView';
import FieldFormDialog from './FieldFormDialog';
import FieldPermissions from '@/components/security/FieldPermissions';
import ImportDialog from '@/components/import/ImportDialog';
import { csvService } from '@/services/csvService';
import type { FieldDefinition, FilterConfig } from '@/types';

const fieldColumns: Column[] = [
  { id: 'name', label: 'Name' },
  { id: 'label', label: 'Label' },
  { id: 'fieldType', label: 'Type', width: 130 },
  { id: 'columnName', label: 'Column', width: 110 },
  { id: 'required', label: 'Required', width: 90 },
  { id: 'status', label: 'Status', width: 90, sortable: false },
];

export default function EntityDetail() {
  const { entityId } = useParams();
  const navigate = useNavigate();
  const dispatch = useAppDispatch();
  const numericEntityId = Number(entityId);

  const { entities } = useAppSelector((state) => state.entities);
  const { fields, loading: fieldsLoading } = useAppSelector((state) => state.fields);
  const { records, pagination, loading: recordsLoading } = useAppSelector((state) => state.records);
  const { views, activeViewId } = useAppSelector((state) => state.views);

  const { user } = useAppSelector((state) => state.auth);
  const isAdmin = user?.roles?.some((r) => r.roleName === 'ADMIN') ?? false;

  const entity = entities.find((e) => e.id === numericEntityId);
  const activeView = activeViewId ? views.find((v) => v.id === activeViewId) : null;

  const [tab, setTab] = useState(0);
  const [showFieldDialog, setShowFieldDialog] = useState(false);
  const [editingField, setEditingField] = useState<FieldDefinition | null>(null);
  const [page, setPage] = useState(0);
  const [sortBy, setSortBy] = useState('id');
  const [sortDir, setSortDir] = useState<'asc' | 'desc'>('asc');
  const [activeFilter, setActiveFilter] = useState<FilterConfig | null>(null);
  const [activeColumns, setActiveColumns] = useState<string[] | null>(null);
  const [searchQuery, setSearchQuery] = useState('');
  const [showImportDialog, setShowImportDialog] = useState(false);
  const searchDebounceRef = useRef<ReturnType<typeof setTimeout>>();

  useEffect(() => {
    if (numericEntityId) {
      dispatch(fetchFields(numericEntityId));
      dispatch(fetchViews(numericEntityId));
      dispatch(fetchRecords({ entityId: numericEntityId, page: 0 }));
    }
    return () => {
      dispatch(setActiveView(null));
    };
  }, [dispatch, numericEntityId]);

  const loadRecords = useCallback(() => {
    if (!numericEntityId) return;
    dispatch(
      fetchRecords({
        entityId: numericEntityId,
        page,
        sortBy,
        sortDir,
        viewId: activeViewId || undefined,
        q: searchQuery.trim() || undefined,
      })
    );
  }, [dispatch, numericEntityId, page, sortBy, sortDir, activeViewId, searchQuery]);

  useEffect(() => {
    if (numericEntityId && tab === 0) {
      loadRecords();
    }
  }, [numericEntityId, tab, loadRecords]);

  // When a view is selected, apply its settings
  useEffect(() => {
    if (activeViewId) {
      const view = views.find((v) => v.id === activeViewId);
      if (view) {
        setActiveFilter(view.filter || null);
        setActiveColumns(view.columns || null);
      }
    }
  }, [activeViewId, views]);

  if (!entity) {
    return (
      <Box sx={{ textAlign: 'center', py: 6 }}>
        <Typography color="text.secondary">Entity not found</Typography>
      </Box>
    );
  }

  // Build record columns dynamically from field definitions, filtered by activeColumns
  const allRecordColumns: Column[] = fields.map((f) => ({
    id: f.name,
    label: f.label,
    width: f.fieldType === 'MULTI_LINE_TEXT' ? 200 : undefined,
  }));

  const recordColumns = activeColumns
    ? activeColumns
        .map((name) => allRecordColumns.find((c) => c.id === name))
        .filter((c): c is Column => c !== undefined)
    : allRecordColumns;

  const handleSortChange = (field: string) => {
    if (sortBy === field) {
      setSortDir(sortDir === 'asc' ? 'desc' : 'asc');
    } else {
      setSortBy(field);
      setSortDir('asc');
    }
  };

  const handleDeleteEntity = async () => {
    if (window.confirm(`Delete entity "${entity.label}"? This cannot be undone.`)) {
      await dispatch(deleteEntity(entity.id));
      await dispatch(fetchEntities());
      navigate('/entities');
    }
  };

  const handleDeleteField = async (row: Record<string, unknown>) => {
    if (window.confirm(`Delete field "${row.label}"?`)) {
      await dispatch(deleteField({ entityId: numericEntityId, fieldId: row.id as number }));
    }
  };

  const handleDeleteRecord = async (row: Record<string, unknown>) => {
    if (window.confirm('Delete this record?')) {
      await dispatch(deleteRecord({ entityId: numericEntityId, recordId: row.id as number }));
    }
  };

  const handleEditField = (row: Record<string, unknown>) => {
    const field = fields.find((f) => f.id === row.id);
    if (field) {
      setEditingField(field);
      setShowFieldDialog(true);
    }
  };

  const handleFilterApply = () => {
    setPage(0);
    loadRecords();
  };

  const handleSearchChange = (value: string) => {
    setSearchQuery(value);
    if (searchDebounceRef.current) clearTimeout(searchDebounceRef.current);
    searchDebounceRef.current = setTimeout(() => {
      setPage(0);
    }, 300);
  };

  return (
    <Box>
      {/* Header */}
      <Box sx={{ display: 'flex', alignItems: 'center', mb: 3 }}>
        <Box sx={{ flexGrow: 1 }}>
          <Box sx={{ display: 'flex', alignItems: 'center', gap: 1.5 }}>
            <Typography variant="h5">{entity.label}</Typography>
            <Chip label={entity.status} size="small" color={entity.status === 'ACTIVE' ? 'success' : 'default'} />
          </Box>
          <Typography variant="body2" color="text.secondary">
            {entity.name} {entity.module ? `· ${entity.module}` : ''}
          </Typography>
        </Box>
        <IconButton color="error" onClick={handleDeleteEntity} title="Delete Entity">
          <DeleteIcon />
        </IconButton>
      </Box>

      {/* Tabs */}
      <Box sx={{ borderBottom: 1, borderColor: 'divider', mb: 2 }}>
        <Tabs value={tab} onChange={(_, v) => setTab(v)}>
          <Tab label="Records" />
          <Tab label="Fields" />
          {isAdmin && <Tab label="Security" />}
        </Tabs>
      </Box>

      {/* Records Tab */}
      {tab === 0 && (
        <Box>
          <ViewToolbar
            entityId={numericEntityId}
            fields={fields}
            activeFilter={activeFilter}
            activeColumns={activeColumns}
            onFilterChange={setActiveFilter}
            onColumnsChange={setActiveColumns}
            onApply={handleFilterApply}
          />
          <Box sx={{ display: 'flex', alignItems: 'center', gap: 2, mb: 2 }}>
            <TextField
              size="small"
              placeholder="Search records..."
              value={searchQuery}
              onChange={(e) => handleSearchChange(e.target.value)}
              InputProps={{
                startAdornment: (
                  <InputAdornment position="start">
                    <SearchIcon fontSize="small" />
                  </InputAdornment>
                ),
              }}
              sx={{ width: 260 }}
            />
            <Box sx={{ flexGrow: 1 }} />
            <Button
              variant="outlined"
              size="small"
              startIcon={<UploadIcon />}
              onClick={() => setShowImportDialog(true)}
            >
              Import
            </Button>
            <Button
              variant="outlined"
              size="small"
              startIcon={<DownloadIcon />}
              onClick={() => csvService.exportCsv(numericEntityId)}
            >
              Export
            </Button>
            <Button
              variant="contained"
              startIcon={<AddIcon />}
              onClick={() => navigate(`/entities/${entityId}/records/new`)}
            >
              Create Record
            </Button>
          </Box>
          {(!activeView || activeView.viewType === 'SHEET') ? (
            <DataTable
              columns={recordColumns}
              rows={records as unknown as Record<string, unknown>[]}
              pagination={pagination}
              sortBy={sortBy}
              sortDir={sortDir}
              loading={recordsLoading}
              onPageChange={setPage}
              onSortChange={handleSortChange}
              onRowClick={(row) => navigate(`/entities/${entityId}/records/${row.id}`)}
              onDelete={handleDeleteRecord}
            />
          ) : activeView.viewType === 'KANBAN' ? (
            <KanbanView
              records={records as unknown as Record<string, unknown>[]}
              fields={fields}
              config={activeView.config || {}}
              onRecordClick={(row) => navigate(`/entities/${entityId}/records/${row.id}`)}
            />
          ) : activeView.viewType === 'CALENDAR' ? (
            <CalendarView
              records={records as unknown as Record<string, unknown>[]}
              fields={fields}
              config={activeView.config || {}}
              onRecordClick={(row) => navigate(`/entities/${entityId}/records/${row.id}`)}
            />
          ) : activeView.viewType === 'TIMELINE' ? (
            <TimelineView
              records={records as unknown as Record<string, unknown>[]}
              fields={fields}
              config={activeView.config || {}}
              onRecordClick={(row) => navigate(`/entities/${entityId}/records/${row.id}`)}
            />
          ) : activeView.viewType === 'GALLERY' ? (
            <GalleryView
              records={records as unknown as Record<string, unknown>[]}
              fields={fields}
              config={activeView.config || {}}
              onRecordClick={(row) => navigate(`/entities/${entityId}/records/${row.id}`)}
            />
          ) : activeView.viewType === 'CHART' ? (
            <ChartView
              records={records as unknown as Record<string, unknown>[]}
              fields={fields}
              config={activeView.config || {}}
            />
          ) : (
            <DataTable
              columns={recordColumns}
              rows={records as unknown as Record<string, unknown>[]}
              pagination={pagination}
              sortBy={sortBy}
              sortDir={sortDir}
              loading={recordsLoading}
              onPageChange={setPage}
              onSortChange={handleSortChange}
              onRowClick={(row) => navigate(`/entities/${entityId}/records/${row.id}`)}
              onDelete={handleDeleteRecord}
            />
          )}
        </Box>
      )}

      {/* Fields Tab */}
      {tab === 1 && (
        <Box>
          <Box sx={{ display: 'flex', justifyContent: 'flex-end', mb: 2 }}>
            <Button
              variant="contained"
              startIcon={<AddIcon />}
              onClick={() => {
                setEditingField(null);
                setShowFieldDialog(true);
              }}
            >
              Add Field
            </Button>
          </Box>
          <DataTable
            columns={fieldColumns}
            rows={fields as unknown as Record<string, unknown>[]}
            loading={fieldsLoading}
            onRowClick={handleEditField}
            onDelete={handleDeleteField}
          />
        </Box>
      )}

      {/* Security Tab (admin only) */}
      {tab === 2 && isAdmin && (
        <FieldPermissions entityId={numericEntityId} fields={fields} />
      )}

      <FieldFormDialog
        open={showFieldDialog}
        entityId={numericEntityId}
        field={editingField}
        onClose={() => {
          setShowFieldDialog(false);
          setEditingField(null);
        }}
      />

      <ImportDialog
        open={showImportDialog}
        entityId={numericEntityId}
        onClose={() => setShowImportDialog(false)}
        onComplete={() => {
          setShowImportDialog(false);
          loadRecords();
        }}
      />
    </Box>
  );
}
