import { Link } from 'react-router-dom';
import { Ban } from 'lucide-react';

export default function ForbiddenPage() {
  return (
    <div className="min-h-[70vh] flex flex-col items-center justify-center px-4 text-center">
      <div className="h-14 w-14 rounded-full bg-red-50 text-red-600 flex items-center justify-center mb-4">
        <Ban className="h-7 w-7" />
      </div>
      <h1 className="text-2xl font-bold text-neutral-900">403 — Access Denied</h1>
      <p className="mt-2 text-sm text-neutral-600 max-w-md">
        Your account role does not have permission to view this section.
      </p>
      <Link
        to="/"
        className="mt-6 px-6 py-2.5 rounded-full bg-neutral-900 text-white text-sm font-medium hover:bg-[#8B6B4D]"
      >
        Return Home
      </Link>
    </div>
  );
}
