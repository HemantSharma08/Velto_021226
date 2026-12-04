import { useState } from 'react';
import { Link } from 'react-router-dom';
import { authService } from '../../services/authService';
import { extractApiError } from '../../utils/formatters';

export default function ForgotPasswordPage() {
  const [email, setEmail] = useState('');
  const [statusMsg, setStatusMsg] = useState('');
  const [error, setError] = useState('');
  const [loading, setLoading] = useState(false);

  const handleSubmit = async (e) => {
    e.preventDefault();
    setLoading(true);
    setError('');
    setStatusMsg('');
    try {
      const res = await authService.forgotPassword(email.trim());
      setStatusMsg(res.message || 'Reset instructions generated.');
    } catch (err) {
      setError(extractApiError(err));
    } finally {
      setLoading(false);
    }
  };

  return (
    <div className="min-h-[75vh] flex items-center justify-center px-4 py-12">
      <div className="w-full max-w-md bg-white rounded-3xl border border-neutral-200 p-8 shadow-sm">
        <h1 className="text-2xl font-bold text-neutral-900">Forgot password</h1>
        <p className="mt-1 text-sm text-neutral-500">
          Enter your email to generate a 15-minute password reset token.
        </p>

        {error && <div className="mt-4 rounded-xl bg-red-50 border border-red-200 p-3 text-xs text-red-700">{error}</div>}
        {statusMsg && (
          <div className="mt-4 rounded-xl bg-emerald-50 border border-emerald-200 p-3 text-xs text-emerald-800">
            {statusMsg}{' '}
            <Link to="/reset-password" className="font-semibold underline ml-1">
              Proceed to Reset Password →
            </Link>
          </div>
        )}

        <form onSubmit={handleSubmit} className="mt-5 space-y-4">
          <div>
            <label className="block text-xs font-medium text-neutral-700 mb-1">Email</label>
            <input
              type="email"
              required
              value={email}
              onChange={(e) => setEmail(e.target.value)}
              placeholder="you@example.com"
              className="w-full h-11 px-4 rounded-xl border border-neutral-200 focus:border-neutral-900 outline-none text-sm"
            />
          </div>
          <button
            type="submit"
            disabled={loading}
            className="w-full h-11 rounded-full bg-neutral-900 text-white text-sm font-semibold hover:bg-[#8B6B4D] transition disabled:opacity-50"
          >
            {loading ? 'Sending...' : 'Request Reset Token'}
          </button>
        </form>

        <div className="mt-5 flex justify-between text-xs text-neutral-600">
          <Link to="/login" className="hover:underline">Back to Login</Link>
          <Link to="/reset-password" className="hover:underline font-medium text-neutral-900">Have a token?</Link>
        </div>
      </div>
    </div>
  );
}
