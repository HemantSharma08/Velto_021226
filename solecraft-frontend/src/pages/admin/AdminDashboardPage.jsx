import { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { AlertTriangle, DollarSign, Package, ShoppingCart, TrendingUp, Users } from 'lucide-react';
import { adminService } from '../../services/adminService';
import DashboardCard from '../../components/common/DashboardCard';
import LoadingSpinner from '../../components/common/LoadingSpinner';
import ErrorAlert from '../../components/common/ErrorAlert';
import StatusBadge from '../../components/common/StatusBadge';
import { extractApiError, formatCurrency, formatDate } from '../../utils/formatters';

export default function AdminDashboardPage() {
  const [data, setData] = useState(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');

  const load = async () => {
    setLoading(true);
    setError('');
    try {
      const res = await adminService.getDashboard();
      setData(res);
    } catch (err) {
      setError(extractApiError(err));
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    load();
  }, []);

  if (loading) return <LoadingSpinner label="Loading admin dashboard..." />;
  if (error) return <ErrorAlert message={error} onRetry={load} />;
  if (!data) return null;

  const maxRev = Math.max(
    1,
    ...(data.salesChart || []).map((p) => Number(p.revenue || 0))
  );

  return (
    <div className="space-y-6">
      <div className="flex flex-wrap items-center justify-between gap-4">
        <div>
          <h1 className="text-2xl font-bold text-neutral-900">Admin Dashboard</h1>
          <p className="text-sm text-neutral-500">Live store metrics, sales performance, and operational alerts</p>
        </div>
        <div className="flex gap-2">
          <Link
            to="/admin/products"
            className="px-4 py-2 rounded-full bg-neutral-900 text-white text-xs font-medium hover:bg-[#8B6B4D]"
          >
            Manage Products
          </Link>
          <Link
            to="/admin/reports"
            className="px-4 py-2 rounded-full border border-neutral-200 bg-white text-xs font-medium text-neutral-800 hover:bg-neutral-50"
          >
            Full Reports
          </Link>
        </div>
      </div>

      <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-4">
        <DashboardCard
          dark
          title="Total Sales"
          value={formatCurrency(data.totalSales)}
          subtitle={`${data.deliveredOrders} delivered · ${data.pendingOrders} pending`}
          icon={DollarSign}
        />
        <DashboardCard
          title="Total Orders"
          value={data.totalOrders}
          subtitle={`${data.processingOrders} processing · ${data.shippedOrders} shipped`}
          icon={ShoppingCart}
          accent="bg-sky-50 text-sky-700"
        />
        <DashboardCard
          title="Active Products"
          value={`${data.activeProducts} / ${data.totalProducts}`}
          subtitle={`${data.totalCategories} categories`}
          icon={Package}
          accent="bg-emerald-50 text-emerald-700"
        />
        <DashboardCard
          title="Users & Alerts"
          value={`${data.totalUsers} Users`}
          subtitle={`${data.totalCustomers} customers · ${data.lowStockCount + data.outOfStockCount} stock alerts`}
          icon={Users}
          accent="bg-amber-50 text-amber-700"
        />
      </div>

      <div className="grid grid-cols-1 lg:grid-cols-3 gap-6">
        {/* 7-Day Sales Chart */}
        <div className="lg:col-span-2 bg-white rounded-2xl border border-neutral-200 p-5">
          <div className="flex items-center justify-between mb-4">
            <div className="flex items-center gap-2">
              <TrendingUp className="h-4 w-4 text-neutral-700" />
              <h2 className="text-base font-semibold text-neutral-900">7-Day Sales Overview</h2>
            </div>
            <span className="text-xs text-neutral-500">Paid & Delivered Orders</span>
          </div>
          <div className="h-52 flex items-end gap-3 pt-4">
            {(data.salesChart || []).map((pt) => {
              const rev = Number(pt.revenue || 0);
              const pct = Math.max(6, Math.round((rev / maxRev) * 100));
              return (
                <div key={pt.date} className="flex-1 flex flex-col items-center gap-2 h-full justify-end">
                  <span className="text-[10px] font-medium text-neutral-600">
                    {rev > 0 ? formatCurrency(rev) : '₹0'}
                  </span>
                  <div className="w-full max-w-[42px] bg-neutral-100 rounded-t-xl h-full flex items-end overflow-hidden">
                    <div
                      style={{ height: `${pct}%` }}
                      className="w-full bg-neutral-900 hover:bg-[#8B6B4D] rounded-t-xl transition-all"
                      title={`${pt.date}: ${formatCurrency(rev)} (${pt.ordersCount} orders)`}
                    />
                  </div>
                  <span className="text-[10px] text-neutral-500">{pt.date?.slice(5)}</span>
                </div>
              );
            })}
          </div>
        </div>

        {/* Best Selling Products */}
        <div className="bg-white rounded-2xl border border-neutral-200 p-5">
          <h2 className="text-base font-semibold text-neutral-900 mb-4">Best-Selling Shoes</h2>
          {data.bestSellingProducts?.length ? (
            <div className="space-y-3">
              {data.bestSellingProducts.map((item, idx) => (
                <div key={item.productId} className="flex items-center justify-between gap-3 pb-3 border-b border-neutral-100 last:border-0 last:pb-0">
                  <div className="min-w-0">
                    <p className="text-sm font-medium text-neutral-900 truncate">
                      {idx + 1}. {item.productName}
                    </p>
                    <p className="text-xs text-neutral-500">{item.unitsSold} pairs sold</p>
                  </div>
                  <span className="text-sm font-semibold text-neutral-900 shrink-0">
                    {formatCurrency(item.revenue)}
                  </span>
                </div>
              ))}
            </div>
          ) : (
            <p className="text-sm text-neutral-500">No sales recorded yet.</p>
          )}
        </div>
      </div>

      <div className="grid grid-cols-1 lg:grid-cols-2 gap-6">
        {/* Recent Orders */}
        <div className="bg-white rounded-2xl border border-neutral-200 p-5">
          <div className="flex items-center justify-between mb-4">
            <h2 className="text-base font-semibold text-neutral-900">Recent Orders</h2>
            <Link to="/admin/orders" className="text-xs font-medium text-[#8B6B4D] hover:underline">
              View all →
            </Link>
          </div>
          <div className="overflow-x-auto">
            <table className="w-full text-left text-xs">
              <thead>
                <tr className="border-b border-neutral-200 text-neutral-500">
                  <th className="py-2 pr-3 font-medium">Order #</th>
                  <th className="py-2 pr-3 font-medium">Customer</th>
                  <th className="py-2 pr-3 font-medium">Amount</th>
                  <th className="py-2 pr-3 font-medium">Status</th>
                  <th className="py-2 font-medium">Date</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-neutral-100">
                {(data.recentOrders || []).map((o) => (
                  <tr key={o.id}>
                    <td className="py-2.5 pr-3 font-semibold text-neutral-900">{o.orderNumber}</td>
                    <td className="py-2.5 pr-3 text-neutral-600">{o.customerName}</td>
                    <td className="py-2.5 pr-3 font-medium">{formatCurrency(o.totalAmount)}</td>
                    <td className="py-2.5 pr-3"><StatusBadge status={o.orderStatus} /></td>
                    <td className="py-2.5 text-neutral-500">{formatDate(o.createdAt)}</td>
                  </tr>
                ))}
                {(!data.recentOrders || data.recentOrders.length === 0) && (
                  <tr>
                    <td colSpan={5} className="py-6 text-center text-neutral-500">No orders yet.</td>
                  </tr>
                )}
              </tbody>
            </table>
          </div>
        </div>

        {/* Low Stock Alerts */}
        <div className="bg-white rounded-2xl border border-neutral-200 p-5">
          <div className="flex items-center justify-between mb-4">
            <div className="flex items-center gap-2">
              <AlertTriangle className="h-4 w-4 text-amber-600" />
              <h2 className="text-base font-semibold text-neutral-900">Low-Stock Variants</h2>
            </div>
            <Link to="/admin/inventory" className="text-xs font-medium text-[#8B6B4D] hover:underline">
              Open Inventory →
            </Link>
          </div>
          <div className="space-y-2.5">
            {(data.lowStockProducts || []).map((v) => (
              <div key={v.variantId} className="flex items-center justify-between gap-3 rounded-xl bg-neutral-50 px-3.5 py-2.5">
                <div className="min-w-0">
                  <p className="text-sm font-medium text-neutral-900 truncate">{v.productName}</p>
                  <p className="text-xs text-neutral-500">
                    SKU: {v.sku} · Size {v.size} · {v.color}
                  </p>
                </div>
                <div className="text-right shrink-0">
                  <span className="text-sm font-bold text-amber-700">{v.stockQuantity} left</span>
                  <div className="mt-0.5"><StatusBadge status={v.stockStatus} /></div>
                </div>
              </div>
            ))}
            {(!data.lowStockProducts || data.lowStockProducts.length === 0) && (
              <p className="text-sm text-neutral-500 py-4 text-center">All variants are well-stocked.</p>
            )}
          </div>
        </div>
      </div>
    </div>
  );
}
