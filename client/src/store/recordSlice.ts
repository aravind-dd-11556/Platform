import { createSlice, createAsyncThunk } from '@reduxjs/toolkit';
import { recordService } from '@/services/recordService';
import type { RecordData, PaginationInfo } from '@/types';

interface RecordState {
  records: RecordData[];
  pagination: PaginationInfo | null;
  loading: boolean;
  error: string | null;
}

const initialState: RecordState = {
  records: [],
  pagination: null,
  loading: false,
  error: null,
};

export const fetchRecords = createAsyncThunk(
  'records/fetchAll',
  async ({
    entityId,
    page = 0,
    size = 20,
    sortBy = 'id',
    sortDir = 'asc',
    filter,
    viewId,
    q,
  }: {
    entityId: number;
    page?: number;
    size?: number;
    sortBy?: string;
    sortDir?: string;
    filter?: string;
    viewId?: number;
    q?: string;
  }) => {
    const response = await recordService.getRecords(entityId, page, size, sortBy, sortDir, filter, viewId, q);
    return { records: response.data, pagination: response.metadata.pagination || null };
  }
);

export const createRecord = createAsyncThunk(
  'records/create',
  async ({ entityId, fields }: { entityId: number; fields: Record<string, unknown> }) => {
    return await recordService.createRecord(entityId, fields);
  }
);

export const updateRecord = createAsyncThunk(
  'records/update',
  async ({
    entityId,
    recordId,
    fields,
  }: {
    entityId: number;
    recordId: number;
    fields: Record<string, unknown>;
  }) => {
    return await recordService.updateRecord(entityId, recordId, fields);
  }
);

export const deleteRecord = createAsyncThunk(
  'records/delete',
  async ({ entityId, recordId }: { entityId: number; recordId: number }) => {
    await recordService.deleteRecord(entityId, recordId);
    return recordId;
  }
);

const recordSlice = createSlice({
  name: 'records',
  initialState,
  reducers: {
    clearRecords(state) {
      state.records = [];
      state.pagination = null;
      state.error = null;
    },
  },
  extraReducers: (builder) => {
    builder
      .addCase(fetchRecords.pending, (state) => {
        state.loading = true;
        state.error = null;
      })
      .addCase(fetchRecords.fulfilled, (state, action) => {
        state.loading = false;
        state.records = action.payload.records;
        state.pagination = action.payload.pagination;
      })
      .addCase(fetchRecords.rejected, (state, action) => {
        state.loading = false;
        state.error = action.error.message || 'Failed to fetch records';
      })
      .addCase(createRecord.fulfilled, (state, action) => {
        state.records.unshift(action.payload);
      })
      .addCase(updateRecord.fulfilled, (state, action) => {
        const idx = state.records.findIndex((r) => r.id === action.payload.id);
        if (idx !== -1) state.records[idx] = action.payload;
      })
      .addCase(deleteRecord.fulfilled, (state, action) => {
        state.records = state.records.filter((r) => r.id !== action.payload);
      });
  },
});

export const { clearRecords } = recordSlice.actions;
export default recordSlice.reducer;
