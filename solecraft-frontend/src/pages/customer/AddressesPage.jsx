import { useEffect, useState } from 'react';
import { MapPin, Plus, Trash2 } from 'lucide-react';
import { customerService } from '../../services/customerService';
import { useToast } from '../../hooks/useToast';
import LoadingSpinner from '../../components/common/LoadingSpinner';
import ErrorAlert from '../../components/common/ErrorAlert';
import { extractApiError } from '../../utils/formatters';

export default function AddressesPage() {
  const [addresses, setAddresses] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [form, setForm] = useState({
    fullName: '',
    phone: '',
    addressLine1: '',
    addressLine2: '',
    city: '',
    state: '',
    postalCode: '',
    country: 'India',
    addressType: 'HOME',
    defaultAddress: false,
  });
  const toast = useToast();

  const load = async () => {
    setLoading(true);
    setError('');
    try {
      setAddresses(await customerService.getAddresses());
    } catch (err) {
      setError(extractApiError(err));
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    load();
  }, []);

  const handleAdd = async (e) => {
    e.preventDefault();
    try {
      await customerService.createAddress(form);
      toast.success('Address saved');
      setForm({
        fullName: '',
        phone: '',
        addressLine1: '',
        addressLine2: '',
        city: '',
        state: '',
        postalCode: '',
        country: 'India',
        addressType: 'HOME',
        defaultAddress: false,
      });
      load();
    } catch (err) {
      toast.error(extractApiError(err));
    }
  };

  const handleSetDefault = async (id) => {
    try {
      await customerService.setDefaultAddress(id);
      toast.success('Default address updated');
      load();
    } catch (err) {
      toast.error(extractApiError(err));
    }
  };

  const handleDelete = async (id) => {
    try {
      await customerService.deleteAddress(id);
      toast.success('Address deleted');
      load();
    } catch (err) {
      toast.error(extractApiError(err));
    }
  };

  return (
    <div className="max-w-6xl mx-auto px-4 sm:px-6 py-8 space-y-6">
      <div>
        <h1 className="font-serif text-3xl font-semibold text-neutral-900">Saved Addresses</h1>
        <p className="text-sm text-neutral-500 mt-1">Manage your delivery addresses for faster checkout</p>
      </div>

      {error && <ErrorAlert message={error} onRetry={load} />}

      <div className="grid grid-cols-1 lg:grid-cols-12 gap-6 items-start">
        <form onSubmit={handleAdd} className="lg:col-span-5 bg-white rounded-2xl border border-neutral-200 p-5 space-y-3">
          <h2 className="text-base font-bold text-neutral-900 flex items-center gap-2">
            <Plus className="h-4 w-4" /> Add New Address
          </h2>
          <input
            type="text"
            required
            placeholder="Full Name *"
            value={form.fullName}
            onChange={(e) => setForm({ ...form, fullName: e.target.value })}
            className="w-full h-10 px-3 rounded-xl border border-neutral-200 text-sm"
          />
          <input
            type="tel"
            required
            placeholder="Phone (10-15 digits) *"
            value={form.phone}
            onChange={(e) => setForm({ ...form, phone: e.target.value })}
            className="w-full h-10 px-3 rounded-xl border border-neutral-200 text-sm"
          />
          <input
            type="text"
            required
            placeholder="Address Line 1 *"
            value={form.addressLine1}
            onChange={(e) => setForm({ ...form, addressLine1: e.target.value })}
            className="w-full h-10 px-3 rounded-xl border border-neutral-200 text-sm"
          />
          <div className="grid grid-cols-2 gap-2">
            <input
              type="text"
              required
              placeholder="City *"
              value={form.city}
              onChange={(e) => setForm({ ...form, city: e.target.value })}
              className="h-10 px-3 rounded-xl border border-neutral-200 text-sm"
            />
            <input
              type="text"
              required
              placeholder="State *"
              value={form.state}
              onChange={(e) => setForm({ ...form, state: e.target.value })}
              className="h-10 px-3 rounded-xl border border-neutral-200 text-sm"
            />
          </div>
          <div className="grid grid-cols-2 gap-2">
            <input
              type="text"
              required
              placeholder="Postal Code *"
              value={form.postalCode}
              onChange={(e) => setForm({ ...form, postalCode: e.target.value })}
              className="h-10 px-3 rounded-xl border border-neutral-200 text-sm"
            />
            <select
              value={form.addressType}
              onChange={(e) => setForm({ ...form, addressType: e.target.value })}
              className="h-10 px-3 rounded-xl border border-neutral-200 text-sm"
            >
              <option value="HOME">HOME</option>
              <option value="WORK">WORK</option>
              <option value="OTHER">OTHER</option>
            </select>
          </div>
          <label className="flex items-center gap-2 text-xs text-neutral-700">
            <input
              type="checkbox"
              checked={form.defaultAddress}
              onChange={(e) => setForm({ ...form, defaultAddress: e.target.checked })}
            />
            Set as default address
          </label>
          <button type="submit" className="w-full h-10 rounded-full bg-neutral-900 text-white text-xs font-semibold hover:bg-[#8B6B4D]">
            Save Address
          </button>
        </form>

        <div className="lg:col-span-7 space-y-3">
          {loading ? (
            <LoadingSpinner />
          ) : addresses.length === 0 ? (
            <p className="text-sm text-neutral-500 bg-white rounded-2xl border p-6 text-center">No saved addresses yet.</p>
          ) : (
            addresses.map((addr) => (
              <div key={addr.id} className="bg-white rounded-2xl border border-neutral-200 p-5 flex items-start justify-between gap-4">
                <div className="space-y-1 text-xs">
                  <div className="flex items-center gap-2">
                    <MapPin className="h-3.5 w-3.5 text-neutral-700" />
                    <span className="font-bold text-sm text-neutral-900">{addr.fullName}</span>
                    <span className="px-2 py-0.5 rounded-full bg-neutral-100 text-[10px] font-semibold">{addr.addressType}</span>
                    {addr.defaultAddress && (
                      <span className="px-2 py-0.5 rounded-full bg-emerald-50 text-emerald-700 text-[10px] font-semibold">
                        Default
                      </span>
                    )}
                  </div>
                  <p className="text-neutral-600">{addr.addressLine1}</p>
                  <p className="text-neutral-600">{addr.city}, {addr.state} {addr.postalCode}, {addr.country}</p>
                  <p className="text-neutral-500">Phone: {addr.phone}</p>
                </div>
                <div className="flex items-center gap-2 shrink-0">
                  {!addr.defaultAddress && (
                    <button
                      type="button"
                      onClick={() => handleSetDefault(addr.id)}
                      className="px-3 py-1.5 rounded-full border border-neutral-200 text-xs font-medium hover:bg-neutral-50"
                    >
                      Set Default
                    </button>
                  )}
                  <button
                    type="button"
                    onClick={() => handleDelete(addr.id)}
                    className="p-2 rounded-full border border-red-200 text-red-600 hover:bg-red-50"
                    aria-label="Delete address"
                  >
                    <Trash2 className="h-3.5 w-3.5" />
                  </button>
                </div>
              </div>
            ))
          )}
        </div>
      </div>
    </div>
  );
}
