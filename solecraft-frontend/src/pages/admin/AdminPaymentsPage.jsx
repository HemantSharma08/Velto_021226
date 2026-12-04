import { useEffect, useState } from 'react';
import { RotateCcw } from 'lucide-react';
import { adminService } from '../../services/adminService';
import { useToast } from '../../hooks/useToast';
import LoadingSpinner from '../../components/common/LoadingSpinner';
import ErrorAlert from '../../components/common/ErrorAlert';
import Pagination from '../../components/common/Pagination';
import StatusBadge from '../../components/common/StatusBadge';
import { extractApiError, formatCurrency, formatDateTime } from '../../utils/formatters';

export default function AdminPaymentsPage() {
  const [paymentsPage, setPaymentsPage] = useState(null);
  const [statusFilter, setStatusFilter] = useState('');
  const [page, setPage] = useState(0);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const toast = useToast();

  const load = async () => {
    setLoading(true);
    setError('');
    try {
      setPaymentsPage(
        await adminService.getPayments({ page, size: 12, status: statusFilter || undefined })
      );
    } catch (err) {
      setError(extractApiError(err));
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    load();
  }, [page, statusFilter]);

  const handleRefund = async (payment) => {
    const reason = window.prompt(`Enter refund reason for ${payment.paymentNumber}:`);
    if (!reason) return;
    try {
      await adminService.refundPayment(payment.id, { reason });
      toast.success('Payment refunded');
      load();
    } catch (err) {
      toast.error(extractApiError(err));
    }
  };

  const payments = paymentsPage?.content || [];

  return (
    <div className="space-y-5">
      <div className="flex flex-wrap items-center justify-between gap-4">
        <div>
          <h1 className="text-2xl font-bold text-neutral-900">Payment Overview</h1>
          <p className="text-sm text-neutral-500">Track COD & online transactions and process eligible refunds</p>
        </div>
        <select
          value={statusFilter}
          onChange={(e) => {
            setStatusFilter(e.target.value);
            setPage(0);
          }}
          className="h-10 px-4 rounded-full bg-white border border-neutral-200 text-xs font-medium"
        >
          <option value="">All Payment Statuses</option>
          <option value="PENDING">PENDING</option>
          <option value="SUCCESS">SUCCESS</option>
          <option value="FAILED">FAILED</option>
          <option value="REFUNDED">REFUNDED</option>
        </select>
      </div>

      {error && <ErrorAlert message={error} onRetry={load} />}

      <div className="bg-white rounded-2xl border border-neutral-200 p-5">
        {loading ? (
          <LoadingSpinner />
        ) : (
          <>
            <div className="overflow-x-auto">
              <table className="w-full text-left text-sm">
                <thead>
                  <tr className="border-b border-neutral-200 text-xs text-neutral-500">
                    <th className="py-2.5 pr-4 font-medium">Payment #</th>
                    <th className="py-2.5 pr-4 font-medium">Order #</th>
                    <th className="py-2.5 pr-4 font-medium">Customer</th>
                    <th className="py-2.5 pr-4 font-medium">Method / Provider</th>
                    <th className="py-2.5 pr-4 font-medium">Amount</th>
                    <th className="py-2.5 pr-4 font-medium">Status</th>
                    <th className="py-2.5 pr-4 font-medium">Date</th>
                    <th className="py-2.5 font-medium text-right">Action</th>
                  </tr>
                </thead>
                <tbody className="divide-y divide-neutral-100">
                  {payments.map((p) => (
                    <tr key={p.id}>
                      <td className="py-3 pr-4 font-mono text-xs font-semibold">{p.paymentNumber}</td>
                      <td className="py-3 pr-4 text-xs font-medium">{p.orderNumber}</td>
                      <td className="py-3 pr-4 text-xs text-neutral-600">{p.customerEmail}</td>
                      <td className="py-3 pr-4 text-xs">{p.paymentMethod} · {p.providerName}</td>
                      <td className="py-3 pr-4 font-semibold">{formatCurrency(p.amount)}</td>
                      <td className="py-3 pr-4"><StatusBadge status={p.paymentStatus} /></td>
                      <td className="py-3 pr-4 text-xs text-neutral-500">{formatDateTime(p.createdAt)}</td>
                      <td className="py-3 text-right">
                        {p.paymentStatus === 'SUCCESS' && (
                          <button
                            type="button"
                            onClick={() => handleRefund(p)}
                            className="px-3 py-1 rounded-full border border-neutral-200 text-xs font-medium inline-flex items-center gap-1 hover:bg-neutral-100"
                          >
                            <RotateCcw className="h-3 w-3" />
                            Refund
                          </button>
                        )}
                      </td>
                    </tr>
                  ))}
                  {payments.length === 0 && (
                    <tr><td colSpan={8} className="py-10 text-center text-neutral-500">No payments found.</td></tr>
                  )}
                </tbody>
              </table>
            </div>
            {paymentsPage && (
              <Pagination
                page={paymentsPage.page}
                totalPages={paymentsPage.totalPages}
                totalElements={paymentsPage.totalElements}
                size={paymentsPage.size}
                onPageChange={setPage}
              />
            )}
          </>
        )}
      </div>
    </div>
  );
}
