import { createSlice, createAsyncThunk } from '@reduxjs/toolkit';
import { authService } from '@/services/authService';
import type { UserInfo, LoginRequest, RegisterRequest } from '@/types';

interface AuthState {
  user: UserInfo | null;
  token: string | null;
  isAuthenticated: boolean;
  loading: boolean;
  error: string | null;
  // MFA challenge state
  mfaRequired: boolean;
  mfaToken: string | null;
  // Password expiry state
  passwordExpired: boolean;
}

const initialState: AuthState = {
  user: null,
  token: authService.getToken(),
  isAuthenticated: !!authService.getToken(),
  loading: false,
  error: null,
  mfaRequired: false,
  mfaToken: null,
  passwordExpired: false,
};

export const login = createAsyncThunk('auth/login', async (request: LoginRequest) => {
  const auth = await authService.login(request);
  return auth;
});

export const verifyMfa = createAsyncThunk(
  'auth/verifyMfa',
  async ({ mfaToken, code }: { mfaToken: string; code: string }) => {
    const auth = await authService.verifyMfa(mfaToken, code);
    return auth;
  }
);

export const register = createAsyncThunk('auth/register', async (request: RegisterRequest) => {
  const auth = await authService.register(request);
  return auth;
});

export const fetchCurrentUser = createAsyncThunk('auth/fetchCurrentUser', async () => {
  const user = await authService.getMe();
  return user;
});

const authSlice = createSlice({
  name: 'auth',
  initialState,
  reducers: {
    logout(state) {
      authService.logout();
      state.user = null;
      state.token = null;
      state.isAuthenticated = false;
      state.error = null;
      state.mfaRequired = false;
      state.mfaToken = null;
      state.passwordExpired = false;
    },
    clearAuthError(state) {
      state.error = null;
    },
    clearMfaState(state) {
      state.mfaRequired = false;
      state.mfaToken = null;
    },
    setTokens(state, action: { payload: { token: string } }) {
      state.token = action.payload.token;
      state.isAuthenticated = true;
    },
  },
  extraReducers: (builder) => {
    builder
      // login
      .addCase(login.pending, (state) => {
        state.loading = true;
        state.error = null;
      })
      .addCase(login.fulfilled, (state, action) => {
        state.loading = false;
        if (action.payload.mfaRequired) {
          state.mfaRequired = true;
          state.mfaToken = action.payload.token;
        } else {
          state.token = action.payload.token;
          state.user = action.payload.user;
          state.isAuthenticated = true;
          state.passwordExpired = action.payload.passwordExpired || false;
        }
      })
      .addCase(login.rejected, (state, action) => {
        state.loading = false;
        state.error = (action.error as { message?: string })?.message || 'Login failed';
      })
      // verifyMfa
      .addCase(verifyMfa.pending, (state) => {
        state.loading = true;
        state.error = null;
      })
      .addCase(verifyMfa.fulfilled, (state, action) => {
        state.loading = false;
        state.token = action.payload.token;
        state.user = action.payload.user;
        state.isAuthenticated = true;
        state.mfaRequired = false;
        state.mfaToken = null;
        state.passwordExpired = action.payload.passwordExpired || false;
      })
      .addCase(verifyMfa.rejected, (state, action) => {
        state.loading = false;
        state.error = (action.error as { message?: string })?.message || 'MFA verification failed';
      })
      // register
      .addCase(register.pending, (state) => {
        state.loading = true;
        state.error = null;
      })
      .addCase(register.fulfilled, (state, action) => {
        state.loading = false;
        state.token = action.payload.token;
        state.user = action.payload.user;
        state.isAuthenticated = true;
      })
      .addCase(register.rejected, (state, action) => {
        state.loading = false;
        state.error = (action.error as { message?: string })?.message || 'Registration failed';
      })
      // fetchCurrentUser
      .addCase(fetchCurrentUser.pending, (state) => {
        state.loading = true;
      })
      .addCase(fetchCurrentUser.fulfilled, (state, action) => {
        state.loading = false;
        state.user = action.payload;
      })
      .addCase(fetchCurrentUser.rejected, (state) => {
        state.loading = false;
        state.token = null;
        state.isAuthenticated = false;
        authService.logout();
      });
  },
});

export const { logout, clearAuthError, clearMfaState, setTokens } = authSlice.actions;
export default authSlice.reducer;
