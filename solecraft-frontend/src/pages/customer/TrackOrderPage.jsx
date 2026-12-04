import { useEffect, useState } from 'react';
import { Link, useParams } from 'react-router-dom';
import { CheckCircle2, Truck } from 'lucide-react';
import { customerService } from '../../services/customerService';
import LoadingSpinner from '../../components/common/LoadingSpinner';
import ErrorAlert from '../../components/common/ErrorAlert';
import StatusBadge from '../../components/common/StatusBadge';
import { extractApiError, formatDate, formatDateTime } from '../../utils/formatters';

export default function TrackOrderPage() {
  const { orderId } = useParams();
  const [tracking, setTracking] = useState(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');

  useEffect(() => {
    customerService
      .trackOrder(orderId)
      .then(setTracking)
      .catch((err) => setError(extractApiError(err)))
      .finally(() => setLoading(false));
  }, [orderId]);

  if (loading) return <LoadingSpinner label="Fetching live tracking..." />;
  if (error) return <div className="max-w-4xl mx-auto p-6"><ErrorAlert message={error} /></div>;
  if (!tracking) return null;

  return (
    <div className="max-w-4xl mx-auto px-4 sm:px-6 py-8 space-y-6">
      <div>
        <Link to={`/account/orders/${orderId}`} className="text-xs text-neutral-500 hover:underline">
          ← Back to Order Details
        </Link>
        <div className="mt-2 flex flex-wrap items-center justify-between gap-4">
          <h1 className="font-serif text-3xl font-semibold text-neutral-900">Track Order {tracking.orderNumber}</h1>
          <StatusBadge status={tracking.orderStatus} />
        </div>
      </div>

      <div className="bg-white rounded-2xl border border-neutral-200 p-6">
        {tracking.shipmentCreated && tracking.shipment ? (
          <div className="grid grid-cols-1 sm:grid-cols-3 gap-4 text-xs">
            <div>
              <p className="text-neutral-500">Courier & Tracking ID</p>
              <p className="mt-1 font-bold text-sm text-neutral-900">{tracking.shipment.trackingId}</p>
              <p className="text-neutral-600">{tracking.shipment.shippingProvider}</p>
            </div>
            <div>
              <p className="text-neutral-500">Shipment Status</p>
              <div className="mt-1"><StatusBadge status={tracking.shipment.shippingStatus} /></div>
              <p className="mt-1 text-neutral-600">{tracking.shipment.currentLocation}</p>
            </div>
            <div>
              <p className="text-neutral-500">Estimated Delivery</p>
              <p className="mt-1 font-semibold text-neutral-900">
                {formatDate(tracking.shipment.estimatedDeliveryDate)}
              </p>
            </div>
          </div>
        ) : (
          <div className="flex items-center gap-3 text-sm text-neutral-600">
            <Truck className="h-5 w-5 text-neutral-500" />
            Your order is being prepared. Tracking number will appear once dispatched.
          </div>
        )}
      </div>

      <div className="bg-white rounded-2xl border border-neutral-200 p-6 space-y-4">
        <h2 className="text-base font-bold text-neutral-900">Order Status Timeline</h2>
        <div className="space-y-4">
          {(tracking.statusHistory || []).map((step) => (
            <div key={step.id} className="flex items-start gap-3">
              <CheckCircle2 className="h-5 w-5 text-emerald-600 shrink-0 mt-0.5" />
              <div className="flex-1 text-xs">
                <div className="flex flex-wrap items-center justify-between gap-2">
                  <span className="font-bold text-neutral-900">{step.newStatus.replaceAll('_', ' ')}</span>
                  <span className="text-neutral-400">{formatDateTime(step.createdAt)}</span>
                </div>
                {step.remarks && <p className="text-neutral-600 mt-0.5">{step.remarks}</p>}
              </div>
            </div>
          ))}
        </div>
      </div>
    </div>
  );
}
