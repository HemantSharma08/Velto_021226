import { useState } from 'react';
import { Link, useLocation, useNavigate } from 'react-router-dom';
import { useDispatch } from 'react-redux';
import { Lock, Mail } from 'lucide-react';
import { loginUser } from '../../store/authSlice';
import { useAuth } from '../../hooks/useAuth';
import { useToast } from '../../hooks/useToast';

export default function LoginPage() {
  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const [formError, setFormError] = useState('');

  const dispatch = useDispatch();
  const navigate = useNavigate();
  const location = useLocation();
  const toast = useToast();
  const { loading } = useAuth();

  const handleSubmit = async (e) => {
    e.preventDefault();
    setFormError('');
    if (!email.trim() || !password) {
      setFormError('Please enter both email and password.');
      return;
    }

    const result = await dispatch(loginUser({ email: email.trim(), password }));
    if (loginUser.fulfilled.match(result)) {
      const roles = result.payload.user.roles || [];
      toast.success(`Welcome back, ${result.payload.user.name}`);
      const from = location.state?.from?.pathname;
      if (from && from !== '/login') {
        navigate(from, { replace: true });
      } else if (roles.includes('ADMIN')) {
        navigate('/admin', { replace: true });
      } else if (
        roles.includes('MANAGER') ||
        roles.includes('INVENTORY_MANAGER') ||
        roles.includes('ORDER_MANAGER')
      ) {
        navigate('/manager', { replace: true });
      } else {
        navigate('/', { replace: true });
      }
    } else {
      setFormError(result.payload || 'Invalid email or password.');
    }
  };

  return (
    <div className="min-h-[78vh] flex items-center justify-center px-4 py-12">
      <div className="w-full max-w-md bg-white rounded-3xl border border-neutral-200 p-8 shadow-sm">
        <div className="text-center mb-6">
          <span className="inline-flex h-10 w-10 rounded-full bg-neutral-900 text-white font-serif text-lg items-center justify-center">
            S
          </span>
          <h1 className="mt-3 text-2xl font-bold text-neutral-900">Sign in to SOLECRAFT</h1>
          <p className="mt-1 text-sm text-neutral-500">Access your orders, wishlist, or management portal</p>
        </div>

        {formError && (
          <div className="mb-4 rounded-xl bg-red-50 border border-red-200 px-4 py-3 text-xs text-red-700">
            {formError}
          </div>
        )}

        <form onSubmit={handleSubmit} className="space-y-4">
          <div>
            <label className="block text-xs font-medium text-neutral-700 mb-1.5">Email Address</label>
            <div className="relative">
              <Mail className="h-4 w-4 text-neutral-400 absolute left-3.5 top-1/2 -translate-y-1/2" />
              <input
                type="email"
                required
                value={email}
                onChange={(e) => setEmail(e.target.value)}
                placeholder="you@example.com"
                className="w-full h-11 pl-10 pr-4 rounded-xl border border-neutral-200 focus:border-neutral-900 outline-none text-sm"
              />
            </div>
          </div>

          <div>
            <div className="flex items-center justify-between mb-1.5">
              <label className="text-xs font-medium text-neutral-700">Password</label>
              <Link to="/forgot-password" className="text-xs font-medium text-[#8B6B4D] hover:underline">
                Forgot password?
              </Link>
            </div>
            <div className="relative">
              <Lock className="h-4 w-4 text-neutral-400 absolute left-3.5 top-1/2 -translate-y-1/2" />
              <input
                type="password"
                required
                value={password}
                onChange={(e) => setPassword(e.target.value)}
                placeholder="••••••••"
                className="w-full h-11 pl-10 pr-4 rounded-xl border border-neutral-200 focus:border-neutral-900 outline-none text-sm"
              />
            </div>
          </div>

          <button
            type="submit"
            disabled={loading}
            className="w-full h-11 rounded-full bg-neutral-900 text-white text-sm font-semibold hover:bg-[#8B6B4D] transition disabled:opacity-50"
          >
            {loading ? 'Signing in...' : 'Sign In'}
          </button>
        </form>

        <p className="mt-6 text-center text-xs text-neutral-600">
          New to SOLECRAFT?{' '}
          <Link to="/register" className="font-semibold text-neutral-900 hover:underline">
            Create an account
          </Link>
        </p>
      </div>
    </div>
  );
}
