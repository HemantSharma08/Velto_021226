import { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { Boxes, Package, ShoppingCart } from 'lucide-react';
import { managerService } from '../../services/managerService';
import DashboardCard from '../../components/common/DashboardCard';
import LoadingSpinner from '../../components/common/LoadingSpinner';
import ErrorAlert from '../../components/common/ErrorAlert';
import StatusBadge from '../../components/common/StatusBadge';
import { extractApiError, formatCurrency } from '../../utils/formatters';

export default function ManagerDashboardPage() {
  const [data, setData] = useState(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');

  const load = async () => {
    setLoading(true);
    setError('');
    try {
      setData(await managerService.getDashboard());
    } catch (err) {
      setError(extractApiError(err));
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    load();
  }, []);

  if (loading) return <LoadingSpinner label="Loading operations dashboard..." />;
  if (error) return <ErrorAlert message={error} onRetry={load} />;
  if (!data) return null;

  return (
    <div className="space-y-6">
      <div>
        <h1 className="text-2xl font-bold text-neutral-900">Operations Dashboard</h1>
        <p className="text-sm text-neutral-500">
          Assigned Roles: <span className="font-semibold text-neutral-800">{data.assignedRoles?.join(', ')}</span>
        </p>
      </div>

      <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-4">
        <DashboardCard
          title="Active Footwear"
          value={data.activeProducts}
          subtitle={`${data.totalCategories} categories`}
          icon={Package}
        />
        {data.inventorySummary && (
          <>
            <DashboardCard
              title="Inventory Value"
              value={formatCurrency(data.inventorySummary.totalInventoryValue)}
              subtitle={`${data.inventorySummary.totalUnits} total units`}
              icon={Boxes}
            />
            <DashboardCard
              title="Stock Alerts"
              value={`${data.inventorySummary.lowStockCount} Low / ${data.inventorySummary.outOfStockCount} Empty`}
              subtitle="Needs restocking"
            />
          </>
        )}
        {data.pendingOrders !== null && data.pendingOrders !== undefined && (
          <DashboardCard
            title="Order Queue"
            value={`${data.confirmedOrders + data.packedOrders} To Fulfill`}
            subtitle={`${data.pendingOrders} pending · ${data.shippedOrders} in transit`}
            icon={ShoppingCart}
          />
        )}
      </div>

      {data.lowStockAlerts && (
        <div className="bg-white rounded-2xl border border-neutral-200 p-5">
          <div className="flex items-center justify-between mb-3">
            <h2 className="text-base font-semibold text-neutral-900">Low-Stock Alerts</h2>
            <Link to="/manager/inventory" className="text-xs font-medium text-[#8B6B4D] hover:underline">
              Open Inventory →
            </Link>
          </div>
          <div className="grid grid-cols-1 md:grid-cols-2 gap-3">
            {data.lowStockAlerts.map((item) => (
              <div key={item.variantId} className="rounded-xl bg-neutral-50 p-3 flex items-center justify-between text-xs">
                <div>
                  <p className="font-semibold text-neutral-900">{item.productName}</p>
                  <p className="text-neutral-500">{item.sku} · Size {item.size} / {item.color}</p>
                </div>
                <div className="flex items-center gap-2">
                  <span className="font-bold">{item.stockQuantity} left</span>
                  <StatusBadge status={item.stockStatus} />
                </div>
              </div>
            ))}
            {data.lowStockAlerts.length === 0 && (
              <p className="text-sm text-neutral-500">All active variants are above low-stock threshold.</p>
            )}
          </div>
        </div>
      )}
    </div>
  );
}
