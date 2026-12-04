import axiosClient from '../api/axiosClient';

export const adminService = {
  getDashboard: () => axiosClient.get('/admin/dashboard').then((r) => r.data),
  getReports: (params) => axiosClient.get('/admin/reports', { params }).then((r) => r.data),

  // Users
  getUsers: (params) => axiosClient.get('/admin/users', { params }).then((r) => r.data),
  createStaffUser: (payload) => axiosClient.post('/admin/users', payload).then((r) => r.data),
  updateUserRoles: (userId, roles) =>
    axiosClient.put(`/admin/users/${userId}/roles`, { roles }).then((r) => r.data),
  updateUserStatus: (userId, status) =>
    axiosClient.patch(`/admin/users/${userId}/status`, { status }).then((r) => r.data),

  // Categories
  getCategories: () => axiosClient.get('/admin/categories').then((r) => r.data),
  createCategory: (payload) => axiosClient.post('/admin/categories', payload).then((r) => r.data),
  updateCategory: (id, payload) =>
    axiosClient.put(`/admin/categories/${id}`, payload).then((r) => r.data),
  deactivateCategory: (id) => axiosClient.delete(`/admin/categories/${id}`),

  // Products
  getProducts: (params) => axiosClient.get('/admin/products', { params }).then((r) => r.data),
  getProductById: (id) => axiosClient.get(`/admin/products/${id}`).then((r) => r.data),
  createProduct: (payload) => axiosClient.post('/admin/products', payload).then((r) => r.data),
  updateProduct: (id, payload) =>
    axiosClient.put(`/admin/products/${id}`, payload).then((r) => r.data),
  updateProductStatus: (id, status) =>
    axiosClient.patch(`/admin/products/${id}/status`, { status }).then((r) => r.data),
  deactivateProduct: (id) => axiosClient.delete(`/admin/products/${id}`),

  // Variants & Images
  addVariant: (productId, payload) =>
    axiosClient.post(`/admin/products/${productId}/variants`, payload).then((r) => r.data),
  updateVariant: (variantId, payload) =>
    axiosClient.put(`/admin/variants/${variantId}`, payload).then((r) => r.data),
  deactivateVariant: (variantId) => axiosClient.delete(`/admin/variants/${variantId}`),
  addImageUrl: (productId, payload) =>
    axiosClient.post(`/admin/products/${productId}/images`, payload).then((r) => r.data),
  uploadImageFile: (productId, formData) =>
    axiosClient
      .post(`/admin/products/${productId}/images/upload`, formData, {
        headers: { 'Content-Type': 'multipart/form-data' },
      })
      .then((r) => r.data),
  setPrimaryImage: (productId, imageId) =>
    axiosClient.patch(`/admin/products/${productId}/images/${imageId}/primary`).then((r) => r.data),
  deleteImage: (productId, imageId) =>
    axiosClient.delete(`/admin/products/${productId}/images/${imageId}`),

  // Orders, Payments, Shipments, Reviews
  getOrders: (params) => axiosClient.get('/admin/orders', { params }).then((r) => r.data),
  getOrderById: (orderId) => axiosClient.get(`/admin/orders/${orderId}`).then((r) => r.data),
  updateOrderStatus: (orderId, payload) =>
    axiosClient.put(`/admin/orders/${orderId}/status`, payload).then((r) => r.data),
  getPayments: (params) => axiosClient.get('/admin/payments', { params }).then((r) => r.data),
  refundPayment: (paymentId, payload) =>
    axiosClient.post(`/admin/payments/${paymentId}/refund`, payload).then((r) => r.data),
  getShipments: (params) => axiosClient.get('/admin/shipments', { params }).then((r) => r.data),
  createShipment: (payload) => axiosClient.post('/admin/shipments', payload).then((r) => r.data),
  updateShipment: (shipmentId, payload) =>
    axiosClient.put(`/admin/shipments/${shipmentId}`, payload).then((r) => r.data),
  getReviews: (params) => axiosClient.get('/admin/reviews', { params }).then((r) => r.data),
  moderateReview: (reviewId, approved) =>
    axiosClient.patch(`/admin/reviews/${reviewId}/moderate`, { approved }).then((r) => r.data),
  deleteReview: (reviewId) => axiosClient.delete(`/admin/reviews/${reviewId}`),
};
