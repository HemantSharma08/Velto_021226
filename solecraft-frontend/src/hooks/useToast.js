import { useCallback } from 'react';
import { useDispatch } from 'react-redux';
import { addToast } from '../store/toastSlice';

export function useToast() {
  const dispatch = useDispatch();

  const showToast = useCallback(
    (message, type = 'info', title) => {
      dispatch(addToast({ message, type, title }));
    },
    [dispatch]
  );

  return {
    success: (msg, title) => showToast(msg, 'success', title),
    error: (msg, title) => showToast(msg, 'error', title),
    info: (msg, title) => showToast(msg, 'info', title),
  };
}
