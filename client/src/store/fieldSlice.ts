import { createSlice, createAsyncThunk } from '@reduxjs/toolkit';
import { fieldService } from '@/services/fieldService';
import type { FieldDefinition, FieldCreateRequest, FieldUpdateRequest } from '@/types';

interface FieldState {
  fields: FieldDefinition[];
  loading: boolean;
  error: string | null;
}

const initialState: FieldState = {
  fields: [],
  loading: false,
  error: null,
};

export const fetchFields = createAsyncThunk(
  'fields/fetchAll',
  async (entityId: number) => {
    const response = await fieldService.getFields(entityId);
    return response.data;
  }
);

export const createField = createAsyncThunk(
  'fields/create',
  async ({ entityId, request }: { entityId: number; request: FieldCreateRequest }) => {
    return await fieldService.createField(entityId, request);
  }
);

export const updateField = createAsyncThunk(
  'fields/update',
  async ({
    entityId,
    fieldId,
    request,
  }: {
    entityId: number;
    fieldId: number;
    request: FieldUpdateRequest;
  }) => {
    return await fieldService.updateField(entityId, fieldId, request);
  }
);

export const deleteField = createAsyncThunk(
  'fields/delete',
  async ({ entityId, fieldId }: { entityId: number; fieldId: number }) => {
    await fieldService.deleteField(entityId, fieldId);
    return fieldId;
  }
);

const fieldSlice = createSlice({
  name: 'fields',
  initialState,
  reducers: {
    clearFields(state) {
      state.fields = [];
      state.error = null;
    },
  },
  extraReducers: (builder) => {
    builder
      .addCase(fetchFields.pending, (state) => {
        state.loading = true;
        state.error = null;
      })
      .addCase(fetchFields.fulfilled, (state, action) => {
        state.loading = false;
        state.fields = action.payload;
      })
      .addCase(fetchFields.rejected, (state, action) => {
        state.loading = false;
        state.error = action.error.message || 'Failed to fetch fields';
      })
      .addCase(createField.fulfilled, (state, action) => {
        state.fields.push(action.payload);
      })
      .addCase(updateField.fulfilled, (state, action) => {
        const idx = state.fields.findIndex((f) => f.id === action.payload.id);
        if (idx !== -1) state.fields[idx] = action.payload;
      })
      .addCase(deleteField.fulfilled, (state, action) => {
        state.fields = state.fields.filter((f) => f.id !== action.payload);
      });
  },
});

export const { clearFields } = fieldSlice.actions;
export default fieldSlice.reducer;
