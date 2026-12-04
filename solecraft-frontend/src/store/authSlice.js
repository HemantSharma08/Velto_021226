import { createAsyncThunk, createSlice } from '@reduxjs/toolkit';
import axiosClient, { getStoredSession, saveStoredSession } from '../api/axiosClient';
import { extractApiError } from '../utils/formatters';

export const loginUser = createAsyncThunk('auth/login', async (credentials, { rejectWithValue }) => {
  try {
    const { data } = await axiosClient.post('/auth/login', credentials);
    const session = {
      accessToken: data.accessToken,
      expiresAt: Date.now() + (data.expiresIn || 3600) * 1000,
      user: {
        id: data.id,
        name: data.name,
        email: data.email,
        status: data.status,
        roles: data.roles || [],
      },
    };
    saveStoredSession(session);
    return session;
  } catch (error) {
    return rejectWithValue(extractApiError(error, 'Invalid email or password.'));
  }
});

export const registerUser = createAsyncThunk('auth/register', async (payload, { rejectWithValue }) => {
  try {
    const { data } = await axiosClient.post('/auth/register', payload);
    return data;
  } catch (error) {
    return rejectWithValue(extractApiError(error, 'Registration failed.'));
  }
});

const initialSession = getStoredSession();

const authSlice = createSlice({
  name: 'auth',
  initialState: {
    accessToken: initialSession?.accessToken || null,
    expiresAt: initialSession?.expiresAt || null,
    user: initialSession?.user || null,
    loading: false,
    error: null,
  },
  reducers: {
    logout: (state) => {
      state.accessToken = null;
      state.expiresAt = null;
      state.user = null;
      state.error = null;
      saveStoredSession(null);
    },
    updateAuthUser: (state, action) => {
      if (state.user) {
        state.user = { ...state.user, ...action.payload };
        const session = getStoredSession();
        if (session) {
          saveStoredSession({ ...session, user: state.user });
        }
      }
    },
    clearAuthError: (state) => {
      state.error = null;
    },
  },
  extraReducers: (builder) => {
    builder
      .addCase(loginUser.pending, (state) => {
        state.loading = true;
        state.error = null;
      })
      .addCase(loginUser.fulfilled, (state, action) => {
        state.loading = false;
        state.accessToken = action.payload.accessToken;
        state.expiresAt = action.payload.expiresAt;
        state.user = action.payload.user;
      })
      .addCase(loginUser.rejected, (state, action) => {
        state.loading = false;
        state.error = action.payload;
      })
      .addCase(registerUser.pending, (state) => {
        state.loading = true;
        state.error = null;
      })
      .addCase(registerUser.fulfilled, (state) => {
        state.loading = false;
      })
      .addCase(registerUser.rejected, (state, action) => {
        state.loading = false;
        state.error = action.payload;
      });
  },
});

export const { logout, updateAuthUser, clearAuthError } = authSlice.actions;
export default authSlice.reducer;
