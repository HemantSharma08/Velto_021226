import { useEffect, useState } from 'react';
import { Plus, Search, Shield, X } from 'lucide-react';
import { adminService } from '../../services/adminService';
import { useToast } from '../../hooks/useToast';
import LoadingSpinner from '../../components/common/LoadingSpinner';
import ErrorAlert from '../../components/common/ErrorAlert';
import Pagination from '../../components/common/Pagination';
import StatusBadge from '../../components/common/StatusBadge';
import { extractApiError, formatDate } from '../../utils/formatters';

const ALL_ROLES = ['ADMIN', 'MANAGER', 'INVENTORY_MANAGER', 'ORDER_MANAGER', 'CUSTOMER'];

export default function AdminUsersPage() {
  const [usersPage, setUsersPage] = useState(null);
  const [keyword, setKeyword] = useState('');
  const [roleFilter, setRoleFilter] = useState('');
  const [page, setPage] = useState(0);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const toast = useToast();

  const [showCreate, setShowCreate] = useState(false);
  const [staffForm, setStaffForm] = useState({
    name: '',
    email: '',
    password: '',
    phone: '',
    roles: ['MANAGER'],
  });
  const [editingRolesUser, setEditingRolesUser] = useState(null);
  const [selectedRoles, setSelectedRoles] = useState([]);

  const load = async () => {
    setLoading(true);
    setError('');
    try {
      setUsersPage(
        await adminService.getUsers({
          page,
          size: 12,
          keyword: keyword.trim() || undefined,
          role: roleFilter || undefined,
        })
      );
    } catch (err) {
      setError(extractApiError(err));
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    load();
  }, [page, roleFilter]);

  const handleCreateStaff = async (e) => {
    e.preventDefault();
    try {
      await adminService.createStaffUser(staffForm);
      toast.success('Staff user created');
      setShowCreate(false);
      setStaffForm({ name: '', email: '', password: '', phone: '', roles: ['MANAGER'] });
      load();
    } catch (err) {
      toast.error(extractApiError(err));
    }
  };

  const handleSaveRoles = async () => {
    if (!editingRolesUser) return;
    try {
      await adminService.updateUserRoles(editingRolesUser.id, selectedRoles);
      toast.success('Roles updated');
      setEditingRolesUser(null);
      load();
    } catch (err) {
      toast.error(extractApiError(err));
    }
  };

  const handleToggleStatus = async (user) => {
    const next = user.status === 'ACTIVE' ? 'SUSPENDED' : 'ACTIVE';
    try {
      await adminService.updateUserStatus(user.id, next);
      toast.success(`User status set to ${next}`);
      load();
    } catch (err) {
      toast.error(extractApiError(err));
    }
  };

  const users = usersPage?.content || [];

  return (
    <div className="space-y-5">
      <div className="flex flex-wrap items-center justify-between gap-4">
        <div>
          <h1 className="text-2xl font-bold text-neutral-900">Users & Role Management</h1>
          <p className="text-sm text-neutral-500">Manage customers, store managers, inventory & order staff</p>
        </div>
        <div className="flex flex-wrap items-center gap-2">
          <form
            onSubmit={(e) => {
              e.preventDefault();
              setPage(0);
              load();
            }}
            className="relative"
          >
            <Search className="h-4 w-4 text-neutral-400 absolute left-3 top-1/2 -translate-y-1/2" />
            <input
              type="search"
              value={keyword}
              onChange={(e) => setKeyword(e.target.value)}
              placeholder="Search name or email..."
              className="h-10 pl-9 pr-4 rounded-full bg-white border border-neutral-200 text-sm outline-none"
            />
          </form>
          <select
            value={roleFilter}
            onChange={(e) => {
              setRoleFilter(e.target.value);
              setPage(0);
            }}
            className="h-10 px-4 rounded-full bg-white border border-neutral-200 text-xs font-medium"
          >
            <option value="">All Roles</option>
            {ALL_ROLES.map((r) => (
              <option key={r} value={r}>{r}</option>
            ))}
          </select>
          <button
            type="button"
            onClick={() => setShowCreate(true)}
            className="h-10 px-4 rounded-full bg-neutral-900 text-white text-xs font-semibold inline-flex items-center gap-1.5 hover:bg-[#8B6B4D]"
          >
            <Plus className="h-4 w-4" />
            Add Staff User
          </button>
        </div>
      </div>

      {error && <ErrorAlert message={error} onRetry={load} />}

      <div className="bg-white rounded-2xl border border-neutral-200 p-5">
        {loading ? (
          <LoadingSpinner />
        ) : (
          <>
            <div className="overflow-x-auto">
              <table className="w-full text-left text-sm">
                <thead>
                  <tr className="border-b border-neutral-200 text-xs text-neutral-500">
                    <th className="py-2.5 pr-4 font-medium">User</th>
                    <th className="py-2.5 pr-4 font-medium">Phone</th>
                    <th className="py-2.5 pr-4 font-medium">Roles</th>
                    <th className="py-2.5 pr-4 font-medium">Status</th>
                    <th className="py-2.5 pr-4 font-medium">Joined</th>
                    <th className="py-2.5 font-medium text-right">Actions</th>
                  </tr>
                </thead>
                <tbody className="divide-y divide-neutral-100">
                  {users.map((u) => (
                    <tr key={u.id}>
                      <td className="py-3 pr-4">
                        <p className="font-semibold text-neutral-900">{u.name}</p>
                        <p className="text-xs text-neutral-500">{u.email}</p>
                      </td>
                      <td className="py-3 pr-4 text-xs text-neutral-600">{u.phone || '—'}</td>
                      <td className="py-3 pr-4">
                        <div className="flex flex-wrap gap-1">
                          {(u.roles || []).map((r) => (
                            <span key={r} className="px-2 py-0.5 rounded-full bg-neutral-100 text-[10px] font-semibold text-neutral-800">
                              {r}
                            </span>
                          ))}
                        </div>
                      </td>
                      <td className="py-3 pr-4"><StatusBadge status={u.status} /></td>
                      <td className="py-3 pr-4 text-xs text-neutral-500">{formatDate(u.createdAt)}</td>
                      <td className="py-3 text-right space-x-2 whitespace-nowrap">
                        <button
                          type="button"
                          onClick={() => {
                            setEditingRolesUser(u);
                            setSelectedRoles(u.roles || []);
                          }}
                          className="px-3 py-1 rounded-full border border-neutral-200 text-xs font-medium inline-flex items-center gap-1 hover:bg-neutral-50"
                        >
                          <Shield className="h-3 w-3" />
                          Roles
                        </button>
                        <button
                          type="button"
                          onClick={() => handleToggleStatus(u)}
                          className="px-3 py-1 rounded-full border border-neutral-200 text-xs font-medium hover:bg-neutral-50"
                        >
                          {u.status === 'ACTIVE' ? 'Suspend' : 'Activate'}
                        </button>
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
            {usersPage && (
              <Pagination
                page={usersPage.page}
                totalPages={usersPage.totalPages}
                totalElements={usersPage.totalElements}
                size={usersPage.size}
                onPageChange={setPage}
              />
            )}
          </>
        )}
      </div>

      {/* Create Staff Modal */}
      {showCreate && (
        <div className="fixed inset-0 z-50 flex items-center justify-center bg-black/40 p-4">
          <div className="w-full max-w-md bg-white rounded-2xl p-6 shadow-xl">
            <div className="flex justify-between items-center mb-4">
              <h3 className="text-base font-bold">Create Staff / Admin User</h3>
              <button type="button" onClick={() => setShowCreate(false)}><X className="h-4 w-4" /></button>
            </div>
            <form onSubmit={handleCreateStaff} className="space-y-3">
              <input
                type="text"
                required
                placeholder="Full Name"
                value={staffForm.name}
                onChange={(e) => setStaffForm({ ...staffForm, name: e.target.value })}
                className="w-full h-10 px-3 rounded-xl border border-neutral-200 text-sm"
              />
              <input
                type="email"
                required
                placeholder="Email Address"
                value={staffForm.email}
                onChange={(e) => setStaffForm({ ...staffForm, email: e.target.value })}
                className="w-full h-10 px-3 rounded-xl border border-neutral-200 text-sm"
              />
              <input
                type="password"
                required
                minLength={8}
                placeholder="Password (min 8 chars)"
                value={staffForm.password}
                onChange={(e) => setStaffForm({ ...staffForm, password: e.target.value })}
                className="w-full h-10 px-3 rounded-xl border border-neutral-200 text-sm"
              />
              <div>
                <p className="text-xs font-medium text-neutral-700 mb-1.5">Assign Roles</p>
                <div className="flex flex-wrap gap-2">
                  {ALL_ROLES.map((r) => {
                    const checked = staffForm.roles.includes(r);
                    return (
                      <label key={r} className="inline-flex items-center gap-1.5 text-xs bg-neutral-100 px-2.5 py-1 rounded-full cursor-pointer">
                        <input
                          type="checkbox"
                          checked={checked}
                          onChange={() =>
                            setStaffForm((prev) => ({
                              ...prev,
                              roles: checked ? prev.roles.filter((x) => x !== r) : [...prev.roles, r],
                            }))
                          }
                        />
                        {r}
                      </label>
                    );
                  })}
                </div>
              </div>
              <button type="submit" className="w-full h-10 rounded-full bg-neutral-900 text-white text-xs font-semibold">
                Create User
              </button>
            </form>
          </div>
        </div>
      )}

      {/* Edit Roles Modal */}
      {editingRolesUser && (
        <div className="fixed inset-0 z-50 flex items-center justify-center bg-black/40 p-4">
          <div className="w-full max-w-sm bg-white rounded-2xl p-6 shadow-xl space-y-4">
            <h3 className="text-base font-bold">Edit Roles · {editingRolesUser.name}</h3>
            <div className="space-y-2">
              {ALL_ROLES.map((r) => {
                const checked = selectedRoles.includes(r);
                return (
                  <label key={r} className="flex items-center gap-2 text-sm">
                    <input
                      type="checkbox"
                      checked={checked}
                      onChange={() =>
                        setSelectedRoles((prev) =>
                          checked ? prev.filter((x) => x !== r) : [...prev, r]
                        )
                      }
                    />
                    {r}
                  </label>
                );
              })}
            </div>
            <div className="flex justify-end gap-2">
              <button type="button" onClick={() => setEditingRolesUser(null)} className="px-4 h-9 rounded-full border text-xs">
                Cancel
              </button>
              <button type="button" onClick={handleSaveRoles} className="px-5 h-9 rounded-full bg-neutral-900 text-white text-xs font-semibold">
                Save Roles
              </button>
            </div>
          </div>
        </div>
      )}
    </div>
  );
}
