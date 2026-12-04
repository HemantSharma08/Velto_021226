import axiosClient from '../api/axiosClient';

export const inventoryService = {
  getInventory: (params) => axiosClient.get('/inventory', { params }).then((r) => r.data),
  getSummary: () => axiosClient.get('/inventory/summary').then((r) => r.data),
  getLowStock: (params) => axiosClient.get('/inventory/low-stock', { params }).then((r) => r.data),
  getOutOfStock: (params) =>
    axiosClient.get('/inventory/out-of-stock', { params }).then((r) => r.data),
  getBySku: (sku) => axiosClient.get(`/inventory/sku/${encodeURIComponent(sku)}`).then((r) => r.data),
  getTransactions: (params) =>
    axiosClient.get('/inventory/transactions', { params }).then((r) => r.data),
  stockIn: (payload) => axiosClient.post('/inventory/stock-in', payload).then((r) => r.data),
  stockOut: (payload) => axiosClient.post('/inventory/stock-out', payload).then((r) => r.data),
  adjustStock: (payload) => axiosClient.post('/inventory/adjustments', payload).then((r) => r.data),
};
