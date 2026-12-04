import { useEffect } from 'react';
import { BrowserRouter, Navigate, Route, Routes } from 'react-router-dom';
import { useDispatch } from 'react-redux';
import { registerUnauthorizedHandler } from './api/axiosClient';
import { logout } from './store/authSlice';
import { resetCartState } from './store/cartSlice';
import { resetWishlistState } from './store/wishlistSlice';
import ToastContainer from './components/common/ToastContainer';

import CustomerLayout from './layouts/CustomerLayout';
import AdminLayout from './layouts/AdminLayout';
import ManagerLayout from './layouts/ManagerLayout';
import ProtectedRoute from './routes/ProtectedRoute';
import RoleBasedRoute from './routes/RoleBasedRoute';

// Auth & Errors
import LoginPage from './pages/auth/LoginPage';
import RegisterPage from './pages/auth/RegisterPage';
import ForgotPasswordPage from './pages/auth/ForgotPasswordPage';
import ResetPasswordPage from './pages/auth/ResetPasswordPage';
import UnauthorizedPage from './pages/errors/UnauthorizedPage';
import ForbiddenPage from './pages/errors/ForbiddenPage';

// Customer Storefront & Account
import HomePage from './pages/customer/HomePage';
import ShopPage from './pages/customer/ShopPage';
import CategoriesPage from './pages/customer/CategoriesPage';
import ProductDetailsPage from './pages/customer/ProductDetailsPage';
import CartPage from './pages/customer/CartPage';
import WishlistPage from './pages/customer/WishlistPage';
import CheckoutPage from './pages/customer/CheckoutPage';
import PaymentPage from './pages/customer/PaymentPage';
import OrderConfirmationPage from './pages/customer/OrderConfirmationPage';
import OrdersPage from './pages/customer/OrdersPage';
import OrderDetailsPage from './pages/customer/OrderDetailsPage';
import TrackOrderPage from './pages/customer/TrackOrderPage';
import AddressesPage from './pages/customer/AddressesPage';
import ProfilePage from './pages/customer/ProfilePage';
import CustomerReviewsPage from './pages/customer/CustomerReviewsPage';
import { AboutPage, ContactPage, PrivacyPolicyPage, TermsPage } from './pages/static/StaticPages';

// Admin & Manager
import AdminDashboardPage from './pages/admin/AdminDashboardPage';
import AdminProductsPage from './pages/admin/AdminProductsPage';
import AdminCategoriesPage from './pages/admin/AdminCategoriesPage';
import AdminInventoryPage from './pages/admin/AdminInventoryPage';
import AdminOrdersPage from './pages/admin/AdminOrdersPage';
import AdminPaymentsPage from './pages/admin/AdminPaymentsPage';
import AdminUsersPage from './pages/admin/AdminUsersPage';
import AdminReviewsPage from './pages/admin/AdminReviewsPage';
import AdminReportsPage from './pages/admin/AdminReportsPage';
import ManagerDashboardPage from './pages/manager/ManagerDashboardPage';

export default function App() {
  const dispatch = useDispatch();

  useEffect(() => {
    registerUnauthorizedHandler(() => {
      dispatch(logout());
      dispatch(resetCartState());
      dispatch(resetWishlistState());
    });
  }, [dispatch]);

  return (
    <BrowserRouter>
      <ToastContainer />
      <Routes>
        {/* Public Storefront & Auth Routes */}
        <Route element={<CustomerLayout />}>
          <Route path="/" element={<HomePage />} />
          <Route path="/shop" element={<ShopPage title="Shop All Footwear" />} />
          <Route path="/products" element={<ShopPage title="All Products" />} />
          <Route path="/products/:id" element={<ProductDetailsPage />} />
          <Route path="/categories" element={<CategoriesPage />} />
          <Route path="/categories/:categoryId" element={<ShopPage title="Category Collection" />} />
          <Route path="/search" element={<ShopPage title="Search Results" />} />

          <Route path="/login" element={<LoginPage />} />
          <Route path="/register" element={<RegisterPage />} />
          <Route path="/forgot-password" element={<ForgotPasswordPage />} />
          <Route path="/reset-password" element={<ResetPasswordPage />} />

          <Route path="/about" element={<AboutPage />} />
          <Route path="/contact" element={<ContactPage />} />
          <Route path="/privacy-policy" element={<PrivacyPolicyPage />} />
          <Route path="/terms" element={<TermsPage />} />
          <Route path="/unauthorized" element={<UnauthorizedPage />} />
          <Route path="/forbidden" element={<ForbiddenPage />} />

          {/* Customer Protected Routes */}
          <Route element={<ProtectedRoute />}>
            <Route element={<RoleBasedRoute allowedRoles={['CUSTOMER']} />}>
              <Route path="/cart" element={<CartPage />} />
              <Route path="/wishlist" element={<WishlistPage />} />
              <Route path="/checkout" element={<CheckoutPage />} />
              <Route path="/payment/:orderId" element={<PaymentPage />} />
              <Route path="/order-confirmation/:orderId" element={<OrderConfirmationPage />} />
              <Route path="/account/profile" element={<ProfilePage />} />
              <Route path="/account/addresses" element={<AddressesPage />} />
              <Route path="/account/orders" element={<OrdersPage />} />
              <Route path="/account/orders/:orderId" element={<OrderDetailsPage />} />
              <Route path="/account/orders/:orderId/track" element={<TrackOrderPage />} />
              <Route path="/account/reviews" element={<CustomerReviewsPage />} />
            </Route>
          </Route>
        </Route>

        {/* Admin Panel */}
        <Route element={<ProtectedRoute />}>
          <Route element={<RoleBasedRoute allowedRoles={['ADMIN']} />}>
            <Route path="/admin" element={<AdminLayout />}>
              <Route index element={<AdminDashboardPage />} />
              <Route path="products" element={<AdminProductsPage mode="admin" />} />
              <Route path="categories" element={<AdminCategoriesPage />} />
              <Route path="inventory" element={<AdminInventoryPage />} />
              <Route path="orders" element={<AdminOrdersPage mode="admin" />} />
              <Route path="payments" element={<AdminPaymentsPage />} />
              <Route path="users" element={<AdminUsersPage />} />
              <Route path="reviews" element={<AdminReviewsPage />} />
              <Route path="reports" element={<AdminReportsPage mode="admin" />} />
            </Route>
          </Route>
        </Route>

        {/* Manager & Specialized Staff Panel */}
        <Route element={<ProtectedRoute />}>
          <Route
            element={
              <RoleBasedRoute
                allowedRoles={['ADMIN', 'MANAGER', 'INVENTORY_MANAGER', 'ORDER_MANAGER']}
              />
            }
          >
            <Route path="/manager" element={<ManagerLayout />}>
              <Route index element={<ManagerDashboardPage />} />
              <Route path="products" element={<AdminProductsPage mode="manager" />} />
              <Route element={<RoleBasedRoute allowedRoles={['ADMIN', 'MANAGER', 'INVENTORY_MANAGER']} />}>
                <Route path="inventory" element={<AdminInventoryPage />} />
              </Route>
              <Route element={<RoleBasedRoute allowedRoles={['ADMIN', 'MANAGER', 'ORDER_MANAGER']} />}>
                <Route path="orders" element={<AdminOrdersPage mode="manager" />} />
              </Route>
              <Route element={<RoleBasedRoute allowedRoles={['ADMIN', 'MANAGER']} />}>
                <Route path="reports" element={<AdminReportsPage mode="manager" />} />
              </Route>
            </Route>
          </Route>
        </Route>

        <Route path="*" element={<Navigate to="/" replace />} />
      </Routes>
    </BrowserRouter>
  );
}
