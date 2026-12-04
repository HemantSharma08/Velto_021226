import { useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { authService } from '../../services/authService';
import { useToast } from '../../hooks/useToast';
import { extractApiError } from '../../utils/formatters';

export default function ResetPasswordPage() {
  const [token, setToken] = useState('');
  const [newPassword, setNewPassword] = useState('');
  const [error, setError] = useState('');
  const [loading, setLoading] = useState(false);
  const navigate = useNavigate();
  const toast = useToast();

  const handleSubmit = async (e) => {
    e.preventDefault();
    setLoading(true);
    setError('');
    try {
      await authService.resetPassword(token.trim(), newPassword);
      toast.success('Password reset successful! Please sign in.');
      navigate('/login');
    } catch (err) {
      setError(extractApiError(err));
    } finally {
      setLoading(false);
    }
  };

  return (
    <div className="min-h-[75vh] flex items-center justify-center px-4 py-12">
      <div className="w-full max-w-md bg-white rounded-3xl border border-neutral-200 p-8 shadow-sm">
        <h1 className="text-2xl font-bold text-neutral-900">Reset password</h1>
        <p className="mt-1 text-sm text-neutral-500">Paste your reset token and choose a new password.</p>

        {error && <div className="mt-4 rounded-xl bg-red-50 border border-red-200 p-3 text-xs text-red-700">{error}</div>}

        <form onSubmit={handleSubmit} className="mt-5 space-y-4">
          <div>
            <label className="block text-xs font-medium text-neutral-700 mb-1">Reset Token</label>
            <input
              type="text"
              required
              value={token}
              onChange={(e) => setToken(e.target.value)}
              placeholder="Paste token from server log / email"
              className="w-full h-11 px-4 rounded-xl border border-neutral-200 focus:border-neutral-900 outline-none text-sm"
            />
          </div>
          <div>
            <label className="block text-xs font-medium text-neutral-700 mb-1">New Password</label>
            <input
              type="password"
              required
              minLength={8}
              value={newPassword}
              onChange={(e) => setNewPassword(e.target.value)}
              placeholder="Minimum 8 characters"
              className="w-full h-11 px-4 rounded-xl border border-neutral-200 focus:border-neutral-900 outline-none text-sm"
            />
          </div>
          <button
            type="submit"
            disabled={loading}
            className="w-full h-11 rounded-full bg-neutral-900 text-white text-sm font-semibold hover:bg-[#8B6B4D] transition disabled:opacity-50"
          >
            {loading ? 'Updating...' : 'Reset Password'}
          </button>
        </form>

        <p className="mt-5 text-center text-xs text-neutral-600">
          <Link to="/login" className="hover:underline">Back to Login</Link>
        </p>
      </div>
    </div>
  );
}
