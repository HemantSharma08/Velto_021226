import { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { ArrowRight } from 'lucide-react';
import { catalogService } from '../../services/catalogService';
import LoadingSpinner from '../../components/common/LoadingSpinner';
import ErrorAlert from '../../components/common/ErrorAlert';
import { extractApiError } from '../../utils/formatters';

export default function CategoriesPage() {
  const [categories, setCategories] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');

  useEffect(() => {
    catalogService
      .getCategories()
      .then(setCategories)
      .catch((err) => setError(extractApiError(err)))
      .finally(() => setLoading(false));
  }, []);

  if (loading) return <LoadingSpinner label="Loading categories..." />;
  if (error) return <div className="max-w-7xl mx-auto p-6"><ErrorAlert message={error} /></div>;

  return (
    <div className="max-w-7xl mx-auto px-4 sm:px-6 py-10 space-y-6">
      <div>
        <h1 className="font-serif text-3xl font-semibold text-neutral-900">Footwear Categories</h1>
        <p className="text-sm text-neutral-500 mt-1">Select a category to browse tailored SOLECRAFT silhouettes</p>
      </div>

      <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-3 gap-5">
        {categories.map((cat) => (
          <Link
            key={cat.id}
            to={`/categories/${cat.id}`}
            className="group rounded-3xl bg-white border border-neutral-200 p-7 hover:border-neutral-900 hover:shadow-md transition flex flex-col justify-between min-h-[170px]"
          >
            <div>
              <span className="text-[11px] font-semibold uppercase tracking-widest text-[#8B6B4D]">
                Collection
              </span>
              <h2 className="mt-2 text-xl font-bold text-neutral-900 group-hover:underline">{cat.name}</h2>
              <p className="mt-2 text-sm text-neutral-500">{cat.description || 'Crafted footwear essentials.'}</p>
            </div>
            <span className="mt-6 inline-flex items-center gap-1.5 text-xs font-semibold text-neutral-900">
              Shop {cat.name} <ArrowRight className="h-4 w-4 group-hover:translate-x-1 transition-transform" />
            </span>
          </Link>
        ))}
      </div>
    </div>
  );
}
