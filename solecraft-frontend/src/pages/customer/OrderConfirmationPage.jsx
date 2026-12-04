import { useEffect, useState } from 'react';
import { Link, useParams } from 'react-router-dom';
import { CheckCircle2 } from 'lucide-react';
import { customerService } from '../../services/customerService';
import LoadingSpinner from '../../components/common/LoadingSpinner';
import StatusBadge from '../../components/common/StatusBadge';
import { formatCurrency } from '../../utils/formatters';

export default function OrderConfirmationPage() {
  const { orderId } = useParams();
  const [order, setOrder] = useState(null);
  const [loading, setLoading] = useState(true);

  useEffect(() => {
    customerService
      .getMyOrderById(orderId)
      .then(setOrder)
      .finally(() => setLoading(false));
  }, [orderId]);

  if (loading) return <LoadingSpinner label="Loading order confirmation..." />;
  if (!order) return null;

  return (
    <div className="max-w-2xl mx-auto px-4 py-12">
      <div className="bg-white rounded-3xl border border-neutral-200 p-8 text-center space-y-5 shadow-sm">
        <div className="h-14 w-14 rounded-full bg-emerald-50 text-emerald-600 flex items-center justify-center mx-auto">
          <CheckCircle2 className="h-8 w-8" />
        </div>
        <div>
          <h1 className="font-serif text-3xl font-semibold text-neutral-900">Thank you for your order!</h1>
          <p className="text-sm text-neutral-500 mt-1">
            Order <span className="font-semibold text-neutral-900">{order.orderNumber}</span> has been recorded.
          </p>
        </div>

        <div className="rounded-2xl bg-neutral-50 p-4 text-left text-xs space-y-2">
          <div className="flex justify-between">
            <span className="text-neutral-500">Order Status</span>
            <StatusBadge status={order.orderStatus} />
          </div>
          <div className="flex justify-between">
            <span className="text-neutral-500">Payment ({order.paymentMethod})</span>
            <StatusBadge status={order.paymentStatus} />
          </div>
          <div className="flex justify-between pt-2 border-t border-neutral-200 text-sm font-bold">
            <span>Total Paid / Payable</span>
            <span>{formatCurrency(order.totalAmount)}</span>
          </div>
        </div>

        <div className="flex flex-wrap justify-center gap-3 pt-2">
          <Link
            to={`/account/orders/${order.id}/track`}
            className="px-6 py-2.5 rounded-full bg-neutral-900 text-white text-xs font-semibold hover:bg-[#8B6B4D]"
          >
            Track Order
          </Link>
          <Link
            to={`/account/orders/${order.id}`}
            className="px-6 py-2.5 rounded-full border border-neutral-200 text-xs font-semibold text-neutral-800 hover:bg-neutral-50"
          >
            View Order Details
          </Link>
          <Link to="/shop" className="px-6 py-2.5 rounded-full text-xs font-medium text-neutral-600 hover:underline">
            Continue Shopping
          </Link>
        </div>
      </div>
    </div>
  );
}
