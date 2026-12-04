import axiosClient from '../api/axiosClient';

export const customerService = {
  getDashboard: () => axiosClient.get('/customer/dashboard').then((r) => r.data),
  getProfile: () => axiosClient.get('/customer/profile').then((r) => r.data),
  updateProfile: (payload) => axiosClient.put('/customer/profile', payload).then((r) => r.data),
  changePassword: (payload) =>
    axiosClient.post('/customer/profile/change-password', payload).then((r) => r.data),

  // Addresses
  getAddresses: () => axiosClient.get('/customer/addresses').then((r) => r.data),
  createAddress: (payload) => axiosClient.post('/customer/addresses', payload).then((r) => r.data),
  updateAddress: (id, payload) =>
    axiosClient.put(`/customer/addresses/${id}`, payload).then((r) => r.data),
  setDefaultAddress: (id) =>
    axiosClient.patch(`/customer/addresses/${id}/default`).then((r) => r.data),
  deleteAddress: (id) => axiosClient.delete(`/customer/addresses/${id}`),

  // Orders & Tracking
  checkout: (payload) => axiosClient.post('/customer/orders', payload).then((r) => r.data),
  getMyOrders: (params) => axiosClient.get('/customer/orders', { params }).then((r) => r.data),
  getMyOrderById: (orderId) => axiosClient.get(`/customer/orders/${orderId}`).then((r) => r.data),
  cancelOrder: (orderId, reason) =>
    axiosClient.post(`/customer/orders/${orderId}/cancel`, { reason }).then((r) => r.data),
  requestReturn: (orderId, reason) =>
    axiosClient.post(`/customer/orders/${orderId}/return`, { reason }).then((r) => r.data),
  trackOrder: (orderId) =>
    axiosClient.get(`/customer/orders/${orderId}/tracking`).then((r) => r.data),

  // Payments
  initiatePayment: (payload) => axiosClient.post('/customer/payments', payload).then((r) => r.data),
  verifyPayment: (payload) =>
    axiosClient.post('/customer/payments/verify', payload).then((r) => r.data),
  getMyPayments: (params) => axiosClient.get('/customer/payments', { params }).then((r) => r.data),
  getPaymentsByOrder: (orderId) =>
    axiosClient.get(`/customer/payments/order/${orderId}`).then((r) => r.data),

  // Reviews
  getMyReviews: (params) =>
    axiosClient.get('/customer/reviews/my', { params }).then((r) => r.data),
  createReview: (payload) => axiosClient.post('/customer/reviews', payload).then((r) => r.data),
  updateReview: (reviewId, payload) =>
    axiosClient.put(`/customer/reviews/${reviewId}`, payload).then((r) => r.data),
  deleteReview: (reviewId) => axiosClient.delete(`/customer/reviews/${reviewId}`),
};
