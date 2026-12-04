import axiosClient from '../api/axiosClient';

export const managerService = {
  getDashboard: () => axiosClient.get('/manager/dashboard').then((r) => r.data),
  getReports: (params) => axiosClient.get('/manager/reports', { params }).then((r) => r.data),
  getProducts: (params) => axiosClient.get('/manager/products', { params }).then((r) => r.data),
  updateProduct: (id, payload) =>
    axiosClient.put(`/manager/products/${id}`, payload).then((r) => r.data),
  updateProductStatus: (id, status) =>
    axiosClient.patch(`/manager/products/${id}/status`, { status }).then((r) => r.data),
  getOrders: (params) => axiosClient.get('/manager/orders', { params }).then((r) => r.data),
  getOrderById: (orderId) => axiosClient.get(`/manager/orders/${orderId}`).then((r) => r.data),
  updateOrderStatus: (orderId, payload) =>
    axiosClient.put(`/manager/orders/${orderId}/status`, payload).then((r) => r.data),
  getShipments: (params) => axiosClient.get('/manager/shipments', { params }).then((r) => r.data),
  createShipment: (payload) => axiosClient.post('/manager/shipments', payload).then((r) => r.data),
  updateShipment: (shipmentId, payload) =>
    axiosClient.put(`/manager/shipments/${shipmentId}`, payload).then((r) => r.data),
};
