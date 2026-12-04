import { useEffect, useMemo, useState } from 'react';
import { Link, useNavigate, useParams } from 'react-router-dom';
import { useDispatch, useSelector } from 'react-redux';
import { Heart, ShoppingBag, Star, Truck } from 'lucide-react';
import { catalogService } from '../../services/catalogService';
import { addToCart } from '../../store/cartSlice';
import { addToWishlist, removeFromWishlist } from '../../store/wishlistSlice';
import { useAuth } from '../../hooks/useAuth';
import { useToast } from '../../hooks/useToast';
import LoadingSpinner from '../../components/common/LoadingSpinner';
import ErrorAlert from '../../components/common/ErrorAlert';
import { extractApiError, formatCurrency, formatDate, resolveImageUrl } from '../../utils/formatters';

export default function ProductDetailsPage() {
  const { id } = useParams();
  const [product, setProduct] = useState(null);
  const [reviewsData, setReviewsData] = useState(null);
  const [activeImage, setActiveImage] = useState('');
  const [selectedColor, setSelectedColor] = useState('');
  const [selectedSize, setSelectedSize] = useState('');
  const [quantity, setQuantity] = useState(1);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');

  const { isAuthenticated, isCustomer } = useAuth();
  const wishlistItems = useSelector((state) => state.wishlist.items);
  const dispatch = useDispatch();
  const navigate = useNavigate();
  const toast = useToast();

  useEffect(() => {
    async function load() {
      setLoading(true);
      setError('');
      try {
        const [prod, rev] = await Promise.all([
          catalogService.getProductById(id),
          catalogService.getProductReviews(id, { page: 0, size: 10 }),
        ]);
        setProduct(prod);
        setReviewsData(rev);

        const primary =
          prod.images?.find((img) => img.primaryImage)?.imageUrl ||
          prod.images?.[0]?.imageUrl ||
          '';
        setActiveImage(primary);

        const activeVariants = (prod.variants || []).filter((v) => v.active);
        const firstInStock = activeVariants.find((v) => (v.stockQuantity ?? 0) > 0) || activeVariants[0];
        if (firstInStock) {
          setSelectedColor(firstInStock.color);
          setSelectedSize(firstInStock.size);
        }
      } catch (err) {
        setError(extractApiError(err));
      } finally {
        setLoading(false);
      }
    }
    load();
  }, [id]);

  const activeVariants = useMemo(
    () => (product?.variants || []).filter((v) => v.active),
    [product]
  );

  const colors = useMemo(
    () => [...new Set(activeVariants.map((v) => v.color))],
    [activeVariants]
  );

  const sizesForColor = useMemo(
    () => activeVariants.filter((v) => !selectedColor || v.color === selectedColor),
    [activeVariants, selectedColor]
  );

  const selectedVariant = useMemo(
    () =>
      activeVariants.find(
        (v) => v.color === selectedColor && v.size === selectedSize
      ) || null,
    [activeVariants, selectedColor, selectedSize]
  );

  const inWishlist = wishlistItems.some((i) => i.productId === Number(id));

  const handleAddToCart = async () => {
    if (!selectedVariant) {
      toast.error('Please select an available color and size.');
      return;
    }
    if (!isAuthenticated || !isCustomer) {
      toast.info('Please sign in as a customer to add items to your cart.');
      navigate('/login');
      return;
    }
    const res = await dispatch(addToCart({ variantId: selectedVariant.id, quantity }));
    if (addToCart.fulfilled.match(res)) {
      toast.success('Added to cart!');
    } else {
      toast.error(res.payload || 'Unable to add item');
    }
  };

  const handleToggleWishlist = async () => {
    if (!isAuthenticated || !isCustomer) {
      toast.info('Please sign in as a customer to save favorites.');
      navigate('/login');
      return;
    }
    const thunk = inWishlist ? removeFromWishlist(Number(id)) : addToWishlist(Number(id));
    const res = await dispatch(thunk);
    if (res.meta.requestStatus === 'fulfilled') {
      toast.success(inWishlist ? 'Removed from wishlist' : 'Saved to wishlist');
    }
  };

  if (loading) return <LoadingSpinner label="Loading shoe details..." />;
  if (error) return <div className="max-w-5xl mx-auto p-6"><ErrorAlert message={error} /></div>;
  if (!product) return null;

  const displayPrice = selectedVariant?.effectivePrice ?? product.price;
  const availableStock = selectedVariant?.stockQuantity ?? 0;

  return (
    <div className="max-w-7xl mx-auto px-4 sm:px-6 py-8 space-y-14">
      <div className="text-xs text-neutral-500 flex items-center gap-2">
        <Link to="/" className="hover:underline">Home</Link>
        <span>/</span>
        <Link to={`/categories/${product.categoryId}`} className="hover:underline">{product.categoryName}</Link>
        <span>/</span>
        <span className="text-neutral-900 font-medium">{product.name}</span>
      </div>

      {/* Product Detail Split (inspired by uploaded screenshot #2) */}
      <div className="grid grid-cols-1 lg:grid-cols-12 gap-10 items-start">
        {/* Left: Gallery */}
        <div className="lg:col-span-7 space-y-4">
          <div className="rounded-3xl shoe-pedestal border border-neutral-200/70 aspect-[4/3] overflow-hidden flex items-center justify-center">
            <img
              src={resolveImageUrl(activeImage)}
              alt={product.name}
              className="w-full h-full object-cover"
            />
          </div>
          {product.images?.length > 1 && (
            <div className="flex gap-3 overflow-x-auto pb-1">
              {product.images.map((img) => (
                <button
                  key={img.id}
                  type="button"
                  onClick={() => setActiveImage(img.imageUrl)}
                  className={`h-20 w-24 rounded-2xl overflow-hidden border-2 shrink-0 transition ${
                    activeImage === img.imageUrl ? 'border-neutral-900' : 'border-neutral-200'
                  }`}
                >
                  <img src={resolveImageUrl(img.imageUrl)} alt={img.altText || product.name} className="w-full h-full object-cover" />
                </button>
              ))}
            </div>
          )}
        </div>

        {/* Right: Info & Variant Selector */}
        <div className="lg:col-span-5 space-y-6">
          <div>
            <div className="flex items-center justify-between text-xs text-neutral-500">
              <span className="font-semibold uppercase tracking-wider text-neutral-800">{product.brand || 'SOLECRAFT'}</span>
              {selectedVariant && <span className="font-mono">{selectedVariant.sku}</span>}
            </div>
            <h1 className="mt-2 text-3xl font-bold text-neutral-900 tracking-tight">{product.name}</h1>

            <div className="mt-2 flex items-center gap-2 text-xs text-neutral-600">
              <div className="flex items-center gap-0.5 text-amber-500">
                <Star className="h-4 w-4 fill-current" />
                <span className="font-semibold text-neutral-900 ml-1">{reviewsData?.averageRating || 0}</span>
              </div>
              <span>·</span>
              <span>{reviewsData?.ratingCount || 0} verified reviews</span>
            </div>

            <p className="mt-4 text-3xl font-bold text-neutral-900">{formatCurrency(displayPrice)}</p>
            {product.shortDescription && (
              <p className="mt-2 text-sm text-neutral-600">{product.shortDescription}</p>
            )}
          </div>

          {/* Color Selector */}
          <div>
            <p className="text-xs font-medium text-neutral-700 mb-2">
              Color: <span className="font-semibold text-neutral-900">{selectedColor}</span>
            </p>
            <div className="flex flex-wrap gap-2">
              {colors.map((col) => (
                <button
                  key={col}
                  type="button"
                  onClick={() => {
                    setSelectedColor(col);
                    const matching = activeVariants.find((v) => v.color === col);
                    if (matching) setSelectedSize(matching.size);
                  }}
                  className={`px-4 py-2 rounded-xl border text-xs font-medium transition ${
                    selectedColor === col
                      ? 'border-neutral-900 bg-neutral-900 text-white'
                      : 'border-neutral-200 bg-white text-neutral-800 hover:border-neutral-400'
                  }`}
                >
                  {col}
                </button>
              ))}
            </div>
          </div>

          {/* Size Selector */}
          <div>
            <div className="flex items-center justify-between mb-2">
              <p className="text-xs font-medium text-neutral-700">
                Size: <span className="font-semibold text-neutral-900">{selectedSize}</span>
              </p>
              <span className={`text-xs font-medium ${availableStock > 0 ? 'text-emerald-700' : 'text-red-600'}`}>
                {availableStock > 0 ? `${availableStock} pairs in stock` : 'Out of stock'}
              </span>
            </div>
            <div className="grid grid-cols-4 sm:grid-cols-5 gap-2">
              {sizesForColor.map((v) => {
                const disabled = (v.stockQuantity ?? 0) <= 0;
                const active = selectedSize === v.size;
                return (
                  <button
                    key={v.id}
                    type="button"
                    disabled={disabled}
                    onClick={() => setSelectedSize(v.size)}
                    className={`h-11 rounded-xl border text-xs font-semibold transition ${
                      active
                        ? 'bg-neutral-900 text-white border-neutral-900'
                        : disabled
                          ? 'bg-neutral-100 text-neutral-400 border-neutral-200 line-through cursor-not-allowed'
                          : 'bg-white text-neutral-900 border-neutral-200 hover:border-neutral-900'
                    }`}
                  >
                    {v.size}
                  </button>
                );
              })}
            </div>
          </div>

          {/* Quantity + CTA */}
          <div className="flex items-center gap-3 pt-2">
            <div className="flex items-center border border-neutral-200 rounded-full bg-white h-12 px-2">
              <button
                type="button"
                onClick={() => setQuantity((q) => Math.max(1, q - 1))}
                className="w-8 h-8 rounded-full hover:bg-neutral-100 font-bold"
              >
                -
              </button>
              <span className="w-8 text-center text-sm font-semibold">{quantity}</span>
              <button
                type="button"
                onClick={() => setQuantity((q) => Math.min(Math.max(1, availableStock), q + 1))}
                className="w-8 h-8 rounded-full hover:bg-neutral-100 font-bold"
              >
                +
              </button>
            </div>

            <button
              type="button"
              disabled={!selectedVariant || availableStock <= 0}
              onClick={handleAddToCart}
              className="flex-1 h-12 rounded-full bg-neutral-900 text-white text-sm font-semibold inline-flex items-center justify-center gap-2 hover:bg-[#8B6B4D] transition disabled:opacity-40 disabled:cursor-not-allowed"
            >
              <ShoppingBag className="h-4 w-4" />
              Add to Cart
            </button>

            <button
              type="button"
              onClick={handleToggleWishlist}
              className={`h-12 w-12 rounded-full border flex items-center justify-center transition ${
                inWishlist
                  ? 'bg-neutral-900 text-white border-neutral-900'
                  : 'bg-white text-neutral-800 border-neutral-200 hover:border-neutral-900'
              }`}
              aria-label="Wishlist"
            >
              <Heart className={`h-5 w-5 ${inWishlist ? 'fill-current' : ''}`} />
            </button>
          </div>

          <div className="rounded-2xl bg-white border border-neutral-200 p-4 flex items-center gap-3 text-xs text-neutral-600">
            <Truck className="h-4 w-4 text-neutral-900 shrink-0" />
            Free delivery on orders over ₹2,999 · Estimated dispatch within 24 hours
          </div>

          {product.description && (
            <div className="pt-2 border-t border-neutral-200">
              <h2 className="text-xs font-semibold uppercase tracking-wider text-neutral-500 mb-2">
                Craftsmanship & Details
              </h2>
              <p className="text-sm text-neutral-700 leading-relaxed">{product.description}</p>
            </div>
          )}
        </div>
      </div>

      {/* Verified Customer Reviews */}
      <section className="pt-8 border-t border-neutral-200 space-y-6">
        <div className="flex flex-wrap items-center justify-between gap-4">
          <div>
            <h2 className="font-serif text-2xl font-semibold text-neutral-900">Verified Customer Reviews</h2>
            <p className="text-sm text-neutral-500">
              Average {reviewsData?.averageRating || 0} / 5 across {reviewsData?.ratingCount || 0} reviews
            </p>
          </div>
          <Link to="/account/orders" className="text-xs font-semibold text-[#8B6B4D] hover:underline">
            Bought this shoe? Review from My Orders →
          </Link>
        </div>

        {reviewsData?.reviews?.content?.length ? (
          <div className="grid grid-cols-1 md:grid-cols-2 gap-4">
            {reviewsData.reviews.content.map((rev) => (
              <div key={rev.id} className="bg-white rounded-2xl border border-neutral-200 p-5 space-y-2">
                <div className="flex items-center justify-between">
                  <div className="flex items-center gap-1 text-amber-500">
                    {Array.from({ length: rev.rating }).map((_, idx) => (
                      <Star key={idx} className="h-3.5 w-3.5 fill-current" />
                    ))}
                  </div>
                  <span className="text-[11px] font-medium text-emerald-700 bg-emerald-50 px-2 py-0.5 rounded-full">
                    Verified Purchase
                  </span>
                </div>
                {rev.title && <p className="text-sm font-semibold text-neutral-900">{rev.title}</p>}
                <p className="text-xs text-neutral-600 leading-relaxed">{rev.comment}</p>
                <p className="text-[11px] text-neutral-400">
                  {rev.customerName} · {formatDate(rev.createdAt)}
                </p>
              </div>
            ))}
          </div>
        ) : (
          <p className="text-sm text-neutral-500">No reviews yet for this product.</p>
        )}
      </section>
    </div>
  );
}
