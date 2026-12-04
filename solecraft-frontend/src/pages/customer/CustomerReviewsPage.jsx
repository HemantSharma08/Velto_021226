import { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { Star, Trash2 } from 'lucide-react';
import { customerService } from '../../services/customerService';
import { useToast } from '../../hooks/useToast';
import LoadingSpinner from '../../components/common/LoadingSpinner';
import EmptyState from '../../components/common/EmptyState';
import { extractApiError, formatDate } from '../../utils/formatters';

export default function CustomerReviewsPage() {
  const [reviewsPage, setReviewsPage] = useState(null);
  const [loading, setLoading] = useState(true);
  const toast = useToast();

  const load = async () => {
    setLoading(true);
    try {
      setReviewsPage(await customerService.getMyReviews({ page: 0, size: 20 }));
    } catch (err) {
      toast.error(extractApiError(err));
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    load();
  }, []);

  const handleDelete = async (id) => {
    try {
      await customerService.deleteReview(id);
      toast.success('Review removed');
      load();
    } catch (err) {
      toast.error(extractApiError(err));
    }
  };

  if (loading) return <LoadingSpinner label="Loading your reviews..." />;

  const reviews = reviewsPage?.content || [];

  return (
    <div className="max-w-5xl mx-auto px-4 sm:px-6 py-8 space-y-6">
      <div>
        <h1 className="font-serif text-3xl font-semibold text-neutral-900">My Product Reviews</h1>
        <p className="text-sm text-neutral-500 mt-1">Verified feedback on delivered SOLECRAFT footwear</p>
      </div>

      {reviews.length === 0 ? (
        <EmptyState
          title="No reviews written yet"
          description="Once an order is delivered, you can rate and review your sneakers from Order Details."
          action={
            <Link to="/account/orders" className="px-6 py-2.5 rounded-full bg-neutral-900 text-white text-xs font-semibold">
              View My Orders
            </Link>
          }
        />
      ) : (
        <div className="space-y-3">
          {reviews.map((r) => (
            <div key={r.id} className="bg-white rounded-2xl border border-neutral-200 p-5 flex items-start justify-between gap-4">
              <div className="space-y-1">
                <div className="flex items-center gap-2">
                  <Link to={`/products/${r.productId}`} className="font-bold text-sm text-neutral-900 hover:underline">
                    {r.productName}
                  </Link>
                  <span className="inline-flex items-center gap-0.5 text-xs font-bold text-amber-500">
                    <Star className="h-3.5 w-3.5 fill-current" /> {r.rating}
                  </span>
                </div>
                {r.title && <p className="text-sm font-medium text-neutral-800">{r.title}</p>}
                <p className="text-xs text-neutral-600">{r.comment}</p>
                <p className="text-[11px] text-neutral-400">{formatDate(r.createdAt)}</p>
              </div>
              <button
                type="button"
                onClick={() => handleDelete(r.id)}
                className="p-2 rounded-full border border-red-200 text-red-600 hover:bg-red-50"
                aria-label="Delete review"
              >
                <Trash2 className="h-3.5 w-3.5" />
              </button>
            </div>
          ))}
        </div>
      )}
    </div>
  );
}
