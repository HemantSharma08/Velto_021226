import { useEffect, useState } from 'react';
import { AlertCircle, Boxes, CheckCircle2, History, PackageX, Search, SlidersHorizontal, X } from 'lucide-react';
import { inventoryService } from '../../services/inventoryService';
import { useAuth } from '../../hooks/useAuth';
import { useToast } from '../../hooks/useToast';
import DashboardCard from '../../components/common/DashboardCard';
import LoadingSpinner from '../../components/common/LoadingSpinner';
import ErrorAlert from '../../components/common/ErrorAlert';
import Pagination from '../../components/common/Pagination';
import StatusBadge from '../../components/common/StatusBadge';
import { extractApiError, formatCurrency, formatDateTime, resolveImageUrl } from '../../utils/formatters';

export default function AdminInventoryPage() {
  const { roles } = useAuth();
  const canMutate = roles.includes('ADMIN') || roles.includes('INVENTORY_MANAGER');
  const toast = useToast();

  const [summary, setSummary] = useState(null);
  const [inventoryPage, setInventoryPage] = useState(null);
  const [keyword, setKeyword] = useState('');
  const [stockStatus, setStockStatus] = useState('');
  const [page, setPage] = useState(0);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');

  // Adjustment Modal
  const [adjustItem, setAdjustItem] = useState(null);
  const [adjustForm, setAdjustForm] = useState({ operation: 'ADD', quantity: 5, reason: '' });

  // History Modal
  const [historyItem, setHistoryItem] = useState(null);
  const [transactions, setTransactions] = useState([]);

  const loadData = async () => {
    setLoading(true);
    setError('');
    try {
      const [sumRes, listRes] = await Promise.all([
        inventoryService.getSummary(),
        inventoryService.getInventory({
          page,
          size: 12,
          keyword: keyword.trim() || undefined,
          stockStatus: stockStatus || undefined,
        }),
      ]);
      setSummary(sumRes);
      setInventoryPage(listRes);
    } catch (err) {
      setError(extractApiError(err));
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    loadData();
  }, [page, stockStatus]);

  const handleSearch = (e) => {
    e.preventDefault();
    setPage(0);
    loadData();
  };

  const handleAdjustSubmit = async (e) => {
    e.preventDefault();
    if (!adjustItem) return;
    try {
      await inventoryService.adjustStock({
        variantId: adjustItem.variantId,
        operation: adjustForm.operation,
        quantity: Number(adjustForm.quantity),
        reason: adjustForm.reason.trim(),
      });
      toast.success(`Stock updated for ${adjustItem.sku}`);
      setAdjustItem(null);
      setAdjustForm({ operation: 'ADD', quantity: 5, reason: '' });
      loadData();
    } catch (err) {
      toast.error(extractApiError(err));
    }
  };

  const openHistory = async (item) => {
    setHistoryItem(item);
    try {
      const res = await inventoryService.getTransactions({ variantId: item.variantId, size: 25 });
      setTransactions(res.content || []);
    } catch (err) {
      toast.error(extractApiError(err));
    }
  };

  const items = inventoryPage?.content || [];

  return (
    <div className="space-y-6">
      <div className="flex flex-wrap items-center justify-between gap-4">
        <div>
          <h1 className="text-2xl font-bold text-neutral-900">Inventory Management</h1>
          <p className="text-sm text-neutral-500">Monitor stock levels, SKU valuations, and movement history</p>
        </div>
      </div>

      {summary && (
        <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-4">
          <DashboardCard
            title="Total Inventory Value"
            value={formatCurrency(summary.totalInventoryValue)}
            subtitle={`${summary.totalUnits} total units across ${summary.activeVariants} SKUs`}
            icon={Boxes}
            accent="bg-neutral-100 text-neutral-900"
          />
          <DashboardCard
            title="In Stock"
            value={`${summary.inStockCount} SKUs`}
            subtitle={`Above threshold (${summary.lowStockThreshold})`}
            icon={CheckCircle2}
            accent="bg-emerald-50 text-emerald-700"
          />
          <DashboardCard
            title="Low Stock Alerts"
            value={`${summary.lowStockCount} SKUs`}
            subtitle={`1 – ${summary.lowStockThreshold} units left`}
            icon={AlertCircle}
            accent="bg-amber-50 text-amber-700"
          />
          <DashboardCard
            title="Out of Stock"
            value={`${summary.outOfStockCount} SKUs`}
            subtitle="Requires immediate restock"
            icon={PackageX}
            accent="bg-red-50 text-red-700"
          />
        </div>
      )}

      {/* Filters */}
      <div className="bg-white rounded-2xl border border-neutral-200 p-4 flex flex-wrap items-center justify-between gap-3">
        <form onSubmit={handleSearch} className="relative flex-1 min-w-[220px] max-w-md">
          <Search className="h-4 w-4 text-neutral-400 absolute left-3.5 top-1/2 -translate-y-1/2" />
          <input
            type="search"
            value={keyword}
            onChange={(e) => setKeyword(e.target.value)}
            placeholder="Search by product name, SKU, brand, color..."
            className="w-full h-10 pl-10 pr-4 rounded-xl border border-neutral-200 text-sm outline-none focus:border-neutral-900"
          />
        </form>
        <div className="flex flex-wrap gap-2">
          {['', 'IN_STOCK', 'LOW_STOCK', 'OUT_OF_STOCK'].map((st) => (
            <button
              key={st || 'ALL'}
              type="button"
              onClick={() => {
                setStockStatus(st);
                setPage(0);
              }}
              className={`px-3.5 py-1.5 rounded-full text-xs font-medium transition ${
                stockStatus === st
                  ? 'bg-neutral-900 text-white'
                  : 'bg-neutral-100 text-neutral-700 hover:bg-neutral-200'
              }`}
            >
              {st ? st.replaceAll('_', ' ') : 'All SKUs'}
            </button>
          ))}
        </div>
      </div>

      {error && <ErrorAlert message={error} onRetry={loadData} />}

      <div className="bg-white rounded-2xl border border-neutral-200 p-5">
        {loading ? (
          <LoadingSpinner label="Loading inventory..." />
        ) : (
          <>
            <div className="overflow-x-auto">
              <table className="w-full text-left text-sm">
                <thead>
                  <tr className="border-b border-neutral-200 text-xs text-neutral-500">
                    <th className="py-2.5 pr-4 font-medium">Product</th>
                    <th className="py-2.5 pr-4 font-medium">SKU</th>
                    <th className="py-2.5 pr-4 font-medium">Size / Color</th>
                    <th className="py-2.5 pr-4 font-medium">Price</th>
                    <th className="py-2.5 pr-4 font-medium">Stock</th>
                    <th className="py-2.5 pr-4 font-medium">Status</th>
                    <th className="py-2.5 font-medium text-right">Actions</th>
                  </tr>
                </thead>
                <tbody className="divide-y divide-neutral-100">
                  {items.map((item) => (
                    <tr key={item.variantId} className="hover:bg-neutral-50/60">
                      <td className="py-3 pr-4">
                        <div className="flex items-center gap-3">
                          <img
                            src={resolveImageUrl(item.primaryImageUrl)}
                            alt={item.productName}
                            className="h-10 w-10 rounded-lg object-cover bg-neutral-100"
                          />
                          <div>
                            <p className="font-semibold text-neutral-900">{item.productName}</p>
                            <p className="text-xs text-neutral-500">{item.categoryName} · {item.brand}</p>
                          </div>
                        </div>
                      </td>
                      <td className="py-3 pr-4 font-mono text-xs text-neutral-700">{item.sku}</td>
                      <td className="py-3 pr-4 text-xs text-neutral-600">{item.size} / {item.color}</td>
                      <td className="py-3 pr-4 font-medium">{formatCurrency(item.effectivePrice)}</td>
                      <td className="py-3 pr-4 font-bold text-neutral-900">{item.stockQuantity}</td>
                      <td className="py-3 pr-4"><StatusBadge status={item.stockStatus} /></td>
                      <td className="py-3 text-right space-x-2 whitespace-nowrap">
                        <button
                          type="button"
                          onClick={() => openHistory(item)}
                          className="px-2.5 py-1.5 rounded-lg border border-neutral-200 text-xs font-medium text-neutral-700 hover:bg-neutral-100 inline-flex items-center gap-1"
                        >
                          <History className="h-3.5 w-3.5" />
                          History
                        </button>
                        {canMutate && (
                          <button
                            type="button"
                            onClick={() => {
                              setAdjustItem(item);
                              setAdjustForm({ operation: 'ADD', quantity: 5, reason: '' });
                            }}
                            className="px-3 py-1.5 rounded-lg bg-neutral-900 text-white text-xs font-medium hover:bg-[#8B6B4D] inline-flex items-center gap-1"
                          >
                            <SlidersHorizontal className="h-3.5 w-3.5" />
                            Adjust
                          </button>
                        )}
                      </td>
                    </tr>
                  ))}
                  {items.length === 0 && (
                    <tr>
                      <td colSpan={7} className="py-10 text-center text-neutral-500">No inventory items match filters.</td>
                    </tr>
                  )}
                </tbody>
              </table>
            </div>
            {inventoryPage && (
              <Pagination
                page={inventoryPage.page}
                totalPages={inventoryPage.totalPages}
                totalElements={inventoryPage.totalElements}
                size={inventoryPage.size}
                onPageChange={setPage}
              />
            )}
          </>
        )}
      </div>

      {/* Adjust Stock Modal */}
      {adjustItem && (
        <div className="fixed inset-0 z-50 flex items-center justify-center bg-black/40 p-4">
          <div className="w-full max-w-md bg-white rounded-2xl p-6 shadow-xl">
            <div className="flex items-center justify-between mb-3">
              <h3 className="text-base font-bold text-neutral-900">Adjust Stock · {adjustItem.sku}</h3>
              <button type="button" onClick={() => setAdjustItem(null)}><X className="h-4 w-4" /></button>
            </div>
            <p className="text-xs text-neutral-500 mb-4">
              Current Stock: <span className="font-bold text-neutral-900">{adjustItem.stockQuantity}</span> ({adjustItem.productName})
            </p>
            <form onSubmit={handleAdjustSubmit} className="space-y-3">
              <div>
                <label className="text-xs font-medium text-neutral-700">Operation</label>
                <select
                  value={adjustForm.operation}
                  onChange={(e) => setAdjustForm({ ...adjustForm, operation: e.target.value })}
                  className="mt-1 w-full h-10 px-3 rounded-xl border border-neutral-200 text-sm"
                >
                  <option value="ADD">ADD (Restock / Increase)</option>
                  <option value="REDUCE">REDUCE (Write-off / Damage)</option>
                  <option value="SET">SET (Exact Audit Count)</option>
                </select>
              </div>
              <div>
                <label className="text-xs font-medium text-neutral-700">Quantity</label>
                <input
                  type="number"
                  min={adjustForm.operation === 'SET' ? 0 : 1}
                  required
                  value={adjustForm.quantity}
                  onChange={(e) => setAdjustForm({ ...adjustForm, quantity: e.target.value })}
                  className="mt-1 w-full h-10 px-3 rounded-xl border border-neutral-200 text-sm"
                />
              </div>
              <div>
                <label className="text-xs font-medium text-neutral-700">Reason *</label>
                <input
                  type="text"
                  required
                  value={adjustForm.reason}
                  onChange={(e) => setAdjustForm({ ...adjustForm, reason: e.target.value })}
                  placeholder="Supplier delivery #104 / Physical audit"
                  className="mt-1 w-full h-10 px-3 rounded-xl border border-neutral-200 text-sm"
                />
              </div>
              <div className="pt-2 flex justify-end gap-2">
                <button type="button" onClick={() => setAdjustItem(null)} className="px-4 h-9 rounded-full border text-xs">
                  Cancel
                </button>
                <button type="submit" className="px-5 h-9 rounded-full bg-neutral-900 text-white text-xs font-semibold">
                  Save Stock Change
                </button>
              </div>
            </form>
          </div>
        </div>
      )}

      {/* Movement History Modal */}
      {historyItem && (
        <div className="fixed inset-0 z-50 flex items-center justify-center bg-black/40 p-4">
          <div className="w-full max-w-2xl bg-white rounded-2xl p-6 shadow-xl max-h-[85vh] overflow-y-auto">
            <div className="flex items-center justify-between mb-4">
              <h3 className="text-base font-bold text-neutral-900">Stock Movements · {historyItem.sku}</h3>
              <button type="button" onClick={() => setHistoryItem(null)}><X className="h-4 w-4" /></button>
            </div>
            <div className="space-y-2">
              {transactions.map((tx) => (
                <div key={tx.id} className="rounded-xl border border-neutral-200 p-3 flex items-center justify-between gap-3 text-xs">
                  <div>
                    <p className="font-semibold text-neutral-900">{tx.transactionType} · {tx.reason}</p>
                    <p className="text-neutral-500 mt-0.5">
                      By {tx.performedByName || tx.performedByEmail || 'System'} · {formatDateTime(tx.createdAt)}
                    </p>
                  </div>
                  <div className="text-right shrink-0">
                    <p className={`font-bold ${tx.quantityChanged >= 0 ? 'text-emerald-700' : 'text-red-600'}`}>
                      {tx.quantityChanged >= 0 ? `+${tx.quantityChanged}` : tx.quantityChanged}
                    </p>
                    <p className="text-neutral-500">{tx.previousQuantity} → {tx.newQuantity}</p>
                  </div>
                </div>
              ))}
              {transactions.length === 0 && (
                <p className="text-sm text-neutral-500 text-center py-6">No stock movements recorded for this SKU yet.</p>
              )}
            </div>
          </div>
        </div>
      )}
    </div>
  );
}
