import { useEffect } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { useDispatch, useSelector } from 'react-redux';
import { ArrowRight, Trash2 } from 'lucide-react';
import { clearCart, fetchCart, removeCartItem, updateCartItem } from '../../store/cartSlice';
import { useToast } from '../../hooks/useToast';
import LoadingSpinner from '../../components/common/LoadingSpinner';
import EmptyState from '../../components/common/EmptyState';
import { formatCurrency, resolveImageUrl } from '../../utils/formatters';

export default function CartPage() {
  const { cart, loading } = useSelector((state) => state.cart);
  const dispatch = useDispatch();
  const navigate = useNavigate();
  const toast = useToast();

  useEffect(() => {
    dispatch(fetchCart());
  }, [dispatch]);

  const handleQtyChange = async (itemId, qty) => {
    if (qty < 1) return;
    const res = await dispatch(updateCartItem({ itemId, quantity: qty }));
    if (updateCartItem.rejected.match(res)) {
      toast.error(res.payload || 'Unable to update quantity');
    }
  };

  const handleRemove = async (itemId) => {
    const res = await dispatch(removeCartItem(itemId));
    if (removeCartItem.fulfilled.match(res)) {
      toast.success('Item removed from cart');
    }
  };

  const handleClear = async () => {
    await dispatch(clearCart());
    toast.success('Cart cleared');
  };

  if (loading && (!cart.items || cart.items.length === 0)) {
    return <LoadingSpinner label="Loading your shopping cart..." />;
  }

  const items = cart?.items || [];

  return (
    <div className="max-w-7xl mx-auto px-4 sm:px-6 py-8 space-y-6">
      <div className="flex items-center justify-between">
        <div>
          <h1 className="font-serif text-3xl font-semibold text-neutral-900">Shopping Cart</h1>
          <p className="text-sm text-neutral-500 mt-1">{cart.totalQuantity || 0} pairs selected</p>
        </div>
        {items.length > 0 && (
          <button
            type="button"
            onClick={handleClear}
            className="text-xs font-medium text-red-600 hover:underline"
          >
            Clear Cart
          </button>
        )}
      </div>

      {items.length === 0 ? (
        <EmptyState
          title="Your cart is empty"
          description="Explore our running, court, and lifestyle sneakers to find your perfect fit."
          action={
            <Link to="/shop" className="px-6 py-2.5 rounded-full bg-neutral-900 text-white text-xs font-semibold hover:bg-[#8B6B4D]">
              Start Shopping
            </Link>
          }
        />
      ) : (
        <div className="grid grid-cols-1 lg:grid-cols-12 gap-8 items-start">
          <div className="lg:col-span-8 space-y-3">
            {items.map((item) => (
              <div
                key={item.id}
                className="bg-white rounded-2xl border border-neutral-200 p-4 flex flex-col sm:flex-row sm:items-center justify-between gap-4"
              >
                <div className="flex items-center gap-4">
                  <Link to={`/products/${item.productId}`} className="h-20 w-24 rounded-xl shoe-pedestal overflow-hidden shrink-0">
                    <img
                      src={resolveImageUrl(item.primaryImageUrl)}
                      alt={item.productName}
                      className="w-full h-full object-cover"
                    />
                  </Link>
                  <div>
                    <Link to={`/products/${item.productId}`} className="text-sm font-semibold text-neutral-900 hover:underline">
                      {item.productName}
                    </Link>
                    <p className="text-xs text-neutral-500 mt-0.5">
                      Size {item.size} · {item.color} · SKU {item.sku}
                    </p>
                    <p className="text-sm font-bold text-neutral-900 mt-1">{formatCurrency(item.unitPrice)}</p>
                    {!item.available && (
                      <p className="text-xs text-red-600 font-medium mt-1">
                        Only {item.availableStock} left — adjust quantity before checkout
                      </p>
                    )}
                  </div>
                </div>

                <div className="flex items-center justify-between sm:justify-end gap-4">
                  <div className="flex items-center border border-neutral-200 rounded-full h-9 px-1.5">
                    <button
                      type="button"
                      onClick={() => handleQtyChange(item.id, item.quantity - 1)}
                      className="w-7 h-7 rounded-full hover:bg-neutral-100 text-sm font-bold"
                    >
                      -
                    </button>
                    <span className="w-8 text-center text-xs font-semibold">{item.quantity}</span>
                    <button
                      type="button"
                      onClick={() => handleQtyChange(item.id, item.quantity + 1)}
                      className="w-7 h-7 rounded-full hover:bg-neutral-100 text-sm font-bold"
                    >
                      +
                    </button>
                  </div>
                  <p className="text-sm font-bold text-neutral-900 w-24 text-right">
                    {formatCurrency(item.lineTotal)}
                  </p>
                  <button
                    type="button"
                    onClick={() => handleRemove(item.id)}
                    className="p-2 rounded-full text-neutral-400 hover:text-red-600 hover:bg-red-50"
                    aria-label="Remove item"
                  >
                    <Trash2 className="h-4 w-4" />
                  </button>
                </div>
              </div>
            ))}
          </div>

          <div className="lg:col-span-4 bg-white rounded-2xl border border-neutral-200 p-6 space-y-4 sticky top-20">
            <h2 className="text-base font-bold text-neutral-900">Order Summary</h2>
            <div className="space-y-2 text-sm">
              <div className="flex justify-between text-neutral-600">
                <span>Subtotal</span>
                <span>{formatCurrency(cart.subtotal)}</span>
              </div>
              <div className="flex justify-between text-neutral-600">
                <span>Estimated Shipping</span>
                <span>{Number(cart.estimatedShipping) === 0 ? 'Free' : formatCurrency(cart.estimatedShipping)}</span>
              </div>
              <div className="pt-3 border-t border-neutral-200 flex justify-between font-bold text-base text-neutral-900">
                <span>Total</span>
                <span>{formatCurrency(cart.total)}</span>
              </div>
            </div>

            <button
              type="button"
              onClick={() => navigate('/checkout')}
              className="w-full h-11 rounded-full bg-neutral-900 text-white text-sm font-semibold inline-flex items-center justify-center gap-2 hover:bg-[#8B6B4D] transition"
            >
              Proceed to Checkout
              <ArrowRight className="h-4 w-4" />
            </button>
          </div>
        </div>
      )}
    </div>
  );
}
