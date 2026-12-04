import { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { useDispatch } from 'react-redux';
import { Heart, MapPin, Package, ShoppingBag } from 'lucide-react';
import { customerService } from '../../services/customerService';
import { updateAuthUser } from '../../store/authSlice';
import { useToast } from '../../hooks/useToast';
import DashboardCard from '../../components/common/DashboardCard';
import LoadingSpinner from '../../components/common/LoadingSpinner';
import ErrorAlert from '../../components/common/ErrorAlert';
import { extractApiError, formatCurrency } from '../../utils/formatters';

export default function ProfilePage() {
  const [dashboard, setDashboard] = useState(null);
  const [profileForm, setProfileForm] = useState({ name: '', phone: '', email: '' });
  const [passForm, setPassForm] = useState({ currentPassword: '', newPassword: '' });
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const dispatch = useDispatch();
  const toast = useToast();

  const load = async () => {
    setLoading(true);
    setError('');
    try {
      const [dash, prof] = await Promise.all([
        customerService.getDashboard(),
        customerService.getProfile(),
      ]);
      setDashboard(dash);
      setProfileForm({ name: prof.name || '', phone: prof.phone || '', email: prof.email || '' });
    } catch (err) {
      setError(extractApiError(err));
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    load();
  }, []);

  const handleProfileSave = async (e) => {
    e.preventDefault();
    try {
      const updated = await customerService.updateProfile({
        name: profileForm.name.trim(),
        phone: profileForm.phone.trim(),
      });
      dispatch(updateAuthUser({ name: updated.name }));
      toast.success('Profile updated');
    } catch (err) {
      toast.error(extractApiError(err));
    }
  };

  const handlePasswordChange = async (e) => {
    e.preventDefault();
    try {
      await customerService.changePassword(passForm);
      toast.success('Password updated');
      setPassForm({ currentPassword: '', newPassword: '' });
    } catch (err) {
      toast.error(extractApiError(err));
    }
  };

  if (loading) return <LoadingSpinner label="Loading your account..." />;
  if (error) return <div className="max-w-6xl mx-auto p-6"><ErrorAlert message={error} onRetry={load} /></div>;

  return (
    <div className="max-w-6xl mx-auto px-4 sm:px-6 py-8 space-y-8">
      <div className="flex flex-wrap items-center justify-between gap-4">
        <div>
          <h1 className="font-serif text-3xl font-semibold text-neutral-900">My Account</h1>
          <p className="text-sm text-neutral-500">{profileForm.email}</p>
        </div>
        <div className="flex flex-wrap gap-2">
          <Link to="/account/orders" className="px-4 py-2 rounded-full border border-neutral-200 bg-white text-xs font-semibold">
            My Orders
          </Link>
          <Link to="/account/addresses" className="px-4 py-2 rounded-full border border-neutral-200 bg-white text-xs font-semibold">
            Addresses ({dashboard?.savedAddressesCount || 0})
          </Link>
          <Link to="/account/reviews" className="px-4 py-2 rounded-full border border-neutral-200 bg-white text-xs font-semibold">
            My Reviews
          </Link>
        </div>
      </div>

      {dashboard && (
        <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-4">
          <DashboardCard title="Total Orders" value={dashboard.totalOrders} subtitle={`${dashboard.activeOrdersCount} active · ${dashboard.deliveredOrdersCount} delivered`} icon={Package} />
          <DashboardCard title="Cart Subtotal" value={formatCurrency(dashboard.cartSubtotal)} subtitle={`${dashboard.cartTotalQuantity} items in cart`} icon={ShoppingBag} />
          <DashboardCard title="Wishlist" value={dashboard.wishlistCount} subtitle="Saved pairs" icon={Heart} />
          <DashboardCard title="Saved Addresses" value={dashboard.savedAddressesCount} subtitle="Delivery locations" icon={MapPin} />
        </div>
      )}

      <div className="grid grid-cols-1 md:grid-cols-2 gap-6">
        <form onSubmit={handleProfileSave} className="bg-white rounded-2xl border border-neutral-200 p-6 space-y-4">
          <h2 className="text-base font-bold text-neutral-900">Personal Details</h2>
          <div>
            <label className="text-xs font-medium text-neutral-600">Full Name</label>
            <input
              type="text"
              required
              value={profileForm.name}
              onChange={(e) => setProfileForm({ ...profileForm, name: e.target.value })}
              className="mt-1 w-full h-10 px-3 rounded-xl border border-neutral-200 text-sm"
            />
          </div>
          <div>
            <label className="text-xs font-medium text-neutral-600">Phone</label>
            <input
              type="tel"
              value={profileForm.phone}
              onChange={(e) => setProfileForm({ ...profileForm, phone: e.target.value })}
              placeholder="10-15 digits"
              className="mt-1 w-full h-10 px-3 rounded-xl border border-neutral-200 text-sm"
            />
          </div>
          <button type="submit" className="px-6 h-10 rounded-full bg-neutral-900 text-white text-xs font-semibold hover:bg-[#8B6B4D]">
            Save Profile
          </button>
        </form>

        <form onSubmit={handlePasswordChange} className="bg-white rounded-2xl border border-neutral-200 p-6 space-y-4">
          <h2 className="text-base font-bold text-neutral-900">Change Password</h2>
          <div>
            <label className="text-xs font-medium text-neutral-600">Current Password</label>
            <input
              type="password"
              required
              value={passForm.currentPassword}
              onChange={(e) => setPassForm({ ...passForm, currentPassword: e.target.value })}
              className="mt-1 w-full h-10 px-3 rounded-xl border border-neutral-200 text-sm"
            />
          </div>
          <div>
            <label className="text-xs font-medium text-neutral-600">New Password (min 8 chars)</label>
            <input
              type="password"
              required
              minLength={8}
              value={passForm.newPassword}
              onChange={(e) => setPassForm({ ...passForm, newPassword: e.target.value })}
              className="mt-1 w-full h-10 px-3 rounded-xl border border-neutral-200 text-sm"
            />
          </div>
          <button type="submit" className="px-6 h-10 rounded-full bg-neutral-900 text-white text-xs font-semibold hover:bg-[#8B6B4D]">
            Update Password
          </button>
        </form>
      </div>
    </div>
  );
}
