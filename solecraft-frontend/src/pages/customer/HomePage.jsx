import { useEffect, useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { useDispatch, useSelector } from 'react-redux';
import { ArrowRight, ShieldCheck, Sparkles, Truck } from 'lucide-react';
import { catalogService } from '../../services/catalogService';
import { addToCart } from '../../store/cartSlice';
import { addToWishlist, removeFromWishlist } from '../../store/wishlistSlice';
import { useAuth } from '../../hooks/useAuth';
import { useToast } from '../../hooks/useToast';
import ProductCard from '../../components/common/ProductCard';
import LoadingSpinner from '../../components/common/LoadingSpinner';
import { extractApiError } from '../../utils/formatters';

export default function HomePage() {
  const [featured, setFeatured] = useState([]);
  const [newest, setNewest] = useState([]);
  const [categories, setCategories] = useState([]);
  const [loading, setLoading] = useState(true);

  const { isAuthenticated, isCustomer } = useAuth();
  const wishlistItems = useSelector((state) => state.wishlist.items);
  const dispatch = useDispatch();
  const navigate = useNavigate();
  const toast = useToast();

  useEffect(() => {
    async function loadHome() {
      setLoading(true);
      try {
        const [featRes, latestRes, catRes] = await Promise.all([
          catalogService.getFeaturedProducts(6),
          catalogService.getProducts({ page: 0, size: 8, sort: 'createdAt,desc' }),
          catalogService.getCategories(),
        ]);
        setFeatured(featRes || []);
        setNewest(latestRes?.content || []);
        setCategories(catRes || []);
      } catch (err) {
        toast.error(extractApiError(err));
      } finally {
        setLoading(false);
      }
    }
    loadHome();
  }, []);

  const wishlistIds = new Set(wishlistItems.map((i) => i.productId));

  const handleToggleWishlist = async (productId) => {
    if (!isAuthenticated || !isCustomer) {
      toast.info('Please sign in with a customer account to save favorites.');
      navigate('/login');
      return;
    }
    const thunk = wishlistIds.has(productId)
      ? removeFromWishlist(productId)
      : addToWishlist(productId);
    const res = await dispatch(thunk);
    if (res.meta.requestStatus === 'fulfilled') {
      toast.success(wishlistIds.has(productId) ? 'Removed from wishlist' : 'Saved to wishlist');
    } else {
      toast.error(res.payload || 'Could not update wishlist');
    }
  };

  const handleQuickAdd = async (variantId) => {
    if (!isAuthenticated || !isCustomer) {
      toast.info('Sign in as a customer to add shoes to your cart.');
      navigate('/login');
      return;
    }
    const res = await dispatch(addToCart({ variantId, quantity: 1 }));
    if (addToCart.fulfilled.match(res)) {
      toast.success('Added to your cart!');
    } else {
      toast.error(res.payload || 'Unable to add item');
    }
  };

  return (
    <div className="space-y-16">
      {/* Hero Section (inspired by uploaded storefront layout) */}
      <section className="max-w-7xl mx-auto px-4 sm:px-6 pt-6">
        <div className="relative overflow-hidden rounded-3xl bg-gradient-to-br from-[#2B2118] via-[#4A3828] to-[#8B6B4D] text-white p-8 sm:p-14 grid grid-cols-1 lg:grid-cols-2 gap-8 items-center">
          <div className="space-y-5 z-10">
            <span className="inline-flex items-center gap-1.5 px-3 py-1 rounded-full bg-white/15 text-xs font-medium tracking-wide">
              <Sparkles className="h-3.5 w-3.5" />
              SOLECRAFT SIGNATURE COLLECTION
            </span>
            <h1 className="font-serif text-4xl sm:text-5xl lg:text-6xl font-semibold leading-[1.08] tracking-tight">
              Sneakers That Defy Your Everyday Look
            </h1>
            <p className="text-sm sm:text-base text-neutral-200 max-w-lg leading-relaxed">
              Precision-crafted silhouettes combining responsive cushioning, breathable uppers, and timeless street heritage.
            </p>
            <div className="flex flex-wrap gap-3 pt-2">
              <Link
                to="/shop"
                className="px-6 py-3 rounded-full bg-white text-neutral-900 text-sm font-semibold hover:bg-neutral-100 transition inline-flex items-center gap-2"
              >
                Shop Now
                <ArrowRight className="h-4 w-4" />
              </Link>
              <Link
                to="/categories"
                className="px-6 py-3 rounded-full border border-white/30 text-white text-sm font-medium hover:bg-white/10 transition"
              >
                Browse Collections
              </Link>
            </div>
          </div>

          <div className="relative flex items-center justify-center">
            <img
              src="https://images.unsplash.com/photo-1600185365926-3a2ce3cdb9eb?auto=format&fit=crop&w=900&q=80"
              alt="Solecraft Hero Sneaker"
              className="w-full max-w-md rounded-2xl shadow-2xl object-cover aspect-[4/3] rotate-[-3deg] hover:rotate-0 transition-transform duration-500"
            />
          </div>
        </div>
      </section>

      {/* Value Props */}
      <section className="max-w-7xl mx-auto px-4 sm:px-6 grid grid-cols-1 md:grid-cols-3 gap-4">
        <div className="rounded-2xl bg-white border border-neutral-200 p-5 flex items-center gap-4">
          <div className="h-11 w-11 rounded-xl bg-neutral-100 flex items-center justify-center shrink-0">
            <Truck className="h-5 w-5 text-neutral-900" />
          </div>
          <div>
            <p className="text-sm font-semibold text-neutral-900">Free Express Delivery</p>
            <p className="text-xs text-neutral-500">Complimentary shipping on orders over ₹2,999</p>
          </div>
        </div>
        <div className="rounded-2xl bg-white border border-neutral-200 p-5 flex items-center gap-4">
          <div className="h-11 w-11 rounded-xl bg-neutral-100 flex items-center justify-center shrink-0">
            <ShieldCheck className="h-5 w-5 text-neutral-900" />
          </div>
          <div>
            <p className="text-sm font-semibold text-neutral-900">Authentic Solecraft Quality</p>
            <p className="text-xs text-neutral-500">Hand-inspected stitching, foam, and outsoles</p>
          </div>
        </div>
        <div className="rounded-2xl bg-white border border-neutral-200 p-5 flex items-center gap-4">
          <div className="h-11 w-11 rounded-xl bg-neutral-100 flex items-center justify-center shrink-0">
            <Sparkles className="h-5 w-5 text-neutral-900" />
          </div>
          <div>
            <p className="text-sm font-semibold text-neutral-900">7-Day Easy Returns</p>
            <p className="text-xs text-neutral-500">Hassle-free size exchanges and return requests</p>
          </div>
        </div>
      </section>

      {/* Shop by Category */}
      {categories.length > 0 && (
        <section className="max-w-7xl mx-auto px-4 sm:px-6 space-y-5">
          <div className="flex items-end justify-between">
            <div>
              <h2 className="font-serif text-2xl sm:text-3xl font-semibold text-neutral-900">Shop by Collection</h2>
              <p className="text-sm text-neutral-500 mt-1">Explore footwear built for every terrain and occasion</p>
            </div>
            <Link to="/categories" className="text-xs font-semibold text-neutral-900 hover:underline">
              All Categories →
            </Link>
          </div>
          <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-4">
            {categories.slice(0, 4).map((cat) => (
              <Link
                key={cat.id}
                to={`/categories/${cat.id}`}
                className="group rounded-2xl bg-white border border-neutral-200 p-6 hover:border-neutral-900 transition flex flex-col justify-between min-h-[140px]"
              >
                <div>
                  <span className="text-[11px] font-semibold uppercase tracking-wider text-[#8B6B4D]">Collection</span>
                  <h3 className="mt-1 text-lg font-bold text-neutral-900 group-hover:underline">{cat.name}</h3>
                  <p className="mt-1 text-xs text-neutral-500 line-clamp-2">{cat.description || 'Curated Solecraft pairs'}</p>
                </div>
                <span className="mt-4 inline-flex items-center gap-1 text-xs font-semibold text-neutral-900">
                  Explore <ArrowRight className="h-3.5 w-3.5 group-hover:translate-x-1 transition-transform" />
                </span>
              </Link>
            ))}
          </div>
        </section>
      )}

      {/* Featured & Newly Dropped */}
      <section className="max-w-7xl mx-auto px-4 sm:px-6 space-y-6">
        <div className="flex items-end justify-between">
          <div>
            <h2 className="font-serif text-2xl sm:text-3xl font-semibold text-neutral-900">
              {featured.length > 0 ? 'Featured Drops' : 'Latest Sneakers'}
            </h2>
            <p className="text-sm text-neutral-500 mt-1">Authentic kicks crafted for style and all-day comfort</p>
          </div>
          <Link to="/shop" className="px-4 py-2 rounded-full border border-neutral-300 text-xs font-semibold hover:bg-neutral-900 hover:text-white transition">
            View All Shoes
          </Link>
        </div>

        {loading ? (
          <LoadingSpinner label="Loading storefront catalog..." />
        ) : (
          <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-5">
            {(featured.length > 0 ? featured : newest).map((product) => (
              <ProductCard
                key={product.id}
                product={product}
                inWishlist={wishlistIds.has(product.id)}
                onToggleWishlist={handleToggleWishlist}
                onQuickAdd={handleQuickAdd}
              />
            ))}
          </div>
        )}
      </section>
    </div>
  );
}
