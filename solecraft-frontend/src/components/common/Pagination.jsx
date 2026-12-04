import { ChevronLeft, ChevronRight } from 'lucide-react';

export default function Pagination({ page = 0, totalPages = 0, totalElements = 0, size = 12, onPageChange }) {
  if (totalPages <= 1) return null;

  const start = page * size + 1;
  const end = Math.min((page + 1) * size, totalElements);

  return (
    <div className="flex flex-wrap items-center justify-between gap-4 pt-4">
      <p className="text-xs text-neutral-500">
        Showing <span className="font-medium text-neutral-900">{start}</span> to{' '}
        <span className="font-medium text-neutral-900">{end}</span> of{' '}
        <span className="font-medium text-neutral-900">{totalElements}</span> results
      </p>
      <div className="flex items-center gap-1.5">
        <button
          disabled={page <= 0}
          onClick={() => onPageChange(page - 1)}
          className="h-8 w-8 rounded-full border border-neutral-200 bg-white flex items-center justify-center text-neutral-700 hover:bg-neutral-100 disabled:opacity-40 disabled:cursor-not-allowed"
          aria-label="Previous page"
        >
          <ChevronLeft className="h-4 w-4" />
        </button>
        {Array.from({ length: totalPages }).slice(0, 7).map((_, idx) => (
          <button
            key={idx}
            onClick={() => onPageChange(idx)}
            className={`h-8 min-w-8 px-2.5 rounded-full text-xs font-medium transition ${
              idx === page
                ? 'bg-neutral-900 text-white'
                : 'border border-neutral-200 bg-white text-neutral-700 hover:bg-neutral-100'
            }`}
          >
            {idx + 1}
          </button>
        ))}
        <button
          disabled={page >= totalPages - 1}
          onClick={() => onPageChange(page + 1)}
          className="h-8 w-8 rounded-full border border-neutral-200 bg-white flex items-center justify-center text-neutral-700 hover:bg-neutral-100 disabled:opacity-40 disabled:cursor-not-allowed"
          aria-label="Next page"
        >
          <ChevronRight className="h-4 w-4" />
        </button>
      </div>
    </div>
  );
}
