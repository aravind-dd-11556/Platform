import { createSlice, createAsyncThunk, type PayloadAction } from '@reduxjs/toolkit';
import { searchService } from '@/services/searchService';
import type { SearchResultItem } from '@/types';

interface SearchState {
  results: SearchResultItem[];
  total: number;
  query: string;
  loading: boolean;
  error: string | null;
}

const initialState: SearchState = {
  results: [],
  total: 0,
  query: '',
  loading: false,
  error: null,
};

export const performSearch = createAsyncThunk(
  'search/perform',
  async ({
    query,
    page = 0,
    size = 20,
    entityId,
  }: {
    query: string;
    page?: number;
    size?: number;
    entityId?: number;
  }) => {
    const result = await searchService.search(query, page, size, entityId);
    return result;
  }
);

const searchSlice = createSlice({
  name: 'search',
  initialState,
  reducers: {
    setQuery(state, action: PayloadAction<string>) {
      state.query = action.payload;
    },
    clearSearch(state) {
      state.results = [];
      state.total = 0;
      state.query = '';
      state.error = null;
    },
  },
  extraReducers: (builder) => {
    builder
      .addCase(performSearch.pending, (state) => {
        state.loading = true;
        state.error = null;
      })
      .addCase(performSearch.fulfilled, (state, action) => {
        state.loading = false;
        state.results = action.payload.results;
        state.total = action.payload.total;
      })
      .addCase(performSearch.rejected, (state, action) => {
        state.loading = false;
        state.error = action.error.message || 'Search failed';
      });
  },
});

export const { setQuery, clearSearch } = searchSlice.actions;
export default searchSlice.reducer;
