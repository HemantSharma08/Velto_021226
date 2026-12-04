import { useState } from 'react';
import { Link, NavLink, Outlet, useNavigate } from 'react-router-dom';
import { useDispatch } from 'react-redux';
import {
  BarChart3,
  Boxes,
  LayoutDashboard,
  LogOut,
  Menu,
  Package,
  ShoppingCart,
  Store,
  X,
} from 'lucide-react';
import { useAuth } from '../hooks/useAuth';
import { logout } from '../store/authSlice';
import { hasAnyRole } from '../utils/formatters';

export default function ManagerLayout() {
  const { user, roles } = useAuth();
  const dispatch = useDispatch();
  const navigate = useNavigate();
  const [sidebarOpen, setSidebarOpen] = useState(false);

  const links = [
    {
      to: '/manager',
      label: 'Operations Dashboard',
      icon: LayoutDashboard,
      end: true,
      allowed: ['ADMIN', 'MANAGER', 'INVENTORY_MANAGER', 'ORDER_MANAGER'],
    },
    {
      to: '/manager/products',
      label: 'Catalog Products',
      icon: Package,
      allowed: ['ADMIN', 'MANAGER', 'INVENTORY_MANAGER', 'ORDER_MANAGER'],
    },
    {
      to: '/manager/inventory',
      label: 'Inventory & Stock',
      icon: Boxes,
      allowed: ['ADMIN', 'MANAGER', 'INVENTORY_MANAGER'],
    },
    {
      to: '/manager/orders',
      label: 'Orders & Shipping',
      icon: ShoppingCart,
      allowed: ['ADMIN', 'MANAGER', 'ORDER_MANAGER'],
    },
    {
      to: '/manager/reports',
      label: 'Reports',
      icon: BarChart3,
      allowed: ['ADMIN', 'MANAGER'],
    },
  ].filter((l) => hasAnyRole(roles, l.allowed));

  const handleLogout = () => {
    dispatch(logout());
    navigate('/login');
  };

  return (
    <div className="min-h-screen bg-[#F5F5F4] flex">
      <aside
        className={`fixed inset-y-0 left-0 z-40 w-64 bg-white border-r border-neutral-200 flex flex-col transition-transform lg:static lg:translate-x-0 ${
          sidebarOpen ? 'translate-x-0' : '-translate-x-full'
        }`}
      >
        <div className="h-16 px-5 border-b border-neutral-200 flex items-center justify-between">
          <Link to="/manager" className="flex items-center gap-2.5 font-bold text-base tracking-tight">
            <span className="h-7 w-7 rounded-lg bg-[#8B6B4D] text-white text-xs flex items-center justify-center font-serif">
              S
            </span>
            SOLECRAFT Ops
          </Link>
          <button
            type="button"
            onClick={() => setSidebarOpen(false)}
            className="lg:hidden p-1.5 rounded-lg text-neutral-500 hover:bg-neutral-100"
          >
            <X className="h-4 w-4" />
          </button>
        </div>

        <nav className="flex-1 p-3 space-y-1 overflow-y-auto">
          {links.map((item) => {
            const Icon = item.icon;
            return (
              <NavLink
                key={item.to}
                to={item.to}
                end={item.end}
                onClick={() => setSidebarOpen(false)}
                className={({ isActive }) =>
                  `flex items-center gap-3 px-3.5 py-2.5 rounded-xl text-sm font-medium transition ${
                    isActive
                      ? 'bg-[#8B6B4D] text-white shadow-xs'
                      : 'text-neutral-600 hover:bg-neutral-100 hover:text-neutral-900'
                  }`
                }
              >
                <Icon className="h-4 w-4 shrink-0" />
                {item.label}
              </NavLink>
            );
          })}
        </nav>

        <div className="p-3 border-t border-neutral-200 space-y-2">
          <Link
            to="/"
            className="flex items-center gap-2.5 px-3.5 py-2 rounded-xl text-xs font-medium text-neutral-600 hover:bg-neutral-100"
          >
            <Store className="h-4 w-4" />
            View Storefront
          </Link>
          <button
            type="button"
            onClick={handleLogout}
            className="w-full flex items-center gap-2.5 px-3.5 py-2 rounded-xl text-xs font-medium text-red-600 hover:bg-red-50"
          >
            <LogOut className="h-4 w-4" />
            Logout
          </button>
        </div>
      </aside>

      <div className="flex-1 min-w-0 flex flex-col">
        <header className="h-16 bg-white border-b border-neutral-200 px-4 sm:px-6 flex items-center justify-between gap-4">
          <div className="flex items-center gap-3">
            <button
              type="button"
              onClick={() => setSidebarOpen(true)}
              className="lg:hidden p-2 rounded-lg text-neutral-600 hover:bg-neutral-100"
            >
              <Menu className="h-5 w-5" />
            </button>
            <span className="text-xs font-medium text-neutral-500 uppercase tracking-wider">
              Manager & Operations Panel
            </span>
          </div>
          <div className="flex items-center gap-3">
            <div className="text-right hidden sm:block">
              <p className="text-sm font-semibold text-neutral-900">{user?.name}</p>
              <p className="text-[11px] text-neutral-500">{user?.roles?.join(', ')}</p>
            </div>
            <div className="h-9 w-9 rounded-full bg-[#8B6B4D] text-white text-xs font-bold flex items-center justify-center">
              {user?.name?.charAt(0)?.toUpperCase() || 'M'}
            </div>
          </div>
        </header>

        <main className="flex-1 p-4 sm:p-6 max-w-[1440px] w-full mx-auto">
          <Outlet />
        </main>
      </div>
    </div>
  );
}
