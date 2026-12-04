import { Link } from 'react-router-dom';
import { Heart, ShoppingBag } from 'lucide-react';
import { formatCurrency, resolveImageUrl } from '../../utils/formatters';

export default function ProductCard({ product, inWishlist = false, onToggleWishlist, onQuickAdd }) {
  const primaryImg =
    product.images?.find((img) => img.primaryImage)?.imageUrl ||
    product.images?.[0]?.imageUrl;

  const firstInStockVariant = product.variants?.find(
    (v) => v.active && (v.stockQuantity ?? 0) > 0
  );
  const inStock = (product.totalStock ?? 0) > 0;

  return (
    <div className="group bg-white rounded-2xl border border-neutral-200/80 p-3.5 transition-all hover:shadow-md hover:border-neutral-300 flex flex-col">
      <div className="relative rounded-xl shoe-pedestal aspect-[4/3] overflow-hidden flex items-center justify-center mb-3">
        <Link to={`/products/${product.id}`} className="w-full h-full flex items-center justify-center">
          <img
            src={resolveImageUrl(primaryImg)}
            alt={product.name}
            className="w-full h-full object-cover transition-transform duration-300 group-hover:scale-105"
          />
        </Link>
        {product.featured && (
          <span className="absolute top-2.5 left-2.5 px-2.5 py-0.5 rounded-full bg-neutral-900 text-white text-[10px] font-semibold tracking-wide uppercase">
            Featured
          </span>
        )}
        {!inStock && (
          <span className="absolute bottom-2.5 left-2.5 px-2.5 py-0.5 rounded-full bg-red-600 text-white text-[10px] font-semibold">
            Out of Stock
          </span>
        )}
        {onToggleWishlist && (
          <button
            type="button"
            onClick={() => onToggleWishlist(product.id)}
            className={`absolute top-2.5 right-2.5 h-8 w-8 rounded-full flex items-center justify-center shadow-xs transition ${
              inWishlist
                ? 'bg-neutral-900 text-white'
                : 'bg-white/90 text-neutral-700 hover:bg-white'
            }`}
            aria-label="Toggle wishlist"
          >
            <Heart className={`h-4 w-4 ${inWishlist ? 'fill-current' : ''}`} />
          </button>
        )}
      </div>

      <div className="flex-1 flex flex-col">
        <div className="flex items-center justify-between text-[11px] text-neutral-500">
          <span>{product.categoryName || 'Footwear'}</span>
          <span>{product.brand || 'Solecraft'}</span>
        </div>
        <Link
          to={`/products/${product.id}`}
          className="mt-1 text-sm font-semibold text-neutral-900 hover:underline line-clamp-1"
        >
          {product.name}
        </Link>
        {product.shortDescription && (
          <p className="mt-0.5 text-xs text-neutral-500 line-clamp-1">{product.shortDescription}</p>
        )}
        <div className="mt-auto pt-3 flex items-center justify-between gap-2">
          <div>
            <p className="text-sm font-bold text-neutral-900">{formatCurrency(product.price)}</p>
            <p className="text-[11px] text-neutral-500">
              {product.variants?.length || 0} variants · {product.totalStock ?? 0} in stock
            </p>
          </div>
          {onQuickAdd && firstInStockVariant && (
            <button
              type="button"
              onClick={() => onQuickAdd(firstInStockVariant.id)}
              className="h-9 px-3 rounded-full bg-neutral-900 text-white text-xs font-medium hover:bg-[#8B6B4D] transition inline-flex items-center gap-1.5"
            >
              <ShoppingBag className="h-3.5 w-3.5" />
              Add
            </button>
          )}
        </div>
      </div>
    </div>
  );
}
