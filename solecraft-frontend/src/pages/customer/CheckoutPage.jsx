import { useEffect, useMemo, useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { useDispatch, useSelector } from 'react-redux';
import { CreditCard, MapPin, Truck } from 'lucide-react';
import { customerService } from '../../services/customerService';
import { fetchCart } from '../../store/cartSlice';
import { useToast } from '../../hooks/useToast';
import LoadingSpinner from '../../components/common/LoadingSpinner';
import { extractApiError, formatCurrency } from '../../utils/formatters';

export default function CheckoutPage() {
  const { cart } = useSelector((state) => state.cart);
  const dispatch = useDispatch();
  const navigate = useNavigate();
  const toast = useToast();

  const [addresses, setAddresses] = useState([]);
  const [selectedAddressId, setSelectedAddressId] = useState(null);
  const [useNewAddress, setUseNewAddress] = useState(false);
  const [newAddress, setNewAddress] = useState({
    fullName: '',
    phone: '',
    addressLine1: '',
    addressLine2: '',
    city: '',
    state: '',
    postalCode: '',
    country: 'India',
    addressType: 'HOME',
  });
  const [paymentMethod, setPaymentMethod] = useState('COD');
  const [notes, setNotes] = useState('');
  const [loading, setLoading] = useState(true);
  const [submitting, setSubmitting] = useState(false);

  const idempotencyKey = useMemo(() => `web-${Date.now()}-${Math.random().toString(36).slice(2, 8)}`, []);

  useEffect(() => {
    async function load() {
      setLoading(true);
      try {
        await dispatch(fetchCart());
        const addrs = await customerService.getAddresses();
        setAddresses(addrs || []);
        if (addrs?.length > 0) {
          const def = addrs.find((a) => a.defaultAddress) || addrs[0];
          setSelectedAddressId(def.id);
        } else {
          setUseNewAddress(true);
        }
      } catch (err) {
        toast.error(extractApiError(err));
      } finally {
        setLoading(false);
      }
    }
    load();
  }, [dispatch]);

  const handlePlaceOrder = async (e) => {
    e.preventDefault();
    if (!cart.items?.length) {
      toast.error('Your cart is empty.');
      return;
    }

    setSubmitting(true);
    try {
      const payload = {
        paymentMethod,
        idempotencyKey,
        notes: notes.trim() || undefined,
      };
      if (useNewAddress) {
        payload.shippingAddress = newAddress;
      } else {
        payload.shippingAddressId = selectedAddressId;
      }

      const order = await customerService.checkout(payload);
      await dispatch(fetchCart());
      toast.success(`Order ${order.orderNumber} placed!`);

      if (paymentMethod === 'ONLINE') {
        navigate(`/payment/${order.id}`);
      } else {
        navigate(`/order-confirmation/${order.id}`);
      }
    } catch (err) {
      toast.error(extractApiError(err));
    } finally {
      setSubmitting(false);
    }
  };

  if (loading) return <LoadingSpinner label="Preparing checkout..." />;

  if (!cart.items?.length) {
    return (
      <div className="max-w-3xl mx-auto px-4 py-16 text-center space-y-4">
        <h1 className="text-2xl font-bold text-neutral-900">Your cart is empty</h1>
        <Link to="/shop" className="inline-block px-6 py-2.5 rounded-full bg-neutral-900 text-white text-xs font-semibold">
          Browse Footwear
        </Link>
      </div>
    );
  }

  return (
    <div className="max-w-7xl mx-auto px-4 sm:px-6 py-8">
      <h1 className="font-serif text-3xl font-semibold text-neutral-900 mb-6">Checkout</h1>

      <form onSubmit={handlePlaceOrder} className="grid grid-cols-1 lg:grid-cols-12 gap-8 items-start">
        <div className="lg:col-span-8 space-y-6">
          {/* Shipping Address */}
          <div className="bg-white rounded-2xl border border-neutral-200 p-6 space-y-4">
            <div className="flex items-center justify-between">
              <div className="flex items-center gap-2">
                <MapPin className="h-4 w-4 text-neutral-900" />
                <h2 className="text-base font-bold text-neutral-900">Delivery Address</h2>
              </div>
              {addresses.length > 0 && (
                <button
                  type="button"
                  onClick={() => setUseNewAddress(!useNewAddress)}
                  className="text-xs font-semibold text-[#8B6B4D] hover:underline"
                >
                  {useNewAddress ? 'Choose Saved Address' : '+ Use New Address'}
                </button>
              )}
            </div>

            {!useNewAddress && addresses.length > 0 ? (
              <div className="grid grid-cols-1 sm:grid-cols-2 gap-3">
                {addresses.map((addr) => (
                  <label
                    key={addr.id}
                    className={`rounded-xl border p-4 cursor-pointer transition text-xs space-y-1 ${
                      selectedAddressId === addr.id
                        ? 'border-neutral-900 bg-neutral-50'
                        : 'border-neutral-200 hover:border-neutral-400'
                    }`}
                  >
                    <div className="flex items-center justify-between">
                      <span className="font-bold text-neutral-900">{addr.fullName}</span>
                      <input
                        type="radio"
                        name="addressId"
                        checked={selectedAddressId === addr.id}
                        onChange={() => setSelectedAddressId(addr.id)}
                      />
                    </div>
                    <p className="text-neutral-600">{addr.addressLine1}</p>
                    <p className="text-neutral-600">{addr.city}, {addr.state} {addr.postalCode}</p>
                    <p className="text-neutral-500">Phone: {addr.phone}</p>
                  </label>
                ))}
              </div>
            ) : (
              <div className="grid grid-cols-1 sm:grid-cols-2 gap-3">
                <input
                  type="text"
                  required
                  placeholder="Full Name *"
                  value={newAddress.fullName}
                  onChange={(e) => setNewAddress({ ...newAddress, fullName: e.target.value })}
                  className="h-10 px-3 rounded-xl border border-neutral-200 text-sm"
                />
                <input
                  type="tel"
                  required
                  placeholder="Phone (10-15 digits) *"
                  value={newAddress.phone}
                  onChange={(e) => setNewAddress({ ...newAddress, phone: e.target.value })}
                  className="h-10 px-3 rounded-xl border border-neutral-200 text-sm"
                />
                <input
                  type="text"
                  required
                  placeholder="Address Line 1 *"
                  value={newAddress.addressLine1}
                  onChange={(e) => setNewAddress({ ...newAddress, addressLine1: e.target.value })}
                  className="sm:col-span-2 h-10 px-3 rounded-xl border border-neutral-200 text-sm"
                />
                <input
                  type="text"
                  required
                  placeholder="City *"
                  value={newAddress.city}
                  onChange={(e) => setNewAddress({ ...newAddress, city: e.target.value })}
                  className="h-10 px-3 rounded-xl border border-neutral-200 text-sm"
                />
                <input
                  type="text"
                  required
                  placeholder="State *"
                  value={newAddress.state}
                  onChange={(e) => setNewAddress({ ...newAddress, state: e.target.value })}
                  className="h-10 px-3 rounded-xl border border-neutral-200 text-sm"
                />
                <input
                  type="text"
                  required
                  placeholder="Postal Code *"
                  value={newAddress.postalCode}
                  onChange={(e) => setNewAddress({ ...newAddress, postalCode: e.target.value })}
                  className="h-10 px-3 rounded-xl border border-neutral-200 text-sm"
                />
                <input
                  type="text"
                  required
                  placeholder="Country *"
                  value={newAddress.country}
                  onChange={(e) => setNewAddress({ ...newAddress, country: e.target.value })}
                  className="h-10 px-3 rounded-xl border border-neutral-200 text-sm"
                />
              </div>
            )}
          </div>

          {/* Payment Method */}
          <div className="bg-white rounded-2xl border border-neutral-200 p-6 space-y-4">
            <div className="flex items-center gap-2">
              <CreditCard className="h-4 w-4 text-neutral-900" />
              <h2 className="text-base font-bold text-neutral-900">Payment Method</h2>
            </div>
            <div className="grid grid-cols-1 sm:grid-cols-2 gap-3">
              <label
                className={`rounded-xl border p-4 cursor-pointer flex items-start gap-3 ${
                  paymentMethod === 'COD' ? 'border-neutral-900 bg-neutral-50' : 'border-neutral-200'
                }`}
              >
                <input
                  type="radio"
                  name="paymentMethod"
                  checked={paymentMethod === 'COD'}
                  onChange={() => setPaymentMethod('COD')}
                  className="mt-1"
                />
                <div>
                  <p className="text-sm font-semibold text-neutral-900">Cash on Delivery (COD)</p>
                  <p className="text-xs text-neutral-500">Pay via cash or UPI when your shoes arrive</p>
                </div>
              </label>
              <label
                className={`rounded-xl border p-4 cursor-pointer flex items-start gap-3 ${
                  paymentMethod === 'ONLINE' ? 'border-neutral-900 bg-neutral-50' : 'border-neutral-200'
                }`}
              >
                <input
                  type="radio"
                  name="paymentMethod"
                  checked={paymentMethod === 'ONLINE'}
                  onChange={() => setPaymentMethod('ONLINE')}
                  className="mt-1"
                />
                <div>
                  <p className="text-sm font-semibold text-neutral-900">Online Payment (Test Gateway)</p>
                  <p className="text-xs text-neutral-500">Verify securely on the next payment step</p>
                </div>
              </label>
            </div>
            <div>
              <label className="text-xs font-medium text-neutral-700">Order Notes (optional)</label>
              <input
                type="text"
                value={notes}
                onChange={(e) => setNotes(e.target.value)}
                placeholder="Delivery instructions..."
                className="mt-1 w-full h-10 px-3 rounded-xl border border-neutral-200 text-sm"
              />
            </div>
          </div>
        </div>

        {/* Summary */}
        <div className="lg:col-span-4 bg-white rounded-2xl border border-neutral-200 p-6 space-y-4 sticky top-20">
          <h2 className="text-base font-bold text-neutral-900">Order Summary</h2>
          <div className="space-y-2.5 max-h-60 overflow-y-auto pr-1">
            {cart.items.map((item) => (
              <div key={item.id} className="flex justify-between text-xs">
                <span className="text-neutral-700">
                  {item.productName} ({item.size}/{item.color}) × {item.quantity}
                </span>
                <span className="font-semibold text-neutral-900">{formatCurrency(item.lineTotal)}</span>
              </div>
            ))}
          </div>
          <div className="pt-3 border-t border-neutral-200 space-y-2 text-sm">
            <div className="flex justify-between text-neutral-600">
              <span>Subtotal</span>
              <span>{formatCurrency(cart.subtotal)}</span>
            </div>
            <div className="flex justify-between text-neutral-600">
              <span>Shipping</span>
              <span>{Number(cart.estimatedShipping) === 0 ? 'Free' : formatCurrency(cart.estimatedShipping)}</span>
            </div>
            <div className="flex justify-between font-bold text-base text-neutral-900 pt-2 border-t border-neutral-200">
              <span>Total</span>
              <span>{formatCurrency(cart.total)}</span>
            </div>
          </div>
          <button
            type="submit"
            disabled={submitting}
            className="w-full h-12 rounded-full bg-neutral-900 text-white text-sm font-semibold inline-flex items-center justify-center gap-2 hover:bg-[#8B6B4D] transition disabled:opacity-50"
          >
            <Truck className="h-4 w-4" />
            {submitting ? 'Placing Order...' : 'Place Order'}
          </button>
        </div>
      </form>
    </div>
  );
}
