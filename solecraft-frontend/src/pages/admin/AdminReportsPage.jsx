import { useEffect, useState } from 'react';
import { adminService } from '../../services/adminService';
import { managerService } from '../../services/managerService';
import DashboardCard from '../../components/common/DashboardCard';
import LoadingSpinner from '../../components/common/LoadingSpinner';
import ErrorAlert from '../../components/common/ErrorAlert';
import StatusBadge from '../../components/common/StatusBadge';
import { extractApiError, formatCurrency } from '../../utils/formatters';

export default function AdminReportsPage({ mode = 'admin' }) {
  const [report, setReport] = useState(null);
  const [startDate, setStartDate] = useState('');
  const [endDate, setEndDate] = useState('');
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');

  const load = async () => {
    setLoading(true);
    setError('');
    try {
      const params = {
        startDate: startDate || undefined,
        endDate: endDate || undefined,
      };
      const data =
        mode === 'admin' ? await adminService.getReports(params) : await managerService.getReports(params);
      setReport(data);
    } catch (err) {
      setError(extractApiError(err));
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    load();
  }, [mode]);

  return (
    <div className="space-y-6">
      <div className="flex flex-wrap items-center justify-between gap-4">
        <div>
          <h1 className="text-2xl font-bold text-neutral-900">Sales & Inventory Reports</h1>
          <p className="text-sm text-neutral-500">Revenue excludes cancelled, returned, and unpaid orders</p>
        </div>
        <form
          onSubmit={(e) => {
            e.preventDefault();
            load();
          }}
          className="flex flex-wrap items-center gap-2"
        >
          <input
            type="date"
            value={startDate}
            onChange={(e) => setStartDate(e.target.value)}
            className="h-9 px-3 rounded-xl border border-neutral-200 bg-white text-xs"
          />
          <input
            type="date"
            value={endDate}
            onChange={(e) => setEndDate(e.target.value)}
            className="h-9 px-3 rounded-xl border border-neutral-200 bg-white text-xs"
          />
          <button
            type="submit"
            className="h-9 px-4 rounded-full bg-neutral-900 text-white text-xs font-semibold hover:bg-[#8B6B4D]"
          >
            Apply Range
          </button>
        </form>
      </div>

      {error && <ErrorAlert message={error} onRetry={load} />}

      {loading ? (
        <LoadingSpinner />
      ) : report ? (
        <>
          <div className="grid grid-cols-1 sm:grid-cols-4 gap-4">
            <DashboardCard dark title="Total Revenue" value={formatCurrency(report.totalRevenue)} subtitle={`${report.startDate} to ${report.endDate}`} />
            <DashboardCard title="Paid / Delivered Orders" value={report.paidOrdersCount} />
            <DashboardCard title="Cancelled Orders" value={report.cancelledOrdersCount} />
            <DashboardCard title="Returned Orders" value={report.returnedOrdersCount} />
          </div>

          <div className="grid grid-cols-1 lg:grid-cols-2 gap-6">
            <div className="bg-white rounded-2xl border border-neutral-200 p-5">
              <h2 className="text-base font-semibold text-neutral-900 mb-3">Best-Selling Products</h2>
              <div className="space-y-2.5">
                {(report.bestSellingProducts || []).map((p) => (
                  <div key={p.productId} className="flex justify-between text-sm border-b border-neutral-100 pb-2">
                    <span>{p.productName} <span className="text-xs text-neutral-500">({p.unitsSold} sold)</span></span>
                    <span className="font-semibold">{formatCurrency(p.revenue)}</span>
                  </div>
                ))}
                {!report.bestSellingProducts?.length && <p className="text-sm text-neutral-500">No sales data yet.</p>}
              </div>
            </div>

            <div className="bg-white rounded-2xl border border-neutral-200 p-5">
              <h2 className="text-base font-semibold text-neutral-900 mb-3">Low-Stock Report</h2>
              <div className="space-y-2.5">
                {(report.lowStockItems || []).map((item) => (
                  <div key={item.variantId} className="flex items-center justify-between text-xs border-b border-neutral-100 pb-2">
                    <div>
                      <p className="font-semibold text-neutral-900">{item.productName}</p>
                      <p className="text-neutral-500">{item.sku} · Size {item.size} / {item.color}</p>
                    </div>
                    <div className="flex items-center gap-2">
                      <span className="font-bold">{item.stockQuantity}</span>
                      <StatusBadge status={item.stockStatus} />
                    </div>
                  </div>
                ))}
                {!report.lowStockItems?.length && <p className="text-sm text-neutral-500">No low-stock alerts.</p>}
              </div>
            </div>
          </div>
        </>
      ) : null}
    </div>
  );
}
