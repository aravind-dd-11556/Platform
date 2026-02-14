import { createSlice, createAsyncThunk, type PayloadAction } from '@reduxjs/toolkit';
import { viewService } from '@/services/viewService';
import type { ViewDefinition, ViewCreateRequest, ViewUpdateRequest } from '@/types';

interface ViewState {
  views: ViewDefinition[];
  activeViewId: number | null;
  loading: boolean;
  error: string | null;
}

const initialState: ViewState = {
  views: [],
  activeViewId: null,
  loading: false,
  error: null,
};

export const fetchViews = createAsyncThunk(
  'views/fetchAll',
  async (entityDefinitionId: number) => {
    const response = await viewService.getViews(entityDefinitionId);
    return response.data;
  }
);

export const createView = createAsyncThunk(
  'views/create',
  async (request: ViewCreateRequest) => {
    return await viewService.createView(request);
  }
);

export const updateView = createAsyncThunk(
  'views/update',
  async ({ id, request }: { id: number; request: ViewUpdateRequest }) => {
    return await viewService.updateView(id, request);
  }
);

export const deleteView = createAsyncThunk(
  'views/delete',
  async (id: number) => {
    await viewService.deleteView(id);
    return id;
  }
);

export const setDefaultView = createAsyncThunk(
  'views/setDefault',
  async (id: number) => {
    return await viewService.setDefault(id);
  }
);

const viewSlice = createSlice({
  name: 'views',
  initialState,
  reducers: {
    setActiveView(state, action: PayloadAction<number | null>) {
      state.activeViewId = action.payload;
    },
    clearViews(state) {
      state.views = [];
      state.activeViewId = null;
      state.error = null;
    },
  },
  extraReducers: (builder) => {
    builder
      .addCase(fetchViews.pending, (state) => {
        state.loading = true;
        state.error = null;
      })
      .addCase(fetchViews.fulfilled, (state, action) => {
        state.loading = false;
        state.views = action.payload;
      })
      .addCase(fetchViews.rejected, (state, action) => {
        state.loading = false;
        state.error = action.error.message || 'Failed to fetch views';
      })
      .addCase(createView.fulfilled, (state, action) => {
        state.views.push(action.payload);
      })
      .addCase(updateView.fulfilled, (state, action) => {
        const idx = state.views.findIndex((v) => v.id === action.payload.id);
        if (idx !== -1) state.views[idx] = action.payload;
      })
      .addCase(deleteView.fulfilled, (state, action) => {
        state.views = state.views.filter((v) => v.id !== action.payload);
        if (state.activeViewId === action.payload) state.activeViewId = null;
      })
      .addCase(setDefaultView.fulfilled, (state, action) => {
        // Unset all defaults, then set the new one
        state.views.forEach((v) => { v.isDefault = false; });
        const idx = state.views.findIndex((v) => v.id === action.payload.id);
        if (idx !== -1) state.views[idx] = action.payload;
      });
  },
});

export const { setActiveView, clearViews } = viewSlice.actions;
export default viewSlice.reducer;
