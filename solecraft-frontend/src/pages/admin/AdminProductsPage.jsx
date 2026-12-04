import { useEffect, useState } from 'react';
import { Plus, Search, Trash2, Upload, Star, X } from 'lucide-react';
import { adminService } from '../../services/adminService';
import { managerService } from '../../services/managerService';
import { catalogService } from '../../services/catalogService';
import { useAuth } from '../../hooks/useAuth';
import { useToast } from '../../hooks/useToast';
import LoadingSpinner from '../../components/common/LoadingSpinner';
import ErrorAlert from '../../components/common/ErrorAlert';
import Pagination from '../../components/common/Pagination';
import StatusBadge from '../../components/common/StatusBadge';
import EmptyState from '../../components/common/EmptyState';
import { extractApiError, formatCurrency, resolveImageUrl } from '../../utils/formatters';

export default function AdminProductsPage({ mode = 'admin' }) {
  const { isAdmin, roles } = useAuth();
  const canEdit = isAdmin || (mode === 'manager' && roles.includes('MANAGER'));
  const toast = useToast();

  const [productsPage, setProductsPage] = useState(null);
  const [categories, setCategories] = useState([]);
  const [selectedCategory, setSelectedCategory] = useState('');
  const [keyword, setKeyword] = useState('');
  const [statusFilter, setStatusFilter] = useState('');
  const [page, setPage] = useState(0);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');

  // Right-hand edit drawer (matching uploaded UI design)
  const [selectedProduct, setSelectedProduct] = useState(null);
  const [drawerTab, setDrawerTab] = useState('descriptions');
  const [editForm, setEditForm] = useState(null);
  const [savingEdit, setSavingEdit] = useState(false);

  // Add New Product modal
  const [showCreateModal, setShowCreateModal] = useState(false);
  const [createForm, setCreateForm] = useState({
    name: '',
    slug: '',
    shortDescription: '',
    description: '',
    price: '',
    brand: 'Solecraft',
    categoryId: '',
    featured: false,
    sku: '',
    size: '9',
    color: 'Black',
    stockQuantity: 10,
    imageUrl: '',
  });

  // Add Variant / Image inline forms in drawer
  const [newVariant, setNewVariant] = useState({ sku: '', size: '', color: '', price: '', stockQuantity: 5 });
  const [newImageUrl, setNewImageUrl] = useState('');

  const loadData = async () => {
    setLoading(true);
    setError('');
    try {
      const params = {
        page,
        size: 8,
        keyword: keyword.trim() || undefined,
        categoryId: selectedCategory || undefined,
        status: mode === 'admin' && statusFilter ? statusFilter : undefined,
      };
      const [prodRes, catRes] = await Promise.all([
        mode === 'admin' ? adminService.getProducts(params) : managerService.getProducts(params),
        mode === 'admin' ? adminService.getCategories() : catalogService.getCategories(),
      ]);
      setProductsPage(prodRes);
      setCategories(catRes);

      if (prodRes.content?.length > 0) {
        const refreshedSelected = selectedProduct
          ? prodRes.content.find((p) => p.id === selectedProduct.id) || prodRes.content[0]
          : prodRes.content[0];
        selectProductForDrawer(refreshedSelected);
      } else {
        setSelectedProduct(null);
        setEditForm(null);
      }
    } catch (err) {
      setError(extractApiError(err));
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    loadData();
  }, [page, selectedCategory, statusFilter, mode]);

  const selectProductForDrawer = (product) => {
    setSelectedProduct(product);
    setEditForm({
      name: product.name || '',
      slug: product.slug || '',
      shortDescription: product.shortDescription || '',
      description: product.description || '',
      price: product.price ?? '',
      brand: product.brand || '',
      categoryId: product.categoryId || '',
      featured: Boolean(product.featured),
      status: product.status || 'ACTIVE',
    });
  };

  const handleSearchSubmit = (e) => {
    e.preventDefault();
    setPage(0);
    loadData();
  };

  const handleUpdateProduct = async (e) => {
    e.preventDefault();
    if (!selectedProduct || !editForm) return;
    setSavingEdit(true);
    try {
      const payload = {
        ...editForm,
        price: Number(editForm.price),
        categoryId: Number(editForm.categoryId),
        variants: (selectedProduct.variants || []).map((v) => ({
          id: v.id,
          sku: v.sku,
          size: v.size,
          color: v.color,
          price: v.price,
          stockQuantity: v.stockQuantity,
          active: v.active,
        })),
        images: (selectedProduct.images || []).map((img) => ({
          imageUrl: img.imageUrl,
          altText: img.altText,
          primaryImage: img.primaryImage,
          displayOrder: img.displayOrder,
        })),
      };
      const updated =
        mode === 'admin'
          ? await adminService.updateProduct(selectedProduct.id, payload)
          : await managerService.updateProduct(selectedProduct.id, payload);
      toast.success('Product updated');
      selectProductForDrawer(updated);
      loadData();
    } catch (err) {
      toast.error(extractApiError(err));
    } finally {
      setSavingEdit(false);
    }
  };

  const handleStatusChange = async (newStatus) => {
    if (!selectedProduct) return;
    try {
      const updated =
        mode === 'admin'
          ? await adminService.updateProductStatus(selectedProduct.id, newStatus)
          : await managerService.updateProductStatus(selectedProduct.id, newStatus);
      toast.success(`Status changed to ${newStatus}`);
      selectProductForDrawer(updated);
      loadData();
    } catch (err) {
      toast.error(extractApiError(err));
    }
  };

  const handleCreateProduct = async (e) => {
    e.preventDefault();
    try {
      const slug =
        createForm.slug.trim() ||
        createForm.name
          .trim()
          .toLowerCase()
          .replace(/[^a-z0-9]+/g, '-')
          .replace(/(^-|-$)/g, '');
      const payload = {
        name: createForm.name.trim(),
        slug,
        shortDescription: createForm.shortDescription.trim(),
        description: createForm.description.trim(),
        price: Number(createForm.price),
        brand: createForm.brand.trim(),
        categoryId: Number(createForm.categoryId),
        featured: createForm.featured,
        variants: [
          {
            sku: createForm.sku.trim(),
            size: createForm.size.trim(),
            color: createForm.color.trim(),
            stockQuantity: Number(createForm.stockQuantity || 0),
          },
        ],
        images: createForm.imageUrl.trim()
          ? [{ imageUrl: createForm.imageUrl.trim(), altText: createForm.name.trim(), primaryImage: true, displayOrder: 1 }]
          : [],
      };
      const created = await adminService.createProduct(payload);
      toast.success('Product created!');
      setShowCreateModal(false);
      setCreateForm({
        name: '',
        slug: '',
        shortDescription: '',
        description: '',
        price: '',
        brand: 'Solecraft',
        categoryId: categories[0]?.id || '',
        featured: false,
        sku: '',
        size: '9',
        color: 'Black',
        stockQuantity: 10,
        imageUrl: '',
      });
      selectProductForDrawer(created);
      loadData();
    } catch (err) {
      toast.error(extractApiError(err));
    }
  };

  const handleAddVariant = async (e) => {
    e.preventDefault();
    if (!selectedProduct) return;
    try {
      await adminService.addVariant(selectedProduct.id, {
        sku: newVariant.sku.trim(),
        size: newVariant.size.trim(),
        color: newVariant.color.trim(),
        price: newVariant.price ? Number(newVariant.price) : null,
        stockQuantity: Number(newVariant.stockQuantity || 0),
      });
      toast.success('Variant added');
      setNewVariant({ sku: '', size: '', color: '', price: '', stockQuantity: 5 });
      const fresh = await adminService.getProductById(selectedProduct.id);
      selectProductForDrawer(fresh);
      loadData();
    } catch (err) {
      toast.error(extractApiError(err));
    }
  };

  const handleAddImageUrl = async (e) => {
    e.preventDefault();
    if (!selectedProduct || !newImageUrl.trim()) return;
    try {
      await adminService.addImageUrl(selectedProduct.id, {
        imageUrl: newImageUrl.trim(),
        altText: selectedProduct.name,
        primaryImage: !selectedProduct.images?.length,
      });
      toast.success('Image added');
      setNewImageUrl('');
      const fresh = await adminService.getProductById(selectedProduct.id);
      selectProductForDrawer(fresh);
      loadData();
    } catch (err) {
      toast.error(extractApiError(err));
    }
  };

  const handleFileUpload = async (e) => {
    const file = e.target.files?.[0];
    if (!file || !selectedProduct) return;
    const formData = new FormData();
    formData.append('file', file);
    formData.append('altText', selectedProduct.name);
    formData.append('primaryImage', String(!selectedProduct.images?.length));
    try {
      await adminService.uploadImageFile(selectedProduct.id, formData);
      toast.success('Image uploaded');
      const fresh = await adminService.getProductById(selectedProduct.id);
      selectProductForDrawer(fresh);
      loadData();
    } catch (err) {
      toast.error(extractApiError(err));
    }
  };

  const handleSetPrimary = async (imageId) => {
    try {
      await adminService.setPrimaryImage(selectedProduct.id, imageId);
      toast.success('Primary image updated');
      const fresh = await adminService.getProductById(selectedProduct.id);
      selectProductForDrawer(fresh);
    } catch (err) {
      toast.error(extractApiError(err));
    }
  };

  const handleDeleteImage = async (imageId) => {
    try {
      await adminService.deleteImage(selectedProduct.id, imageId);
      toast.success('Image removed');
      const fresh = await adminService.getProductById(selectedProduct.id);
      selectProductForDrawer(fresh);
    } catch (err) {
      toast.error(extractApiError(err));
    }
  };

  const products = productsPage?.content || [];

  return (
    <div className="space-y-5">
      {/* Header & Search */}
      <div className="flex flex-wrap items-center justify-between gap-4">
        <div>
          <h1 className="text-2xl font-bold text-neutral-900">Products</h1>
          <p className="text-sm text-neutral-500">Manage footwear catalog, variants, pricing, and media</p>
        </div>

        <div className="flex flex-wrap items-center gap-3">
          <form onSubmit={handleSearchSubmit} className="relative">
            <Search className="h-4 w-4 text-neutral-400 absolute left-3.5 top-1/2 -translate-y-1/2" />
            <input
              type="search"
              value={keyword}
              onChange={(e) => setKeyword(e.target.value)}
              placeholder="Search product..."
              className="h-10 pl-10 pr-4 rounded-full bg-white border border-neutral-200 text-sm outline-none focus:border-neutral-900"
            />
          </form>

          {mode === 'admin' && (
            <button
              type="button"
              onClick={() => {
                setCreateForm((prev) => ({ ...prev, categoryId: categories[0]?.id || '' }));
                setShowCreateModal(true);
              }}
              className="h-10 px-4 rounded-full bg-neutral-900 text-white text-xs font-semibold inline-flex items-center gap-1.5 hover:bg-[#8B6B4D]"
            >
              <Plus className="h-4 w-4" />
              Add New Product
            </button>
          )}
        </div>
      </div>

      {/* Category Pill Tabs */}
      <div className="flex flex-wrap items-center justify-between gap-3">
        <div className="flex items-center gap-2 overflow-x-auto pb-1">
          <button
            type="button"
            onClick={() => {
              setSelectedCategory('');
              setPage(0);
            }}
            className={`px-4 py-1.5 rounded-full text-xs font-medium whitespace-nowrap transition ${
              selectedCategory === ''
                ? 'bg-neutral-900 text-white'
                : 'bg-white border border-neutral-200 text-neutral-700 hover:bg-neutral-100'
            }`}
          >
            All products
          </button>
          {categories.map((cat) => (
            <button
              key={cat.id}
              type="button"
              onClick={() => {
                setSelectedCategory(String(cat.id));
                setPage(0);
              }}
              className={`px-4 py-1.5 rounded-full text-xs font-medium whitespace-nowrap transition ${
                selectedCategory === String(cat.id)
                  ? 'bg-neutral-900 text-white'
                  : 'bg-white border border-neutral-200 text-neutral-700 hover:bg-neutral-100'
              }`}
            >
              {cat.name}
            </button>
          ))}
        </div>

        {mode === 'admin' && (
          <select
            value={statusFilter}
            onChange={(e) => {
              setStatusFilter(e.target.value);
              setPage(0);
            }}
            className="h-9 px-3 rounded-full bg-white border border-neutral-200 text-xs font-medium outline-none"
          >
            <option value="">All Statuses</option>
            <option value="ACTIVE">ACTIVE</option>
            <option value="DRAFT">DRAFT</option>
            <option value="INACTIVE">INACTIVE</option>
          </select>
        )}
      </div>

      {error && <ErrorAlert message={error} onRetry={loadData} />}

      {loading ? (
        <LoadingSpinner label="Loading products..." />
      ) : (
        <div className="grid grid-cols-1 xl:grid-cols-12 gap-5 items-start">
          {/* Left: Product Cards Grid */}
          <div className={selectedProduct ? 'xl:col-span-8' : 'xl:col-span-12'}>
            {products.length === 0 ? (
              <EmptyState title="No products found" description="Try clearing filters or create a new shoe product." />
            ) : (
              <>
                <div className="grid grid-cols-1 sm:grid-cols-2 md:grid-cols-3 gap-4">
                  {products.map((product) => {
                    const img =
                      product.images?.find((i) => i.primaryImage)?.imageUrl ||
                      product.images?.[0]?.imageUrl;
                    const isSelected = selectedProduct?.id === product.id;

                    return (
                      <button
                        key={product.id}
                        type="button"
                        onClick={() => selectProductForDrawer(product)}
                        className={`text-left bg-white rounded-2xl p-3.5 border transition ${
                          isSelected
                            ? 'border-neutral-900 ring-2 ring-neutral-900/10 shadow-sm'
                            : 'border-neutral-200 hover:border-neutral-300'
                        }`}
                      >
                        <div className="rounded-xl shoe-pedestal aspect-[4/3] overflow-hidden mb-3">
                          <img
                            src={resolveImageUrl(img)}
                            alt={product.name}
                            className="w-full h-full object-cover"
                          />
                        </div>
                        <div className="flex items-start justify-between gap-2">
                          <p className="text-sm font-semibold text-neutral-900 line-clamp-1">{product.name}</p>
                          <StatusBadge status={product.status} />
                        </div>
                        <p className="mt-1 text-sm font-bold text-neutral-900">{formatCurrency(product.price)}</p>
                        <p className="mt-1 text-xs text-neutral-500">
                          Stock <span className="font-semibold text-neutral-800">{product.totalStock}</span> ·{' '}
                          {product.variants?.length || 0} variants
                        </p>
                      </button>
                    );
                  })}
                </div>
                <Pagination
                  page={productsPage.page}
                  totalPages={productsPage.totalPages}
                  totalElements={productsPage.totalElements}
                  size={productsPage.size}
                  onPageChange={setPage}
                />
              </>
            )}
          </div>

          {/* Right: Edit Product Drawer (matching uploaded UI screenshot) */}
          {selectedProduct && editForm && (
            <div className="xl:col-span-4 bg-white rounded-2xl border border-neutral-200 p-5 sticky top-20 space-y-4">
              <div className="flex items-center justify-between">
                <h2 className="text-base font-bold text-neutral-900">Edit Product</h2>
                <StatusBadge status={selectedProduct.status} />
              </div>

              {/* Drawer Tabs */}
              <div className="flex gap-1 p-1 rounded-xl bg-neutral-100 text-xs font-medium">
                {[
                  { id: 'descriptions', label: 'Descriptions' },
                  { id: 'variants', label: `Variants (${selectedProduct.variants?.length || 0})` },
                  { id: 'images', label: `Images (${selectedProduct.images?.length || 0})` },
                ].map((t) => (
                  <button
                    key={t.id}
                    type="button"
                    onClick={() => setDrawerTab(t.id)}
                    className={`flex-1 py-1.5 rounded-lg transition ${
                      drawerTab === t.id ? 'bg-white text-neutral-900 shadow-xs' : 'text-neutral-600'
                    }`}
                  >
                    {t.label}
                  </button>
                ))}
              </div>

              {drawerTab === 'descriptions' && (
                <form onSubmit={handleUpdateProduct} className="space-y-3">
                  <div className="rounded-xl shoe-pedestal h-36 overflow-hidden">
                    <img
                      src={resolveImageUrl(
                        selectedProduct.images?.find((i) => i.primaryImage)?.imageUrl ||
                          selectedProduct.images?.[0]?.imageUrl
                      )}
                      alt={selectedProduct.name}
                      className="w-full h-full object-cover"
                    />
                  </div>
                  <div>
                    <label className="text-xs font-medium text-neutral-600">Product Name</label>
                    <input
                      type="text"
                      required
                      disabled={!canEdit}
                      value={editForm.name}
                      onChange={(e) => setEditForm({ ...editForm, name: e.target.value })}
                      className="mt-1 w-full h-9 px-3 rounded-xl border border-neutral-200 text-sm"
                    />
                  </div>
                  <div className="grid grid-cols-2 gap-2">
                    <div>
                      <label className="text-xs font-medium text-neutral-600">Price (₹)</label>
                      <input
                        type="number"
                        step="0.01"
                        required
                        disabled={!canEdit}
                        value={editForm.price}
                        onChange={(e) => setEditForm({ ...editForm, price: e.target.value })}
                        className="mt-1 w-full h-9 px-3 rounded-xl border border-neutral-200 text-sm"
                      />
                    </div>
                    <div>
                      <label className="text-xs font-medium text-neutral-600">Brand</label>
                      <input
                        type="text"
                        disabled={!canEdit}
                        value={editForm.brand}
                        onChange={(e) => setEditForm({ ...editForm, brand: e.target.value })}
                        className="mt-1 w-full h-9 px-3 rounded-xl border border-neutral-200 text-sm"
                      />
                    </div>
                  </div>
                  <div>
                    <label className="text-xs font-medium text-neutral-600">Category</label>
                    <select
                      disabled={!canEdit}
                      value={editForm.categoryId}
                      onChange={(e) => setEditForm({ ...editForm, categoryId: e.target.value })}
                      className="mt-1 w-full h-9 px-3 rounded-xl border border-neutral-200 text-sm"
                    >
                      {categories.map((c) => (
                        <option key={c.id} value={c.id}>{c.name}</option>
                      ))}
                    </select>
                  </div>
                  <div>
                    <label className="text-xs font-medium text-neutral-600">Description</label>
                    <textarea
                      rows={3}
                      disabled={!canEdit}
                      value={editForm.description}
                      onChange={(e) => setEditForm({ ...editForm, description: e.target.value })}
                      className="mt-1 w-full p-3 rounded-xl border border-neutral-200 text-xs"
                    />
                  </div>
                  <label className="flex items-center gap-2 text-xs text-neutral-700">
                    <input
                      type="checkbox"
                      disabled={!canEdit}
                      checked={editForm.featured}
                      onChange={(e) => setEditForm({ ...editForm, featured: e.target.checked })}
                    />
                    Featured on Storefront Home
                  </label>

                  {canEdit && (
                    <div className="pt-2 flex flex-wrap gap-2">
                      <button
                        type="submit"
                        disabled={savingEdit}
                        className="flex-1 h-10 rounded-full bg-neutral-900 text-white text-xs font-semibold hover:bg-[#8B6B4D]"
                      >
                        {savingEdit ? 'Saving...' : 'Update Product'}
                      </button>
                      <button
                        type="button"
                        onClick={() =>
                          handleStatusChange(selectedProduct.status === 'ACTIVE' ? 'INACTIVE' : 'ACTIVE')
                        }
                        className="px-4 h-10 rounded-full border border-neutral-200 text-xs font-medium text-neutral-700 hover:bg-neutral-50"
                      >
                        {selectedProduct.status === 'ACTIVE' ? 'Deactivate' : 'Activate'}
                      </button>
                    </div>
                  )}
                </form>
              )}

              {drawerTab === 'variants' && (
                <div className="space-y-3">
                  <div className="max-h-56 overflow-y-auto space-y-2">
                    {(selectedProduct.variants || []).map((v) => (
                      <div key={v.id} className="rounded-xl border border-neutral-200 p-2.5 text-xs flex items-center justify-between">
                        <div>
                          <p className="font-semibold text-neutral-900">{v.sku}</p>
                          <p className="text-neutral-500">Size {v.size} · {v.color} · {formatCurrency(v.effectivePrice)}</p>
                        </div>
                        <span className="font-bold text-neutral-800">{v.stockQuantity} qty</span>
                      </div>
                    ))}
                  </div>
                  {isAdmin && (
                    <form onSubmit={handleAddVariant} className="pt-2 border-t border-neutral-200 space-y-2">
                      <p className="text-xs font-semibold text-neutral-900">Add Variant</p>
                      <input
                        type="text"
                        required
                        placeholder="SKU (e.g. SC-PRO-10-BLK)"
                        value={newVariant.sku}
                        onChange={(e) => setNewVariant({ ...newVariant, sku: e.target.value })}
                        className="w-full h-9 px-3 rounded-xl border border-neutral-200 text-xs"
                      />
                      <div className="grid grid-cols-3 gap-2">
                        <input
                          type="text"
                          required
                          placeholder="Size"
                          value={newVariant.size}
                          onChange={(e) => setNewVariant({ ...newVariant, size: e.target.value })}
                          className="h-9 px-2.5 rounded-xl border border-neutral-200 text-xs"
                        />
                        <input
                          type="text"
                          required
                          placeholder="Color"
                          value={newVariant.color}
                          onChange={(e) => setNewVariant({ ...newVariant, color: e.target.value })}
                          className="h-9 px-2.5 rounded-xl border border-neutral-200 text-xs"
                        />
                        <input
                          type="number"
                          min={0}
                          placeholder="Stock"
                          value={newVariant.stockQuantity}
                          onChange={(e) => setNewVariant({ ...newVariant, stockQuantity: e.target.value })}
                          className="h-9 px-2.5 rounded-xl border border-neutral-200 text-xs"
                        />
                      </div>
                      <button
                        type="submit"
                        className="w-full h-9 rounded-full bg-neutral-900 text-white text-xs font-semibold hover:bg-[#8B6B4D]"
                      >
                        Add Variant
                      </button>
                    </form>
                  )}
                </div>
              )}

              {drawerTab === 'images' && (
                <div className="space-y-3">
                  <div className="grid grid-cols-2 gap-2 max-h-56 overflow-y-auto">
                    {(selectedProduct.images || []).map((img) => (
                      <div key={img.id} className="relative rounded-xl border border-neutral-200 overflow-hidden group">
                        <img
                          src={resolveImageUrl(img.imageUrl)}
                          alt={img.altText || selectedProduct.name}
                          className="w-full h-24 object-cover"
                        />
                        {isAdmin && (
                          <div className="absolute inset-x-1 bottom-1 flex justify-between gap-1">
                            <button
                              type="button"
                              onClick={() => handleSetPrimary(img.id)}
                              className={`px-2 py-0.5 rounded-full text-[10px] font-medium flex items-center gap-1 ${
                                img.primaryImage ? 'bg-neutral-900 text-white' : 'bg-white/90 text-neutral-800'
                              }`}
                            >
                              <Star className="h-2.5 w-2.5" />
                              {img.primaryImage ? 'Primary' : 'Make Primary'}
                            </button>
                            <button
                              type="button"
                              onClick={() => handleDeleteImage(img.id)}
                              className="p-1 rounded-full bg-red-600 text-white"
                              aria-label="Delete image"
                            >
                              <Trash2 className="h-3 w-3" />
                            </button>
                          </div>
                        )}
                      </div>
                    ))}
                  </div>

                  {isAdmin && (
                    <div className="pt-2 border-t border-neutral-200 space-y-2">
                      <form onSubmit={handleAddImageUrl} className="flex gap-2">
                        <input
                          type="url"
                          placeholder="Paste image URL..."
                          value={newImageUrl}
                          onChange={(e) => setNewImageUrl(e.target.value)}
                          className="flex-1 h-9 px-3 rounded-xl border border-neutral-200 text-xs"
                        />
                        <button
                          type="submit"
                          className="px-3 h-9 rounded-xl bg-neutral-900 text-white text-xs font-medium"
                        >
                          Add
                        </button>
                      </form>
                      <label className="w-full h-9 rounded-full border border-dashed border-neutral-300 flex items-center justify-center gap-2 text-xs font-medium text-neutral-700 cursor-pointer hover:bg-neutral-50">
                        <Upload className="h-3.5 w-3.5" />
                        Upload Local Image (PNG/JPG/WEBP)
                        <input type="file" accept="image/*" onChange={handleFileUpload} className="hidden" />
                      </label>
                    </div>
                  )}
                </div>
              )}
            </div>
          )}
        </div>
      )}

      {/* Add New Product Modal */}
      {showCreateModal && (
        <div className="fixed inset-0 z-50 flex items-center justify-center bg-black/40 p-4">
          <div className="w-full max-w-lg bg-white rounded-3xl p-6 shadow-xl max-h-[90vh] overflow-y-auto">
            <div className="flex items-center justify-between mb-4">
              <h2 className="text-lg font-bold text-neutral-900">Add New Shoe Product</h2>
              <button type="button" onClick={() => setShowCreateModal(false)} className="p-1 rounded-lg hover:bg-neutral-100">
                <X className="h-5 w-5" />
              </button>
            </div>
            <form onSubmit={handleCreateProduct} className="space-y-3">
              <div className="grid grid-cols-2 gap-3">
                <div>
                  <label className="text-xs font-medium text-neutral-700">Product Name *</label>
                  <input
                    type="text"
                    required
                    value={createForm.name}
                    onChange={(e) => setCreateForm({ ...createForm, name: e.target.value })}
                    className="mt-1 w-full h-10 px-3 rounded-xl border border-neutral-200 text-sm"
                  />
                </div>
                <div>
                  <label className="text-xs font-medium text-neutral-700">Slug (auto if blank)</label>
                  <input
                    type="text"
                    value={createForm.slug}
                    onChange={(e) => setCreateForm({ ...createForm, slug: e.target.value })}
                    placeholder="solecraft-runner-1"
                    className="mt-1 w-full h-10 px-3 rounded-xl border border-neutral-200 text-sm"
                  />
                </div>
              </div>
              <div className="grid grid-cols-3 gap-3">
                <div>
                  <label className="text-xs font-medium text-neutral-700">Price (₹) *</label>
                  <input
                    type="number"
                    step="0.01"
                    required
                    value={createForm.price}
                    onChange={(e) => setCreateForm({ ...createForm, price: e.target.value })}
                    className="mt-1 w-full h-10 px-3 rounded-xl border border-neutral-200 text-sm"
                  />
                </div>
                <div>
                  <label className="text-xs font-medium text-neutral-700">Brand</label>
                  <input
                    type="text"
                    value={createForm.brand}
                    onChange={(e) => setCreateForm({ ...createForm, brand: e.target.value })}
                    className="mt-1 w-full h-10 px-3 rounded-xl border border-neutral-200 text-sm"
                  />
                </div>
                <div>
                  <label className="text-xs font-medium text-neutral-700">Category *</label>
                  <select
                    required
                    value={createForm.categoryId}
                    onChange={(e) => setCreateForm({ ...createForm, categoryId: e.target.value })}
                    className="mt-1 w-full h-10 px-3 rounded-xl border border-neutral-200 text-sm"
                  >
                    {categories.map((c) => (
                      <option key={c.id} value={c.id}>{c.name}</option>
                    ))}
                  </select>
                </div>
              </div>
              <div>
                <label className="text-xs font-medium text-neutral-700">Description</label>
                <textarea
                  rows={2}
                  value={createForm.description}
                  onChange={(e) => setCreateForm({ ...createForm, description: e.target.value })}
                  className="mt-1 w-full p-3 rounded-xl border border-neutral-200 text-sm"
                />
              </div>
              <div className="pt-2 border-t border-neutral-200">
                <p className="text-xs font-semibold text-neutral-900 mb-2">Initial Variant</p>
                <div className="grid grid-cols-4 gap-2">
                  <input
                    type="text"
                    required
                    placeholder="SKU *"
                    value={createForm.sku}
                    onChange={(e) => setCreateForm({ ...createForm, sku: e.target.value })}
                    className="h-9 px-2.5 rounded-xl border border-neutral-200 text-xs"
                  />
                  <input
                    type="text"
                    required
                    placeholder="Size *"
                    value={createForm.size}
                    onChange={(e) => setCreateForm({ ...createForm, size: e.target.value })}
                    className="h-9 px-2.5 rounded-xl border border-neutral-200 text-xs"
                  />
                  <input
                    type="text"
                    required
                    placeholder="Color *"
                    value={createForm.color}
                    onChange={(e) => setCreateForm({ ...createForm, color: e.target.value })}
                    className="h-9 px-2.5 rounded-xl border border-neutral-200 text-xs"
                  />
                  <input
                    type="number"
                    min={0}
                    placeholder="Stock"
                    value={createForm.stockQuantity}
                    onChange={(e) => setCreateForm({ ...createForm, stockQuantity: e.target.value })}
                    className="h-9 px-2.5 rounded-xl border border-neutral-200 text-xs"
                  />
                </div>
              </div>
              <div>
                <label className="text-xs font-medium text-neutral-700">Primary Image URL (optional)</label>
                <input
                  type="url"
                  value={createForm.imageUrl}
                  onChange={(e) => setCreateForm({ ...createForm, imageUrl: e.target.value })}
                  placeholder="https://..."
                  className="mt-1 w-full h-10 px-3 rounded-xl border border-neutral-200 text-sm"
                />
              </div>
              <label className="flex items-center gap-2 text-xs text-neutral-700">
                <input
                  type="checkbox"
                  checked={createForm.featured}
                  onChange={(e) => setCreateForm({ ...createForm, featured: e.target.checked })}
                />
                Mark as Featured
              </label>
              <div className="pt-3 flex justify-end gap-2">
                <button
                  type="button"
                  onClick={() => setShowCreateModal(false)}
                  className="px-4 h-10 rounded-full border border-neutral-200 text-xs font-medium"
                >
                  Cancel
                </button>
                <button
                  type="submit"
                  className="px-6 h-10 rounded-full bg-neutral-900 text-white text-xs font-semibold hover:bg-[#8B6B4D]"
                >
                  Create Product
                </button>
              </div>
            </form>
          </div>
        </div>
      )}
    </div>
  );
}
