import { Link } from 'react-router-dom';
import { ShieldAlert } from 'lucide-react';

export default function UnauthorizedPage() {
  return (
    <div className="min-h-[70vh] flex flex-col items-center justify-center px-4 text-center">
      <div className="h-14 w-14 rounded-full bg-amber-50 text-amber-600 flex items-center justify-center mb-4">
        <ShieldAlert className="h-7 w-7" />
      </div>
      <h1 className="text-2xl font-bold text-neutral-900">401 — Session Expired or Unauthorized</h1>
      <p className="mt-2 text-sm text-neutral-600 max-w-md">
        Please sign in with valid credentials to continue using SOLECRAFT.
      </p>
      <Link
        to="/login"
        className="mt-6 px-6 py-2.5 rounded-full bg-neutral-900 text-white text-sm font-medium hover:bg-[#8B6B4D]"
      >
        Go to Login
      </Link>
    </div>
  );
}
