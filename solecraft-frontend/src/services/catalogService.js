import axiosClient from '../api/axiosClient';

export const catalogService = {
  getCategories: () => axiosClient.get('/categories').then((r) => r.data),
  getCategoryById: (id) => axiosClient.get(`/categories/${id}`).then((r) => r.data),
  getProducts: (params) => axiosClient.get('/products', { params }).then((r) => r.data),
  getFeaturedProducts: (limit = 8) =>
    axiosClient.get('/products/featured', { params: { limit } }).then((r) => r.data),
  getProductById: (id) => axiosClient.get(`/products/${id}`).then((r) => r.data),
  getProductBySlug: (slug) => axiosClient.get(`/products/slug/${slug}`).then((r) => r.data),
  getProductReviews: (productId, params) =>
    axiosClient.get(`/products/${productId}/reviews`, { params }).then((r) => r.data),
};
