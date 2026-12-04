import { useEffect, useState } from 'react';
import { Eye, Search, Truck, X } from 'lucide-react';
import { adminService } from '../../services/adminService';
import { managerService } from '../../services/managerService';
import { useToast } from '../../hooks/useToast';
import LoadingSpinner from '../../components/common/LoadingSpinner';
import ErrorAlert from '../../components/common/ErrorAlert';
import Pagination from '../../components/common/Pagination';
import StatusBadge from '../../components/common/StatusBadge';
import { extractApiError, formatCurrency, formatDateTime } from '../../utils/formatters';

const NEXT_STATUSES = {
  PENDING: ['CONFIRMED', 'PROCESSING', 'CANCELLED'],
  CONFIRMED: ['PROCESSING', 'PACKED', 'CANCELLED'],
  PROCESSING: ['PACKED', 'CANCELLED'],
  PACKED: ['SHIPPED', 'CANCELLED'],
  SHIPPED: ['OUT_FOR_DELIVERY'],
  OUT_FOR_DELIVERY: ['DELIVERED'],
  DELIVERED: [],
  RETURN_REQUESTED: ['RETURNED'],
  CANCELLED: [],
  RETURNED: [],
};

export default function AdminOrdersPage({ mode = 'admin' }) {
  const api = mode === 'admin' ? adminService : managerService;
  const toast = useToast();

  const [ordersPage, setOrdersPage] = useState(null);
  const [keyword, setKeyword] = useState('');
  const [statusFilter, setStatusFilter] = useState('');
  const [page, setPage] = useState(0);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');

  const [selectedOrder, setSelectedOrder] = useState(null);
  const [statusForm, setStatusForm] = useState({ status: '', remarks: '' });
  const [shipmentForm, setShipmentForm] = useState({ shippingProvider: 'Solecraft Express', currentLocation: 'Central Hub' });

  const loadOrders = async () => {
    setLoading(true);
    setError('');
    try {
      const res = await api.getOrders({
        page,
        size: 12,
        keyword: keyword.trim() || undefined,
        status: statusFilter || undefined,
      });
      setOrdersPage(res);
    } catch (err) {
      setError(extractApiError(err));
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    loadOrders();
  }, [page, statusFilter, mode]);

  const openOrder = async (orderId) => {
    try {
      const detail = await api.getOrderById(orderId);
      setSelectedOrder(detail);
      const allowed = NEXT_STATUSES[detail.orderStatus] || [];
      setStatusForm({ status: allowed[0] || '', remarks: '' });
    } catch (err) {
      toast.error(extractApiError(err));
    }
  };

  const handleStatusUpdate = async (e) => {
    e.preventDefault();
    if (!selectedOrder || !statusForm.status) return;
    try {
      const updated = await api.updateOrderStatus(selectedOrder.id, statusForm);
      toast.success(`Order updated to ${updated.orderStatus}`);
      setSelectedOrder(updated);
      const allowed = NEXT_STATUSES[updated.orderStatus] || [];
      setStatusForm({ status: allowed[0] || '', remarks: '' });
      loadOrders();
    } catch (err) {
      toast.error(extractApiError(err));
    }
  };

  const handleCreateShipment = async (e) => {
    e.preventDefault();
    if (!selectedOrder) return;
    try {
      const ship = await api.createShipment({
        orderId: selectedOrder.id,
        shippingProvider: shipmentForm.shippingProvider,
        currentLocation: shipmentForm.currentLocation,
      });
      toast.success(`Shipment created: ${ship.trackingId}`);
    } catch (err) {
      toast.error(extractApiError(err));
    }
  };

  const orders = ordersPage?.content || [];

  return (
    <div className="space-y-5">
      <div className="flex flex-wrap items-center justify-between gap-4">
        <div>
          <h1 className="text-2xl font-bold text-neutral-900">Order Management</h1>
          <p className="text-sm text-neutral-500">Process customer orders, update fulfillment status, and assign shipments</p>
        </div>
        <div className="flex flex-wrap gap-2">
          <form
            onSubmit={(e) => {
              e.preventDefault();
              setPage(0);
              loadOrders();
            }}
            className="relative"
          >
            <Search className="h-4 w-4 text-neutral-400 absolute left-3 top-1/2 -translate-y-1/2" />
            <input
              type="search"
              value={keyword}
              onChange={(e) => setKeyword(e.target.value)}
              placeholder="Order # or customer..."
              className="h-10 pl-9 pr-4 rounded-full bg-white border border-neutral-200 text-sm outline-none"
            />
          </form>
          <select
            value={statusFilter}
            onChange={(e) => {
              setStatusFilter(e.target.value);
              setPage(0);
            }}
            className="h-10 px-4 rounded-full bg-white border border-neutral-200 text-xs font-medium outline-none"
          >
            <option value="">All Statuses</option>
            {Object.keys(NEXT_STATUSES).map((s) => (
              <option key={s} value={s}>{s.replaceAll('_', ' ')}</option>
            ))}
          </select>
        </div>
      </div>

      {error && <ErrorAlert message={error} onRetry={loadOrders} />}

      <div className="bg-white rounded-2xl border border-neutral-200 p-5">
        {loading ? (
          <LoadingSpinner label="Loading orders..." />
        ) : (
          <>
            <div className="overflow-x-auto">
              <table className="w-full text-left text-sm">
                <thead>
                  <tr className="border-b border-neutral-200 text-xs text-neutral-500">
                    <th className="py-2.5 pr-4 font-medium">Order #</th>
                    <th className="py-2.5 pr-4 font-medium">Customer</th>
                    <th className="py-2.5 pr-4 font-medium">Items</th>
                    <th className="py-2.5 pr-4 font-medium">Total</th>
                    <th className="py-2.5 pr-4 font-medium">Payment</th>
                    <th className="py-2.5 pr-4 font-medium">Order Status</th>
                    <th className="py-2.5 pr-4 font-medium">Placed</th>
                    <th className="py-2.5 font-medium text-right">Action</th>
                  </tr>
                </thead>
                <tbody className="divide-y divide-neutral-100">
                  {orders.map((o) => (
                    <tr key={o.id} className="hover:bg-neutral-50/70">
                      <td className="py-3 pr-4 font-semibold text-neutral-900">{o.orderNumber}</td>
                      <td className="py-3 pr-4">
                        <p className="font-medium text-neutral-900">{o.customerName}</p>
                        <p className="text-xs text-neutral-500">{o.customerEmail}</p>
                      </td>
                      <td className="py-3 pr-4 text-xs text-neutral-600">{o.itemCount}</td>
                      <td className="py-3 pr-4 font-semibold">{formatCurrency(o.totalAmount)}</td>
                      <td className="py-3 pr-4">
                        <span className="text-xs text-neutral-500 mr-1.5">{o.paymentMethod}</span>
                        <StatusBadge status={o.paymentStatus} />
                      </td>
                      <td className="py-3 pr-4"><StatusBadge status={o.orderStatus} /></td>
                      <td className="py-3 pr-4 text-xs text-neutral-500">{formatDateTime(o.createdAt)}</td>
                      <td className="py-3 text-right">
                        <button
                          type="button"
                          onClick={() => openOrder(o.id)}
                          className="px-3 py-1.5 rounded-full bg-neutral-900 text-white text-xs font-medium inline-flex items-center gap-1 hover:bg-[#8B6B4D]"
                        >
                          <Eye className="h-3.5 w-3.5" />
                          Manage
                        </button>
                      </td>
                    </tr>
                  ))}
                  {orders.length === 0 && (
                    <tr>
                      <td colSpan={8} className="py-10 text-center text-neutral-500">No orders found.</td>
                    </tr>
                  )}
                </tbody>
              </table>
            </div>
            {ordersPage && (
              <Pagination
                page={ordersPage.page}
                totalPages={ordersPage.totalPages}
                totalElements={ordersPage.totalElements}
                size={ordersPage.size}
                onPageChange={setPage}
              />
            )}
          </>
        )}
      </div>

      {/* Order Detail & Fulfillment Modal */}
      {selectedOrder && (
        <div className="fixed inset-0 z-50 flex items-center justify-center bg-black/40 p-4">
          <div className="w-full max-w-3xl bg-white rounded-3xl p-6 shadow-xl max-h-[90vh] overflow-y-auto space-y-5">
            <div className="flex items-start justify-between">
              <div>
                <h2 className="text-lg font-bold text-neutral-900">{selectedOrder.orderNumber}</h2>
                <p className="text-xs text-neutral-500">
                  {selectedOrder.customerName} ({selectedOrder.customerEmail}) · {formatDateTime(selectedOrder.createdAt)}
                </p>
              </div>
              <button type="button" onClick={() => setSelectedOrder(null)} className="p-1.5 rounded-lg hover:bg-neutral-100">
                <X className="h-5 w-5" />
              </button>
            </div>

            <div className="grid grid-cols-1 md:grid-cols-2 gap-4 text-xs">
              <div className="rounded-2xl bg-neutral-50 p-4 space-y-1">
                <p className="font-semibold text-neutral-900 mb-1">Shipping Address</p>
                <p className="font-medium">{selectedOrder.shippingAddress?.fullName} ({selectedOrder.shippingAddress?.phone})</p>
                <p>{selectedOrder.shippingAddress?.addressLine1}</p>
                <p>
                  {selectedOrder.shippingAddress?.city}, {selectedOrder.shippingAddress?.state}{' '}
                  {selectedOrder.shippingAddress?.postalCode}
                </p>
                <p>{selectedOrder.shippingAddress?.country}</p>
              </div>
              <div className="rounded-2xl bg-neutral-50 p-4 space-y-1.5">
                <div className="flex justify-between">
                  <span className="text-neutral-500">Order Status</span>
                  <StatusBadge status={selectedOrder.orderStatus} />
                </div>
                <div className="flex justify-between">
                  <span className="text-neutral-500">Payment ({selectedOrder.paymentMethod})</span>
                  <StatusBadge status={selectedOrder.paymentStatus} />
                </div>
                <div className="flex justify-between pt-2 border-t border-neutral-200 font-bold text-sm">
                  <span>Total Amount</span>
                  <span>{formatCurrency(selectedOrder.totalAmount)}</span>
                </div>
              </div>
            </div>

            <div>
              <h3 className="text-xs font-semibold uppercase tracking-wider text-neutral-500 mb-2">Items Snapshot</h3>
              <div className="divide-y divide-neutral-100 border border-neutral-200 rounded-2xl">
                {(selectedOrder.items || []).map((item) => (
                  <div key={item.id} className="p-3 flex items-center justify-between gap-3 text-xs">
                    <div>
                      <p className="font-semibold text-neutral-900">{item.productName}</p>
                      <p className="text-neutral-500">SKU: {item.sku} · Size {item.size} · {item.color}</p>
                    </div>
                    <div className="text-right">
                      <p className="font-medium">{item.quantity} × {formatCurrency(item.unitPrice)}</p>
                      <p className="font-bold text-neutral-900">{formatCurrency(item.lineTotal)}</p>
                    </div>
                  </div>
                ))}
              </div>
            </div>

            {/* Update Status */}
            {(NEXT_STATUSES[selectedOrder.orderStatus] || []).length > 0 && (
              <form onSubmit={handleStatusUpdate} className="rounded-2xl border border-neutral-200 p-4 space-y-3">
                <h3 className="text-sm font-semibold text-neutral-900">Update Order Status</h3>
                <div className="grid grid-cols-1 sm:grid-cols-3 gap-2">
                  <select
                    value={statusForm.status}
                    onChange={(e) => setStatusForm({ ...statusForm, status: e.target.value })}
                    className="h-10 px-3 rounded-xl border border-neutral-200 text-xs font-medium"
                  >
                    {NEXT_STATUSES[selectedOrder.orderStatus].map((s) => (
                      <option key={s} value={s}>{s.replaceAll('_', ' ')}</option>
                    ))}
                  </select>
                  <input
                    type="text"
                    value={statusForm.remarks}
                    onChange={(e) => setStatusForm({ ...statusForm, remarks: e.target.value })}
                    placeholder="Remarks (optional)"
                    className="h-10 px-3 rounded-xl border border-neutral-200 text-xs sm:col-span-2"
                  />
                </div>
                <button
                  type="submit"
                  className="px-5 h-9 rounded-full bg-neutral-900 text-white text-xs font-semibold hover:bg-[#8B6B4D]"
                >
                  Apply Status Transition
                </button>
              </form>
            )}

            {/* Create Shipment */}
            {['CONFIRMED', 'PROCESSING', 'PACKED'].includes(selectedOrder.orderStatus) && (
              <form onSubmit={handleCreateShipment} className="rounded-2xl border border-neutral-200 p-4 space-y-3">
                <div className="flex items-center gap-2">
                  <Truck className="h-4 w-4 text-neutral-700" />
                  <h3 className="text-sm font-semibold text-neutral-900">Create / Assign Shipment</h3>
                </div>
                <div className="grid grid-cols-1 sm:grid-cols-2 gap-2">
                  <input
                    type="text"
                    required
                    value={shipmentForm.shippingProvider}
                    onChange={(e) => setShipmentForm({ ...shipmentForm, shippingProvider: e.target.value })}
                    placeholder="Courier Provider"
                    className="h-9 px-3 rounded-xl border border-neutral-200 text-xs"
                  />
                  <input
                    type="text"
                    value={shipmentForm.currentLocation}
                    onChange={(e) => setShipmentForm({ ...shipmentForm, currentLocation: e.target.value })}
                    placeholder="Current Hub"
                    className="h-9 px-3 rounded-xl border border-neutral-200 text-xs"
                  />
                </div>
                <button
                  type="submit"
                  className="px-5 h-9 rounded-full bg-[#8B6B4D] text-white text-xs font-semibold hover:bg-neutral-900"
                >
                  Generate Tracking & Shipment
                </button>
              </form>
            )}
          </div>
        </div>
      )}
    </div>
  );
}
