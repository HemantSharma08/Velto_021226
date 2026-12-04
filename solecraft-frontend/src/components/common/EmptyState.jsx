import { PackageOpen } from 'lucide-react';

export default function EmptyState({ title = 'Nothing here yet', description, action }) {
  return (
    <div className="flex flex-col items-center justify-center text-center py-16 px-6 rounded-2xl border border-dashed border-neutral-200 bg-white">
      <div className="h-12 w-12 rounded-full bg-neutral-100 flex items-center justify-center mb-3">
        <PackageOpen className="h-6 w-6 text-neutral-500" />
      </div>
      <h3 className="text-base font-semibold text-neutral-900">{title}</h3>
      {description && <p className="text-sm text-neutral-500 mt-1 max-w-md">{description}</p>}
      {action && <div className="mt-4">{action}</div>}
    </div>
  );
}
