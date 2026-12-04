import { createSlice } from '@reduxjs/toolkit';

let nextId = 1;

const toastSlice = createSlice({
  name: 'toast',
  initialState: {
    items: [],
  },
  reducers: {
    addToast: (state, action) => {
      const { type = 'info', message, title } = action.payload;
      state.items.push({
        id: nextId++,
        type,
        title: title || (type === 'error' ? 'Error' : type === 'success' ? 'Success' : 'Notice'),
        message,
      });
    },
    removeToast: (state, action) => {
      state.items = state.items.filter((t) => t.id !== action.payload);
    },
  },
});

export const { addToast, removeToast } = toastSlice.actions;
export default toastSlice.reducer;
