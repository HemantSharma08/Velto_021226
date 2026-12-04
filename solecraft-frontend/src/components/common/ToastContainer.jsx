import { useEffect } from 'react';
import { useDispatch, useSelector } from 'react-redux';
import { CheckCircle2, AlertCircle, Info, X } from 'lucide-react';
import { removeToast } from '../../store/toastSlice';

export default function ToastContainer() {
  const toasts = useSelector((state) => state.toast.items);
  const dispatch = useDispatch();

  useEffect(() => {
    if (toasts.length === 0) return;
    const timers = toasts.map((t) =>
      setTimeout(() => dispatch(removeToast(t.id)), 4000)
    );
    return () => timers.forEach(clearTimeout);
  }, [toasts, dispatch]);

  if (toasts.length === 0) return null;

  return (
    <div className="fixed bottom-5 right-5 z-50 flex flex-col gap-2.5 max-w-sm w-full pointer-events-none">
      {toasts.map((toast) => {
        const isError = toast.type === 'error';
        const isSuccess = toast.type === 'success';
        const Icon = isError ? AlertCircle : isSuccess ? CheckCircle2 : Info;
        const border = isError
          ? 'border-red-200 bg-white'
          : isSuccess
            ? 'border-emerald-200 bg-white'
            : 'border-neutral-200 bg-white';
        const iconColor = isError
          ? 'text-red-600'
          : isSuccess
            ? 'text-emerald-600'
            : 'text-neutral-700';

        return (
          <div
            key={toast.id}
            className={`pointer-events-auto flex items-start gap-3 rounded-xl border p-4 shadow-lg ${border}`}
          >
            <Icon className={`h-5 w-5 shrink-0 mt-0.5 ${iconColor}`} />
            <div className="flex-1 min-w-0">
              <p className="text-sm font-semibold text-neutral-900">{toast.title}</p>
              <p className="text-xs text-neutral-600 mt-0.5 break-words">{toast.message}</p>
            </div>
            <button
              onClick={() => dispatch(removeToast(toast.id))}
              className="text-neutral-400 hover:text-neutral-700"
              aria-label="Close"
            >
              <X className="h-4 w-4" />
            </button>
          </div>
        );
      })}
    </div>
  );
}
