import { createAsyncThunk, createSlice } from '@reduxjs/toolkit';
import axiosClient from '../api/axiosClient';
import { extractApiError } from '../utils/formatters';

export const fetchCart = createAsyncThunk('cart/fetch', async (_, { rejectWithValue }) => {
  try {
    const { data } = await axiosClient.get('/customer/cart');
    return data;
  } catch (error) {
    return rejectWithValue(extractApiError(error));
  }
});

export const addToCart = createAsyncThunk('cart/addItem', async (payload, { rejectWithValue }) => {
  try {
    const { data } = await axiosClient.post('/customer/cart/items', payload);
    return data;
  } catch (error) {
    return rejectWithValue(extractApiError(error));
  }
});

export const updateCartItem = createAsyncThunk(
  'cart/updateItem',
  async ({ itemId, quantity }, { rejectWithValue }) => {
    try {
      const { data } = await axiosClient.put(`/customer/cart/items/${itemId}`, { quantity });
      return data;
    } catch (error) {
      return rejectWithValue(extractApiError(error));
    }
  }
);

export const removeCartItem = createAsyncThunk('cart/removeItem', async (itemId, { rejectWithValue }) => {
  try {
    const { data } = await axiosClient.delete(`/customer/cart/items/${itemId}`);
    return data;
  } catch (error) {
    return rejectWithValue(extractApiError(error));
  }
});

export const clearCart = createAsyncThunk('cart/clear', async (_, { rejectWithValue }) => {
  try {
    await axiosClient.delete('/customer/cart');
    return { items: [], totalItems: 0, totalQuantity: 0, subtotal: 0, estimatedShipping: 0, total: 0 };
  } catch (error) {
    return rejectWithValue(extractApiError(error));
  }
});

const emptyState = {
  cart: {
    items: [],
    totalItems: 0,
    totalQuantity: 0,
    subtotal: 0,
    estimatedShipping: 0,
    total: 0,
  },
  loading: false,
  error: null,
};

const cartSlice = createSlice({
  name: 'cart',
  initialState: emptyState,
  reducers: {
    resetCartState: () => emptyState,
  },
  extraReducers: (builder) => {
    const handlePending = (state) => {
      state.loading = true;
      state.error = null;
    };
    const handleFulfilled = (state, action) => {
      state.loading = false;
      state.cart = action.payload;
    };
    const handleRejected = (state, action) => {
      state.loading = false;
      state.error = action.payload;
    };

    [fetchCart, addToCart, updateCartItem, removeCartItem, clearCart].forEach((thunk) => {
      builder
        .addCase(thunk.pending, handlePending)
        .addCase(thunk.fulfilled, handleFulfilled)
        .addCase(thunk.rejected, handleRejected);
    });
  },
});

export const { resetCartState } = cartSlice.actions;
export default cartSlice.reducer;
