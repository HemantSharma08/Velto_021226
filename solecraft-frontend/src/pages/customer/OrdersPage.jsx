import { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { customerService } from '../../services/customerService';
import LoadingSpinner from '../../components/common/LoadingSpinner';
import ErrorAlert from '../../components/common/ErrorAlert';
import EmptyState from '../../components/common/EmptyState';
import Pagination from '../../components/common/Pagination';
import StatusBadge from '../../components/common/StatusBadge';
import { extractApiError, formatCurrency, formatDateTime } from '../../utils/formatters';

export default function OrdersPage() {
  const [ordersPage, setOrdersPage] = useState(null);
  const [page, setPage] = useState(0);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');

  const load = async () => {
    setLoading(true);
    setError('');
    try {
      setOrdersPage(await customerService.getMyOrders({ page, size: 10 }));
    } catch (err) {
      setError(extractApiError(err));
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    load();
  }, [page]);

  const orders = ordersPage?.content || [];

  return (
    <div className="max-w-6xl mx-auto px-4 sm:px-6 py-8 space-y-6">
      <div>
        <h1 className="font-serif text-3xl font-semibold text-neutral-900">My Orders</h1>
        <p className="text-sm text-neutral-500 mt-1">Track shipments, review purchases, or manage cancellations</p>
      </div>

      {error && <ErrorAlert message={error} onRetry={load} />}

      {loading ? (
        <LoadingSpinner label="Loading orders..." />
      ) : orders.length === 0 ? (
        <EmptyState
          title="No orders yet"
          description="When you place an order, you can track its progress and delivery here."
          action={
            <Link to="/shop" className="px-6 py-2.5 rounded-full bg-neutral-900 text-white text-xs font-semibold">
              Explore Shoes
            </Link>
          }
        />
      ) : (
        <div className="space-y-3">
          {orders.map((o) => (
            <div key={o.id} className="bg-white rounded-2xl border border-neutral-200 p-5 flex flex-wrap items-center justify-between gap-4">
              <div className="space-y-1">
                <div className="flex items-center gap-2.5">
                  <span className="text-sm font-bold text-neutral-900">{o.orderNumber}</span>
                  <StatusBadge status={o.orderStatus} />
                  <StatusBadge status={o.paymentStatus} />
                </div>
                <p className="text-xs text-neutral-500">
                  {o.itemCount} items · {o.paymentMethod} · Placed {formatDateTime(o.createdAt)}
                </p>
              </div>
              <div className="flex items-center gap-3">
                <span className="text-base font-bold text-neutral-900">{formatCurrency(o.totalAmount)}</span>
                <Link
                  to={`/account/orders/${o.id}/track`}
                  className="px-4 py-2 rounded-full border border-neutral-200 text-xs font-medium hover:bg-neutral-50"
                >
                  Track
                </Link>
                <Link
                  to={`/account/orders/${o.id}`}
                  className="px-4 py-2 rounded-full bg-neutral-900 text-white text-xs font-medium hover:bg-[#8B6B4D]"
                >
                  Details
                </Link>
              </div>
            </div>
          ))}
          {ordersPage && (
            <Pagination
              page={ordersPage.page}
              totalPages={ordersPage.totalPages}
              totalElements={ordersPage.totalElements}
              size={ordersPage.size}
              onPageChange={setPage}
            />
          )}
        </div>
      )}
    </div>
  );
}
