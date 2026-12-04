import { useEffect, useState } from 'react';
import { Check, EyeOff, Star, Trash2 } from 'lucide-react';
import { adminService } from '../../services/adminService';
import { useToast } from '../../hooks/useToast';
import LoadingSpinner from '../../components/common/LoadingSpinner';
import ErrorAlert from '../../components/common/ErrorAlert';
import Pagination from '../../components/common/Pagination';
import StatusBadge from '../../components/common/StatusBadge';
import { extractApiError, formatDate } from '../../utils/formatters';

export default function AdminReviewsPage() {
  const [reviewsPage, setReviewsPage] = useState(null);
  const [page, setPage] = useState(0);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const toast = useToast();

  const load = async () => {
    setLoading(true);
    setError('');
    try {
      setReviewsPage(await adminService.getReviews({ page, size: 12 }));
    } catch (err) {
      setError(extractApiError(err));
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    load();
  }, [page]);

  const handleModerate = async (reviewId, approved) => {
    try {
      await adminService.moderateReview(reviewId, approved);
      toast.success(approved ? 'Review approved' : 'Review hidden');
      load();
    } catch (err) {
      toast.error(extractApiError(err));
    }
  };

  const handleDelete = async (reviewId) => {
    try {
      await adminService.deleteReview(reviewId);
      toast.success('Review deleted');
      load();
    } catch (err) {
      toast.error(extractApiError(err));
    }
  };

  const reviews = reviewsPage?.content || [];

  return (
    <div className="space-y-5">
      <div>
        <h1 className="text-2xl font-bold text-neutral-900">Review Moderation</h1>
        <p className="text-sm text-neutral-500">Approve, hide, or remove customer product reviews</p>
      </div>

      {error && <ErrorAlert message={error} onRetry={load} />}

      <div className="bg-white rounded-2xl border border-neutral-200 p-5">
        {loading ? (
          <LoadingSpinner />
        ) : (
          <>
            <div className="space-y-3">
              {reviews.map((r) => (
                <div key={r.id} className="rounded-xl border border-neutral-200 p-4 flex flex-wrap items-start justify-between gap-4">
                  <div className="space-y-1 max-w-2xl">
                    <div className="flex items-center gap-2">
                      <span className="font-semibold text-sm text-neutral-900">{r.productName}</span>
                      <span className="inline-flex items-center gap-0.5 text-xs font-bold text-amber-600">
                        <Star className="h-3.5 w-3.5 fill-current" /> {r.rating}
                      </span>
                      <StatusBadge status={r.approved ? 'ACTIVE' : 'INACTIVE'} />
                    </div>
                    {r.title && <p className="text-sm font-medium text-neutral-800">{r.title}</p>}
                    <p className="text-xs text-neutral-600">{r.comment}</p>
                    <p className="text-[11px] text-neutral-400">
                      By {r.customerName} · Order #{r.orderId} · {formatDate(r.createdAt)}
                    </p>
                  </div>
                  <div className="flex items-center gap-2">
                    <button
                      type="button"
                      onClick={() => handleModerate(r.id, !r.approved)}
                      className="px-3 py-1.5 rounded-full border border-neutral-200 text-xs font-medium inline-flex items-center gap-1 hover:bg-neutral-50"
                    >
                      {r.approved ? <EyeOff className="h-3.5 w-3.5" /> : <Check className="h-3.5 w-3.5" />}
                      {r.approved ? 'Hide' : 'Approve'}
                    </button>
                    <button
                      type="button"
                      onClick={() => handleDelete(r.id)}
                      className="p-2 rounded-full border border-red-200 text-red-600 hover:bg-red-50"
                      aria-label="Delete review"
                    >
                      <Trash2 className="h-3.5 w-3.5" />
                    </button>
                  </div>
                </div>
              ))}
              {reviews.length === 0 && (
                <p className="text-sm text-neutral-500 text-center py-8">No customer reviews yet.</p>
              )}
            </div>
            {reviewsPage && (
              <Pagination
                page={reviewsPage.page}
                totalPages={reviewsPage.totalPages}
                totalElements={reviewsPage.totalElements}
                size={reviewsPage.size}
                onPageChange={setPage}
              />
            )}
          </>
        )}
      </div>
    </div>
  );
}
