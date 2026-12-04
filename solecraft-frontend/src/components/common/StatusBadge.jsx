const STYLE_MAP = {
  ACTIVE: 'bg-emerald-50 text-emerald-700 border-emerald-200',
  IN_STOCK: 'bg-emerald-50 text-emerald-700 border-emerald-200',
  DELIVERED: 'bg-emerald-50 text-emerald-700 border-emerald-200',
  SUCCESS: 'bg-emerald-50 text-emerald-700 border-emerald-200',
  CONFIRMED: 'bg-sky-50 text-sky-700 border-sky-200',
  PROCESSING: 'bg-sky-50 text-sky-700 border-sky-200',
  PACKED: 'bg-indigo-50 text-indigo-700 border-indigo-200',
  SHIPPED: 'bg-indigo-50 text-indigo-700 border-indigo-200',
  IN_TRANSIT: 'bg-indigo-50 text-indigo-700 border-indigo-200',
  OUT_FOR_DELIVERY: 'bg-amber-50 text-amber-700 border-amber-200',
  LOW_STOCK: 'bg-amber-50 text-amber-700 border-amber-200',
  PENDING: 'bg-amber-50 text-amber-700 border-amber-200',
  DRAFT: 'bg-neutral-100 text-neutral-600 border-neutral-200',
  INACTIVE: 'bg-neutral-100 text-neutral-600 border-neutral-200',
  RETURN_REQUESTED: 'bg-orange-50 text-orange-700 border-orange-200',
  RETURNED: 'bg-neutral-100 text-neutral-700 border-neutral-200',
  REFUNDED: 'bg-purple-50 text-purple-700 border-purple-200',
  CANCELLED: 'bg-red-50 text-red-700 border-red-200',
  FAILED: 'bg-red-50 text-red-700 border-red-200',
  OUT_OF_STOCK: 'bg-red-50 text-red-700 border-red-200',
  SUSPENDED: 'bg-red-50 text-red-700 border-red-200',
};

export default function StatusBadge({ status }) {
  const key = String(status || '').toUpperCase();
  const cls = STYLE_MAP[key] || 'bg-neutral-100 text-neutral-700 border-neutral-200';
  return (
    <span className={`inline-flex items-center px-2.5 py-0.5 rounded-full text-xs font-medium border ${cls}`}>
      {key.replaceAll('_', ' ') || '—'}
    </span>
  );
}
