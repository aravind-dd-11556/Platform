import { createSlice, createAsyncThunk } from '@reduxjs/toolkit';
import { entityService } from '@/services/entityService';
import type { EntityDefinition, EntityCreateRequest, EntityUpdateRequest } from '@/types';

interface EntityState {
  entities: EntityDefinition[];
  loading: boolean;
  error: string | null;
}

const initialState: EntityState = {
  entities: [],
  loading: false,
  error: null,
};

export const fetchEntities = createAsyncThunk('entities/fetchAll', async () => {
  const response = await entityService.getEntities();
  return response.data;
});

export const createEntity = createAsyncThunk(
  'entities/create',
  async (request: EntityCreateRequest) => {
    return await entityService.createEntity(request);
  }
);

export const updateEntity = createAsyncThunk(
  'entities/update',
  async ({ id, request }: { id: number; request: EntityUpdateRequest }) => {
    return await entityService.updateEntity(id, request);
  }
);

export const deleteEntity = createAsyncThunk('entities/delete', async (id: number) => {
  await entityService.deleteEntity(id);
  return id;
});

const entitySlice = createSlice({
  name: 'entities',
  initialState,
  reducers: {},
  extraReducers: (builder) => {
    builder
      .addCase(fetchEntities.pending, (state) => {
        state.loading = true;
        state.error = null;
      })
      .addCase(fetchEntities.fulfilled, (state, action) => {
        state.loading = false;
        state.entities = action.payload;
      })
      .addCase(fetchEntities.rejected, (state, action) => {
        state.loading = false;
        state.error = action.error.message || 'Failed to fetch entities';
      })
      .addCase(createEntity.fulfilled, (state, action) => {
        state.entities.push(action.payload);
      })
      .addCase(updateEntity.fulfilled, (state, action) => {
        const idx = state.entities.findIndex((e) => e.id === action.payload.id);
        if (idx !== -1) state.entities[idx] = action.payload;
      })
      .addCase(deleteEntity.fulfilled, (state, action) => {
        state.entities = state.entities.filter((e) => e.id !== action.payload);
      });
  },
});

export default entitySlice.reducer;
