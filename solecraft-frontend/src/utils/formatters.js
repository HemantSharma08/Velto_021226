export const API_BASE_URL = import.meta.env.VITE_API_BASE_URL || 'http://localhost:1234';

export function resolveImageUrl(url) {
  if (!url) {
    return 'https://images.unsplash.com/photo-1542291026-7eec264c27ff?auto=format&fit=crop&w=800&q=80';
  }
  if (url.startsWith('http://') || url.startsWith('https://') || url.startsWith('data:')) {
    return url;
  }
  if (url.startsWith('/')) {
    return `${API_BASE_URL}${url}`;
  }
  return `${API_BASE_URL}/${url}`;
}

export function formatCurrency(amount) {
  const numeric = Number(amount ?? 0);
  return new Intl.NumberFormat('en-IN', {
    style: 'currency',
    currency: 'INR',
    maximumFractionDigits: 2,
  }).format(Number.isNaN(numeric) ? 0 : numeric);
}

export function formatDate(dateString) {
  if (!dateString) return '—';
  return new Date(dateString).toLocaleDateString('en-IN', {
    day: '2-digit',
    month: 'short',
    year: 'numeric',
  });
}

export function formatDateTime(dateString) {
  if (!dateString) return '—';
  return new Date(dateString).toLocaleString('en-IN', {
    day: '2-digit',
    month: 'short',
    year: 'numeric',
    hour: '2-digit',
    minute: '2-digit',
  });
}

export function extractApiError(error, fallback = 'Something went wrong. Please try again.') {
  const data = error?.response?.data;
  if (data?.details && typeof data.details === 'object') {
    const firstMsg = Object.values(data.details)[0];
    if (firstMsg) return String(firstMsg);
  }
  if (data?.message) return data.message;
  if (error?.message) return error.message;
  return fallback;
}

export function hasAnyRole(userRoles = [], allowedRoles = []) {
  if (!allowedRoles || allowedRoles.length === 0) return true;
  return userRoles.some((r) => allowedRoles.includes(r));
}
