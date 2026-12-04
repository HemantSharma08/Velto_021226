import { useEffect } from 'react';
import { Link } from 'react-router-dom';
import { useDispatch, useSelector } from 'react-redux';
import { Trash2 } from 'lucide-react';
import { fetchWishlist, removeFromWishlist } from '../../store/wishlistSlice';
import { useToast } from '../../hooks/useToast';
import LoadingSpinner from '../../components/common/LoadingSpinner';
import EmptyState from '../../components/common/EmptyState';
import { formatCurrency, resolveImageUrl } from '../../utils/formatters';

export default function WishlistPage() {
  const { items, loading } = useSelector((state) => state.wishlist);
  const dispatch = useDispatch();
  const toast = useToast();

  useEffect(() => {
    dispatch(fetchWishlist());
  }, [dispatch]);

  const handleRemove = async (productId) => {
    const res = await dispatch(removeFromWishlist(productId));
    if (removeFromWishlist.fulfilled.match(res)) {
      toast.success('Removed from wishlist');
    }
  };

  if (loading && items.length === 0) return <LoadingSpinner label="Loading wishlist..." />;

  return (
    <div className="max-w-7xl mx-auto px-4 sm:px-6 py-8 space-y-6">
      <div>
        <h1 className="font-serif text-3xl font-semibold text-neutral-900">Saved Wishlist</h1>
        <p className="text-sm text-neutral-500 mt-1">{items.length} saved footwear items</p>
      </div>

      {items.length === 0 ? (
        <EmptyState
          title="No saved items yet"
          description="Tap the heart icon on any shoe to save it here for later."
          action={
            <Link to="/shop" className="px-6 py-2.5 rounded-full bg-neutral-900 text-white text-xs font-semibold">
              Browse Shoes
            </Link>
          }
        />
      ) : (
        <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-5">
          {items.map((item) => (
            <div key={item.id} className="bg-white rounded-2xl border border-neutral-200 p-4 flex flex-col">
              <Link to={`/products/${item.productId}`} className="rounded-xl shoe-pedestal aspect-[4/3] overflow-hidden mb-3">
                <img
                  src={resolveImageUrl(item.primaryImageUrl)}
                  alt={item.productName}
                  className="w-full h-full object-cover"
                />
              </Link>
              <p className="text-xs text-neutral-500">{item.brand}</p>
              <Link to={`/products/${item.productId}`} className="text-sm font-semibold text-neutral-900 hover:underline mt-0.5">
                {item.productName}
              </Link>
              <p className="text-sm font-bold text-neutral-900 mt-2">{formatCurrency(item.price)}</p>
              <div className="mt-4 flex items-center gap-2">
                <Link
                  to={`/products/${item.productId}`}
                  className="flex-1 h-9 rounded-full bg-neutral-900 text-white text-xs font-semibold flex items-center justify-center hover:bg-[#8B6B4D]"
                >
                  Select Size
                </Link>
                <button
                  type="button"
                  onClick={() => handleRemove(item.productId)}
                  className="h-9 w-9 rounded-full border border-neutral-200 flex items-center justify-center text-neutral-500 hover:text-red-600"
                  aria-label="Remove from wishlist"
                >
                  <Trash2 className="h-4 w-4" />
                </button>
              </div>
            </div>
          ))}
        </div>
      )}
    </div>
  );
}
