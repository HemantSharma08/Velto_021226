import { useEffect, useState } from 'react';
import { Pencil, Plus, Trash2 } from 'lucide-react';
import { adminService } from '../../services/adminService';
import { useToast } from '../../hooks/useToast';
import LoadingSpinner from '../../components/common/LoadingSpinner';
import ErrorAlert from '../../components/common/ErrorAlert';
import StatusBadge from '../../components/common/StatusBadge';
import ConfirmDialog from '../../components/common/ConfirmDialog';
import { extractApiError } from '../../utils/formatters';

export default function AdminCategoriesPage() {
  const [categories, setCategories] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [editing, setEditing] = useState(null);
  const [form, setForm] = useState({ name: '', description: '' });
  const [confirmDeactivate, setConfirmDeactivate] = useState(null);
  const toast = useToast();

  const load = async () => {
    setLoading(true);
    setError('');
    try {
      setCategories(await adminService.getCategories());
    } catch (err) {
      setError(extractApiError(err));
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    load();
  }, []);

  const handleSubmit = async (e) => {
    e.preventDefault();
    try {
      if (editing) {
        await adminService.updateCategory(editing.id, form);
        toast.success('Category updated');
      } else {
        await adminService.createCategory(form);
        toast.success('Category created');
      }
      setEditing(null);
      setForm({ name: '', description: '' });
      load();
    } catch (err) {
      toast.error(extractApiError(err));
    }
  };

  const handleDeactivate = async () => {
    if (!confirmDeactivate) return;
    try {
      await adminService.deactivateCategory(confirmDeactivate.id);
      toast.success('Category deactivated');
      setConfirmDeactivate(null);
      load();
    } catch (err) {
      toast.error(extractApiError(err));
    }
  };

  return (
    <div className="space-y-6">
      <div>
        <h1 className="text-2xl font-bold text-neutral-900">Category Management</h1>
        <p className="text-sm text-neutral-500">Organize footwear collections and storefront filters</p>
      </div>

      {error && <ErrorAlert message={error} onRetry={load} />}

      <div className="grid grid-cols-1 lg:grid-cols-3 gap-6 items-start">
        <form onSubmit={handleSubmit} className="bg-white rounded-2xl border border-neutral-200 p-5 space-y-4">
          <h2 className="text-base font-semibold text-neutral-900">
            {editing ? `Edit Category #${editing.id}` : 'Add New Category'}
          </h2>
          <div>
            <label className="text-xs font-medium text-neutral-700">Category Name *</label>
            <input
              type="text"
              required
              value={form.name}
              onChange={(e) => setForm({ ...form, name: e.target.value })}
              placeholder="Running Shoes"
              className="mt-1 w-full h-10 px-3 rounded-xl border border-neutral-200 text-sm"
            />
          </div>
          <div>
            <label className="text-xs font-medium text-neutral-700">Description</label>
            <textarea
              rows={3}
              value={form.description}
              onChange={(e) => setForm({ ...form, description: e.target.value })}
              placeholder="Performance road & trail footwear"
              className="mt-1 w-full p-3 rounded-xl border border-neutral-200 text-sm"
            />
          </div>
          <div className="flex gap-2">
            <button
              type="submit"
              className="flex-1 h-10 rounded-full bg-neutral-900 text-white text-xs font-semibold inline-flex items-center justify-center gap-1.5 hover:bg-[#8B6B4D]"
            >
              <Plus className="h-4 w-4" />
              {editing ? 'Update Category' : 'Create Category'}
            </button>
            {editing && (
              <button
                type="button"
                onClick={() => {
                  setEditing(null);
                  setForm({ name: '', description: '' });
                }}
                className="px-4 h-10 rounded-full border border-neutral-200 text-xs font-medium"
              >
                Cancel
              </button>
            )}
          </div>
        </form>

        <div className="lg:col-span-2 bg-white rounded-2xl border border-neutral-200 p-5">
          {loading ? (
            <LoadingSpinner />
          ) : (
            <div className="overflow-x-auto">
              <table className="w-full text-left text-sm">
                <thead>
                  <tr className="border-b border-neutral-200 text-xs text-neutral-500">
                    <th className="py-2.5 pr-4 font-medium">Name</th>
                    <th className="py-2.5 pr-4 font-medium">Description</th>
                    <th className="py-2.5 pr-4 font-medium">Status</th>
                    <th className="py-2.5 font-medium text-right">Actions</th>
                  </tr>
                </thead>
                <tbody className="divide-y divide-neutral-100">
                  {categories.map((cat) => (
                    <tr key={cat.id}>
                      <td className="py-3 pr-4 font-semibold text-neutral-900">{cat.name}</td>
                      <td className="py-3 pr-4 text-xs text-neutral-600">{cat.description || '—'}</td>
                      <td className="py-3 pr-4">
                        <StatusBadge status={cat.active ? 'ACTIVE' : 'INACTIVE'} />
                      </td>
                      <td className="py-3 text-right space-x-2">
                        <button
                          type="button"
                          onClick={() => {
                            setEditing(cat);
                            setForm({ name: cat.name, description: cat.description || '' });
                          }}
                          className="p-1.5 rounded-lg border border-neutral-200 hover:bg-neutral-50"
                          title="Edit"
                        >
                          <Pencil className="h-3.5 w-3.5" />
                        </button>
                        {cat.active && (
                          <button
                            type="button"
                            onClick={() => setConfirmDeactivate(cat)}
                            className="p-1.5 rounded-lg border border-red-200 text-red-600 hover:bg-red-50"
                            title="Deactivate"
                          >
                            <Trash2 className="h-3.5 w-3.5" />
                          </button>
                        )}
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          )}
        </div>
      </div>

      <ConfirmDialog
        open={Boolean(confirmDeactivate)}
        title="Deactivate Category"
        message={`Deactivate "${confirmDeactivate?.name}"? Products in this category will be hidden from the public storefront.`}
        confirmLabel="Deactivate"
        danger
        onConfirm={handleDeactivate}
        onCancel={() => setConfirmDeactivate(null)}
      />
    </div>
  );
}
