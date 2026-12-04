import { useSelector } from 'react-redux';

export function useAuth() {
  const { user, accessToken, loading, error } = useSelector((state) => state.auth);
  const roles = user?.roles || [];
  const isAuthenticated = Boolean(accessToken && user);

  return {
    user,
    roles,
    isAuthenticated,
    loading,
    error,
    isAdmin: roles.includes('ADMIN'),
    isCustomer: roles.includes('CUSTOMER'),
    isStaff:
      roles.includes('ADMIN') ||
      roles.includes('MANAGER') ||
      roles.includes('INVENTORY_MANAGER') ||
      roles.includes('ORDER_MANAGER'),
  };
}
