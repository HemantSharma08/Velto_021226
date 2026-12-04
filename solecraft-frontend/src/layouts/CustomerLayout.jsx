import { useEffect, useState } from 'react';
import { Link, NavLink, Outlet, useNavigate } from 'react-router-dom';
import { useDispatch, useSelector } from 'react-redux';
import {
  Heart,
  LogOut,
  Menu,
  Search,
  ShoppingBag,
  User as UserIcon,
  X,
  LayoutDashboard,
} from 'lucide-react';
import { useAuth } from '../hooks/useAuth';
import { logout } from '../store/authSlice';
import { fetchCart, resetCartState } from '../store/cartSlice';
import { fetchWishlist, resetWishlistState } from '../store/wishlistSlice';

export default function CustomerLayout() {
  const { user, isAuthenticated, isCustomer, isAdmin, isStaff } = useAuth();
  const cartQty = useSelector((state) => state.cart.cart?.totalQuantity || 0);
  const wishlistCount = useSelector((state) => state.wishlist.totalItems || 0);
  const dispatch = useDispatch();
  const navigate = useNavigate();

  const [searchQuery, setSearchQuery] = useState('');
  const [mobileOpen, setMobileOpen] = useState(false);

  useEffect(() => {
    if (isAuthenticated && isCustomer) {
      dispatch(fetchCart());
      dispatch(fetchWishlist());
    }
  }, [isAuthenticated, isCustomer, dispatch]);

  const handleSearch = (e) => {
    e.preventDefault();
    const q = searchQuery.trim();
    navigate(q ? `/search?q=${encodeURIComponent(q)}` : '/shop');
    setMobileOpen(false);
  };

  const handleLogout = () => {
    dispatch(logout());
    dispatch(resetCartState());
    dispatch(resetWishlistState());
    navigate('/');
  };

  const navLinks = [
    { to: '/', label: 'Home' },
    { to: '/shop', label: 'Shop' },
    { to: '/categories', label: 'Categories' },
    { to: '/about', label: 'About' },
    { to: '/contact', label: 'Contact' },
  ];

  return (
    <div className="min-h-screen flex flex-col bg-[#FAF9F7]">
      <div className="bg-neutral-900 text-neutral-100 text-xs text-center py-2 px-4 tracking-wide">
        Free shipping on orders above ₹2,999 · Craftsmanship Built for Every Mile
      </div>

      <header className="sticky top-0 z-40 bg-white/95 backdrop-blur-md border-b border-neutral-200/80">
        <div className="max-w-7xl mx-auto px-4 sm:px-6 h-16 flex items-center justify-between gap-4">
          <div className="flex items-center gap-6">
            <button
              type="button"
              onClick={() => setMobileOpen(!mobileOpen)}
              className="lg:hidden p-2 rounded-lg text-neutral-700 hover:bg-neutral-100"
              aria-label="Toggle menu"
            >
              {mobileOpen ? <X className="h-5 w-5" /> : <Menu className="h-5 w-5" />}
            </button>
            <Link to="/" className="flex items-center gap-2 font-bold text-xl tracking-tight text-neutral-900">
              <span className="h-7 w-7 rounded-full bg-neutral-900 text-white text-xs flex items-center justify-center font-serif">
                S
              </span>
              SOLECRAFT
            </Link>
            <nav className="hidden lg:flex items-center gap-6">
              {navLinks.map((item) => (
                <NavLink
                  key={item.to}
                  to={item.to}
                  end={item.to === '/'}
                  className={({ isActive }) =>
                    `text-sm font-medium transition ${
                      isActive ? 'text-neutral-900 underline underline-offset-8' : 'text-neutral-600 hover:text-neutral-900'
                    }`
                  }
                >
                  {item.label}
                </NavLink>
              ))}
            </nav>
          </div>

          <form onSubmit={handleSearch} className="hidden md:flex flex-1 max-w-md relative">
            <Search className="h-4 w-4 text-neutral-400 absolute left-3.5 top-1/2 -translate-y-1/2" />
            <input
              type="search"
              value={searchQuery}
              onChange={(e) => setSearchQuery(e.target.value)}
              placeholder="Search sneakers, running shoes, brands..."
              className="w-full h-10 pl-10 pr-4 rounded-full bg-neutral-100 border border-transparent focus:border-neutral-300 focus:bg-white text-sm outline-none transition"
            />
          </form>

          <div className="flex items-center gap-2 sm:gap-3">
            {isStaff && (
              <Link
                to={isAdmin ? '/admin' : '/manager'}
                className="hidden sm:inline-flex items-center gap-1.5 px-3 py-1.5 rounded-full bg-neutral-900 text-white text-xs font-medium hover:bg-[#8B6B4D] transition"
              >
                <LayoutDashboard className="h-3.5 w-3.5" />
                {isAdmin ? 'Admin' : 'Manager'}
              </Link>
            )}

            <Link
              to="/wishlist"
              className="relative p-2 rounded-full text-neutral-700 hover:bg-neutral-100 transition"
              aria-label="Wishlist"
            >
              <Heart className="h-5 w-5" />
              {wishlistCount > 0 && (
                <span className="absolute -top-0.5 -right-0.5 h-4 min-w-4 px-1 rounded-full bg-[#8B6B4D] text-white text-[10px] font-bold flex items-center justify-center">
                  {wishlistCount}
                </span>
              )}
            </Link>

            <Link
              to="/cart"
              className="relative p-2 rounded-full text-neutral-700 hover:bg-neutral-100 transition"
              aria-label="Shopping Cart"
            >
              <ShoppingBag className="h-5 w-5" />
              {cartQty > 0 && (
                <span className="absolute -top-0.5 -right-0.5 h-4 min-w-4 px-1 rounded-full bg-neutral-900 text-white text-[10px] font-bold flex items-center justify-center">
                  {cartQty}
                </span>
              )}
            </Link>

            {isAuthenticated ? (
              <div className="flex items-center gap-2">
                <Link
                  to={isCustomer ? '/account/profile' : isAdmin ? '/admin' : '/manager'}
                  className="inline-flex items-center gap-2 px-3 py-1.5 rounded-full border border-neutral-200 bg-white hover:bg-neutral-50 text-xs font-medium text-neutral-800"
                >
                  <UserIcon className="h-3.5 w-3.5" />
                  <span className="hidden sm:inline max-w-[110px] truncate">{user?.name}</span>
                </Link>
                <button
                  type="button"
                  onClick={handleLogout}
                  className="p-2 rounded-full text-neutral-500 hover:text-red-600 hover:bg-red-50 transition"
                  title="Logout"
                >
                  <LogOut className="h-4 w-4" />
                </button>
              </div>
            ) : (
              <div className="flex items-center gap-2">
                <Link
                  to="/login"
                  className="px-3.5 py-1.5 rounded-full text-xs font-medium text-neutral-700 hover:bg-neutral-100"
                >
                  Login
                </Link>
                <Link
                  to="/register"
                  className="px-4 py-1.5 rounded-full bg-neutral-900 text-white text-xs font-medium hover:bg-[#8B6B4D] transition"
                >
                  Sign Up
                </Link>
              </div>
            )}
          </div>
        </div>

        {mobileOpen && (
          <div className="lg:hidden border-t border-neutral-200 bg-white px-4 py-4 space-y-3">
            <form onSubmit={handleSearch} className="relative">
              <Search className="h-4 w-4 text-neutral-400 absolute left-3.5 top-1/2 -translate-y-1/2" />
              <input
                type="search"
                value={searchQuery}
                onChange={(e) => setSearchQuery(e.target.value)}
                placeholder="Search footwear..."
                className="w-full h-10 pl-10 pr-4 rounded-full bg-neutral-100 text-sm outline-none"
              />
            </form>
            <div className="flex flex-col gap-2">
              {navLinks.map((item) => (
                <Link
                  key={item.to}
                  to={item.to}
                  onClick={() => setMobileOpen(false)}
                  className="py-1.5 text-sm font-medium text-neutral-800"
                >
                  {item.label}
                </Link>
              ))}
              {isCustomer && (
                <Link
                  to="/account/orders"
                  onClick={() => setMobileOpen(false)}
                  className="py-1.5 text-sm font-medium text-neutral-800"
                >
                  My Orders
                </Link>
              )}
            </div>
          </div>
        )}
      </header>

      <main className="flex-1">
        <Outlet />
      </main>

      <footer className="bg-neutral-950 text-neutral-300 mt-16">
        <div className="max-w-7xl mx-auto px-4 sm:px-6 py-12 grid grid-cols-1 md:grid-cols-4 gap-8">
          <div>
            <div className="flex items-center gap-2 font-bold text-lg text-white">
              <span className="h-7 w-7 rounded-full bg-white text-neutral-900 text-xs flex items-center justify-center font-serif">
                S
              </span>
              SOLECRAFT
            </div>
            <p className="mt-3 text-xs text-neutral-400 leading-relaxed">
              Modern performance and everyday footwear engineered for comfort, precision, and enduring style.
            </p>
          </div>
          <div>
            <h4 className="text-xs font-semibold uppercase tracking-wider text-white mb-3">Shop</h4>
            <ul className="space-y-2 text-xs">
              <li><Link to="/shop" className="hover:text-white">All Sneakers</Link></li>
              <li><Link to="/categories" className="hover:text-white">Categories</Link></li>
              <li><Link to="/cart" className="hover:text-white">Shopping Cart</Link></li>
              <li><Link to="/wishlist" className="hover:text-white">Wishlist</Link></li>
            </ul>
          </div>
          <div>
            <h4 className="text-xs font-semibold uppercase tracking-wider text-white mb-3">Account</h4>
            <ul className="space-y-2 text-xs">
              <li><Link to="/account/profile" className="hover:text-white">My Profile</Link></li>
              <li><Link to="/account/orders" className="hover:text-white">My Orders</Link></li>
              <li><Link to="/account/addresses" className="hover:text-white">Saved Addresses</Link></li>
              <li><Link to="/account/reviews" className="hover:text-white">My Reviews</Link></li>
            </ul>
          </div>
          <div>
            <h4 className="text-xs font-semibold uppercase tracking-wider text-white mb-3">Company & Legal</h4>
            <ul className="space-y-2 text-xs">
              <li><Link to="/about" className="hover:text-white">About Us</Link></li>
              <li><Link to="/contact" className="hover:text-white">Contact Us</Link></li>
              <li><Link to="/privacy-policy" className="hover:text-white">Privacy Policy</Link></li>
              <li><Link to="/terms" className="hover:text-white">Terms & Conditions</Link></li>
            </ul>
          </div>
        </div>
        <div className="border-t border-neutral-800 py-4 text-center text-xs text-neutral-500">
          © {new Date().getFullYear()} SOLECRAFT Footwear. All rights reserved.
        </div>
      </footer>
    </div>
  );
}
