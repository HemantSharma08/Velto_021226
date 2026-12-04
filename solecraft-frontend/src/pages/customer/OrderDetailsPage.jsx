import { useEffect, useState } from 'react';
import { Link, useParams } from 'react-router-dom';
import { Star, Truck, X } from 'lucide-react';
import { customerService } from '../../services/customerService';
import { useToast } from '../../hooks/useToast';
import LoadingSpinner from '../../components/common/LoadingSpinner';
import ErrorAlert from '../../components/common/ErrorAlert';
import StatusBadge from '../../components/common/StatusBadge';
import { extractApiError, formatCurrency, formatDateTime, resolveImageUrl } from '../../utils/formatters';

export default function OrderDetailsPage() {
  const { orderId } = useParams();
  const [order, setOrder] = useState(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [reviewTarget, setReviewTarget] = useState(null);
  const [reviewForm, setReviewForm] = useState({ rating: 5, title: '', comment: '' });
  const toast = useToast();

  const load = async () => {
    setLoading(true);
    setError('');
    try {
      setOrder(await customerService.getMyOrderById(orderId));
    } catch (err) {
      setError(extractApiError(err));
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    load();
  }, [orderId]);

  const handleCancel = async () => {
    const reason = window.prompt('Reason for cancelling this order:');
    if (!reason) return;
    try {
      setOrder(await customerService.cancelOrder(order.id, reason));
      toast.success('Order cancelled and stock restored');
    } catch (err) {
      toast.error(extractApiError(err));
    }
  };

  const handleReturn = async () => {
    const reason = window.prompt('Reason for returning this order:');
    if (!reason) return;
    try {
      setOrder(await customerService.requestReturn(order.id, reason));
      toast.success('Return request submitted');
    } catch (err) {
      toast.error(extractApiError(err));
    }
  };

  const handleSubmitReview = async (e) => {
    e.preventDefault();
    if (!reviewTarget) return;
    try {
      await customerService.createReview({
        productId: reviewTarget.productId,
        orderId: order.id,
        rating: Number(reviewForm.rating),
        title: reviewForm.title.trim(),
        comment: reviewForm.comment.trim(),
      });
      toast.success('Review submitted! Thank you.');
      setReviewTarget(null);
      setReviewForm({ rating: 5, title: '', comment: '' });
    } catch (err) {
      toast.error(extractApiError(err));
    }
  };

  if (loading) return <LoadingSpinner label="Loading order details..." />;
  if (error) return <div className="max-w-5xl mx-auto p-6"><ErrorAlert message={error} onRetry={load} /></div>;
  if (!order) return null;

  const cancellable = ['PENDING', 'CONFIRMED', 'PROCESSING', 'PACKED'].includes(order.orderStatus);

  return (
    <div className="max-w-5xl mx-auto px-4 sm:px-6 py-8 space-y-6">
      <div className="flex flex-wrap items-center justify-between gap-4">
        <div>
          <Link to="/account/orders" className="text-xs text-neutral-500 hover:underline">← Back to My Orders</Link>
          <h1 className="mt-1 font-serif text-3xl font-semibold text-neutral-900">{order.orderNumber}</h1>
          <p className="text-xs text-neutral-500">Placed on {formatDateTime(order.createdAt)}</p>
        </div>
        <div className="flex flex-wrap items-center gap-2">
          <Link
            to={`/account/orders/${order.id}/track`}
            className="px-4 py-2 rounded-full bg-neutral-900 text-white text-xs font-semibold inline-flex items-center gap-1.5"
          >
            <Truck className="h-3.5 w-3.5" />
            Track Order
          </Link>
          {order.paymentMethod === 'ONLINE' && order.paymentStatus !== 'SUCCESS' && order.orderStatus !== 'CANCELLED' && (
            <Link
              to={`/payment/${order.id}`}
              className="px-4 py-2 rounded-full bg-[#8B6B4D] text-white text-xs font-semibold"
            >
              Complete Payment
            </Link>
          )}
          {cancellable && (
            <button
              type="button"
              onClick={handleCancel}
              className="px-4 py-2 rounded-full border border-red-200 text-red-600 text-xs font-medium hover:bg-red-50"
            >
              Cancel Order
            </button>
          )}
          {order.orderStatus === 'DELIVERED' && (
            <button
              type="button"
              onClick={handleReturn}
              className="px-4 py-2 rounded-full border border-neutral-200 text-xs font-medium hover:bg-neutral-50"
            >
              Request Return
            </button>
          )}
        </div>
      </div>

      <div className="grid grid-cols-1 md:grid-cols-2 gap-4">
        <div className="bg-white rounded-2xl border border-neutral-200 p-5 text-xs space-y-1">
          <p className="font-semibold text-neutral-900 mb-2">Delivery Address Snapshot</p>
          <p className="font-medium text-neutral-900">{order.shippingAddress?.fullName}</p>
          <p className="text-neutral-600">{order.shippingAddress?.addressLine1}</p>
          <p className="text-neutral-600">
            {order.shippingAddress?.city}, {order.shippingAddress?.state} {order.shippingAddress?.postalCode}
          </p>
          <p className="text-neutral-500">Phone: {order.shippingAddress?.phone}</p>
        </div>

        <div className="bg-white rounded-2xl border border-neutral-200 p-5 text-xs space-y-2">
          <div className="flex justify-between">
            <span className="text-neutral-500">Order Status</span>
            <StatusBadge status={order.orderStatus} />
          </div>
          <div className="flex justify-between">
            <span className="text-neutral-500">Payment ({order.paymentMethod})</span>
            <StatusBadge status={order.paymentStatus} />
          </div>
          <div className="flex justify-between pt-2 border-t border-neutral-100">
            <span className="text-neutral-500">Subtotal</span>
            <span>{formatCurrency(order.subtotal)}</span>
          </div>
          <div className="flex justify-between">
            <span className="text-neutral-500">Shipping</span>
            <span>{formatCurrency(order.shippingCharge)}</span>
          </div>
          <div className="flex justify-between font-bold text-sm pt-2 border-t border-neutral-200">
            <span>Total</span>
            <span>{formatCurrency(order.totalAmount)}</span>
          </div>
        </div>
      </div>

      {/* Items */}
      <div className="bg-white rounded-2xl border border-neutral-200 p-5 space-y-3">
        <h2 className="text-sm font-bold text-neutral-900">Purchased Pairs</h2>
        <div className="divide-y divide-neutral-100">
          {(order.items || []).map((item) => (
            <div key={item.id} className="py-3 flex flex-wrap items-center justify-between gap-4">
              <div className="flex items-center gap-3">
                <img
                  src={resolveImageUrl(item.imageUrl)}
                  alt={item.productName}
                  className="h-14 w-16 rounded-xl object-cover bg-neutral-100"
                />
                <div>
                  <Link to={`/products/${item.productId}`} className="text-sm font-semibold text-neutral-900 hover:underline">
                    {item.productName}
                  </Link>
                  <p className="text-xs text-neutral-500">
                    Size {item.size} · {item.color} · SKU {item.sku} · Qty {item.quantity}
                  </p>
                </div>
              </div>
              <div className="flex items-center gap-3">
                <span className="text-sm font-bold">{formatCurrency(item.lineTotal)}</span>
                {order.orderStatus === 'DELIVERED' && (
                  <button
                    type="button"
                    onClick={() => setReviewTarget(item)}
                    className="px-3 py-1.5 rounded-full border border-neutral-200 text-xs font-medium inline-flex items-center gap-1 hover:bg-neutral-50"
                  >
                    <Star className="h-3.5 w-3.5 text-amber-500" />
                    Write Review
                  </button>
                )}
              </div>
            </div>
          ))}
        </div>
      </div>

      {/* Review Modal */}
      {reviewTarget && (
        <div className="fixed inset-0 z-50 flex items-center justify-center bg-black/40 p-4">
          <div className="w-full max-w-md bg-white rounded-2xl p-6 shadow-xl">
            <div className="flex justify-between items-center mb-3">
              <h3 className="text-base font-bold">Review {reviewTarget.productName}</h3>
              <button type="button" onClick={() => setReviewTarget(null)}><X className="h-4 w-4" /></button>
            </div>
            <form onSubmit={handleSubmitReview} className="space-y-3">
              <div>
                <label className="text-xs font-medium text-neutral-700">Rating (1-5)</label>
                <select
                  value={reviewForm.rating}
                  onChange={(e) => setReviewForm({ ...reviewForm, rating: e.target.value })}
                  className="mt-1 w-full h-10 px-3 rounded-xl border border-neutral-200 text-sm"
                >
                  {[5, 4, 3, 2, 1].map((n) => (
                    <option key={n} value={n}>{n} Stars</option>
                  ))}
                </select>
              </div>
              <div>
                <label className="text-xs font-medium text-neutral-700">Title</label>
                <input
                  type="text"
                  value={reviewForm.title}
                  onChange={(e) => setReviewForm({ ...reviewForm, title: e.target.value })}
                  placeholder="Headline for your review"
                  className="mt-1 w-full h-10 px-3 rounded-xl border border-neutral-200 text-sm"
                />
              </div>
              <div>
                <label className="text-xs font-medium text-neutral-700">Your Review *</label>
                <textarea
                  rows={3}
                  required
                  minLength={5}
                  value={reviewForm.comment}
                  onChange={(e) => setReviewForm({ ...reviewForm, comment: e.target.value })}
                  placeholder="How is the comfort, sizing, and grip?"
                  className="mt-1 w-full p-3 rounded-xl border border-neutral-200 text-sm"
                />
              </div>
              <button type="submit" className="w-full h-10 rounded-full bg-neutral-900 text-white text-xs font-semibold">
                Submit Verified Review
              </button>
            </form>
          </div>
        </div>
      )}
    </div>
  );
}
