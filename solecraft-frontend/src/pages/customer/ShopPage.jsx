import { useEffect, useState } from 'react';
import { useNavigate, useParams, useSearchParams } from 'react-router-dom';
import { useDispatch, useSelector } from 'react-redux';
import { Search, SlidersHorizontal } from 'lucide-react';
import { catalogService } from '../../services/catalogService';
import { addToCart } from '../../store/cartSlice';
import { addToWishlist, removeFromWishlist } from '../../store/wishlistSlice';
import { useAuth } from '../../hooks/useAuth';
import { useToast } from '../../hooks/useToast';
import ProductCard from '../../components/common/ProductCard';
import LoadingSpinner from '../../components/common/LoadingSpinner';
import ErrorAlert from '../../components/common/ErrorAlert';
import EmptyState from '../../components/common/EmptyState';
import Pagination from '../../components/common/Pagination';
import { extractApiError } from '../../utils/formatters';

export default function ShopPage({ title = 'Shop All Footwear' }) {
  const { categoryId: routeCategoryId } = useParams();
  const [searchParams] = useSearchParams();
  const initialQuery = searchParams.get('q') || '';

  const [productsPage, setProductsPage] = useState(null);
  const [categories, setCategories] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');

  const [filters, setFilters] = useState({
    keyword: initialQuery,
    categoryId: routeCategoryId || '',
    shoeSize: '',
    color: '',
    minPrice: '',
    maxPrice: '',
    inStockOnly: false,
    sort: 'createdAt,desc',
  });
  const [page, setPage] = useState(0);

  const { isAuthenticated, isCustomer } = useAuth();
  const wishlistItems = useSelector((state) => state.wishlist.items);
  const wishlistIds = new Set(wishlistItems.map((i) => i.productId));
  const dispatch = useDispatch();
  const navigate = useNavigate();
  const toast = useToast();

  useEffect(() => {
    setFilters((prev) => ({
      ...prev,
      keyword: searchParams.get('q') || prev.keyword,
      categoryId: routeCategoryId || '',
    }));
    setPage(0);
  }, [routeCategoryId, searchParams]);

  useEffect(() => {
    catalogService.getCategories().then(setCategories).catch(() => {});
  }, []);

  const loadProducts = async () => {
    setLoading(true);
    setError('');
    try {
      const res = await catalogService.getProducts({
        page,
        size: 12,
        sort: filters.sort,
        keyword: filters.keyword.trim() || undefined,
        categoryId: filters.categoryId || undefined,
        shoeSize: filters.shoeSize.trim() || undefined,
        color: filters.color.trim() || undefined,
        minPrice: filters.minPrice || undefined,
        maxPrice: filters.maxPrice || undefined,
        inStockOnly: filters.inStockOnly ? true : undefined,
      });
      setProductsPage(res);
    } catch (err) {
      setError(extractApiError(err));
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    loadProducts();
  }, [page, filters.categoryId, filters.sort, filters.inStockOnly]);

  const handleApplyFilters = (e) => {
    e.preventDefault();
    setPage(0);
    loadProducts();
  };

  const handleReset = () => {
    setFilters({
      keyword: '',
      categoryId: '',
      shoeSize: '',
      color: '',
      minPrice: '',
      maxPrice: '',
      inStockOnly: false,
      sort: 'createdAt,desc',
    });
    setPage(0);
  };

  const handleToggleWishlist = async (productId) => {
    if (!isAuthenticated || !isCustomer) {
      toast.info('Please login as a customer to save items.');
      navigate('/login');
      return;
    }
    const thunk = wishlistIds.has(productId)
      ? removeFromWishlist(productId)
      : addToWishlist(productId);
    const res = await dispatch(thunk);
    if (res.meta.requestStatus === 'fulfilled') {
      toast.success(wishlistIds.has(productId) ? 'Removed from wishlist' : 'Saved to wishlist');
    }
  };

  const handleQuickAdd = async (variantId) => {
    if (!isAuthenticated || !isCustomer) {
      toast.info('Please login as a customer to add to cart.');
      navigate('/login');
      return;
    }
    const res = await dispatch(addToCart({ variantId, quantity: 1 }));
    if (addToCart.fulfilled.match(res)) {
      toast.success('Added to cart');
    } else {
      toast.error(res.payload || 'Could not add item');
    }
  };

  const items = productsPage?.content || [];

  return (
    <div className="max-w-7xl mx-auto px-4 sm:px-6 py-8 space-y-6">
      <div className="flex flex-wrap items-end justify-between gap-4">
        <div>
          <h1 className="font-serif text-3xl font-semibold text-neutral-900">{title}</h1>
          <p className="text-sm text-neutral-500 mt-1">
            {productsPage ? `${productsPage.totalElements} shoes available` : 'Browse our complete footwear catalog'}
          </p>
        </div>

        <select
          value={filters.sort}
          onChange={(e) => {
            setFilters({ ...filters, sort: e.target.value });
            setPage(0);
          }}
          className="h-10 px-4 rounded-full bg-white border border-neutral-200 text-xs font-medium outline-none"
        >
          <option value="createdAt,desc">Newest Arrivals</option>
          <option value="price,asc">Price: Low to High</option>
          <option value="price,desc">Price: High to Low</option>
          <option value="name,asc">Name: A to Z</option>
        </select>
      </div>

      {/* Category Pills */}
      <div className="flex items-center gap-2 overflow-x-auto pb-1">
        <button
          type="button"
          onClick={() => {
            setFilters({ ...filters, categoryId: '' });
            setPage(0);
          }}
          className={`px-4 py-1.5 rounded-full text-xs font-medium whitespace-nowrap ${
            !filters.categoryId ? 'bg-neutral-900 text-white' : 'bg-white border border-neutral-200 text-neutral-700'
          }`}
        >
          All Categories
        </button>
        {categories.map((cat) => (
          <button
            key={cat.id}
            type="button"
            onClick={() => {
              setFilters({ ...filters, categoryId: String(cat.id) });
              setPage(0);
            }}
            className={`px-4 py-1.5 rounded-full text-xs font-medium whitespace-nowrap ${
              String(filters.categoryId) === String(cat.id)
                ? 'bg-neutral-900 text-white'
                : 'bg-white border border-neutral-200 text-neutral-700'
            }`}
          >
            {cat.name}
          </button>
        ))}
      </div>

      {/* Filter Bar */}
      <form onSubmit={handleApplyFilters} className="bg-white rounded-2xl border border-neutral-200 p-4 grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-6 gap-3 items-end">
        <div className="lg:col-span-2">
          <label className="text-[11px] font-medium text-neutral-500">Keyword / Brand</label>
          <div className="relative mt-1">
            <Search className="h-3.5 w-3.5 text-neutral-400 absolute left-3 top-1/2 -translate-y-1/2" />
            <input
              type="text"
              value={filters.keyword}
              onChange={(e) => setFilters({ ...filters, keyword: e.target.value })}
              placeholder="Runner, Sneaker..."
              className="w-full h-9 pl-8 pr-3 rounded-xl border border-neutral-200 text-xs"
            />
          </div>
        </div>
        <div>
          <label className="text-[11px] font-medium text-neutral-500">Shoe Size</label>
          <input
            type="text"
            value={filters.shoeSize}
            onChange={(e) => setFilters({ ...filters, shoeSize: e.target.value })}
            placeholder="e.g. 9, 10"
            className="mt-1 w-full h-9 px-3 rounded-xl border border-neutral-200 text-xs"
          />
        </div>
        <div>
          <label className="text-[11px] font-medium text-neutral-500">Color</label>
          <input
            type="text"
            value={filters.color}
            onChange={(e) => setFilters({ ...filters, color: e.target.value })}
            placeholder="Black, White..."
            className="mt-1 w-full h-9 px-3 rounded-xl border border-neutral-200 text-xs"
          />
        </div>
        <div className="grid grid-cols-2 gap-1.5">
          <div>
            <label className="text-[11px] font-medium text-neutral-500">Min ₹</label>
            <input
              type="number"
              value={filters.minPrice}
              onChange={(e) => setFilters({ ...filters, minPrice: e.target.value })}
              className="mt-1 w-full h-9 px-2 rounded-xl border border-neutral-200 text-xs"
            />
          </div>
          <div>
            <label className="text-[11px] font-medium text-neutral-500">Max ₹</label>
            <input
              type="number"
              value={filters.maxPrice}
              onChange={(e) => setFilters({ ...filters, maxPrice: e.target.value })}
              className="mt-1 w-full h-9 px-2 rounded-xl border border-neutral-200 text-xs"
            />
          </div>
        </div>
        <div className="flex gap-2">
          <button
            type="submit"
            className="flex-1 h-9 rounded-full bg-neutral-900 text-white text-xs font-semibold inline-flex items-center justify-center gap-1 hover:bg-[#8B6B4D]"
          >
            <SlidersHorizontal className="h-3.5 w-3.5" />
            Filter
          </button>
          <button
            type="button"
            onClick={handleReset}
            className="px-3 h-9 rounded-full border border-neutral-200 text-xs font-medium"
          >
            Reset
          </button>
        </div>
      </form>

      {error && <ErrorAlert message={error} onRetry={loadProducts} />}

      {loading ? (
        <LoadingSpinner label="Finding shoes..." />
      ) : items.length === 0 ? (
        <EmptyState
          title="No matching shoes found"
          description="Try adjusting your size, color, or price filters."
          action={
            <button onClick={handleReset} className="px-5 py-2 rounded-full bg-neutral-900 text-white text-xs font-semibold">
              Clear All Filters
            </button>
          }
        />
      ) : (
        <>
          <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-5">
            {items.map((product) => (
              <ProductCard
                key={product.id}
                product={product}
                inWishlist={wishlistIds.has(product.id)}
                onToggleWishlist={handleToggleWishlist}
                onQuickAdd={handleQuickAdd}
              />
            ))}
          </div>
          {productsPage && (
            <Pagination
              page={productsPage.page}
              totalPages={productsPage.totalPages}
              totalElements={productsPage.totalElements}
              size={productsPage.size}
              onPageChange={setPage}
            />
          )}
        </>
      )}
    </div>
  );
}
