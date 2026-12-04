export default function DashboardCard({ title, value, subtitle, icon: Icon, dark = false, accent = 'bg-neutral-100 text-neutral-800' }) {
  return (
    <div
      className={`rounded-2xl border p-5 transition ${
        dark
          ? 'bg-neutral-900 text-white border-neutral-900 shadow-sm'
          : 'bg-white text-neutral-900 border-neutral-200/80 shadow-xs'
      }`}
    >
      <div className="flex items-start justify-between gap-3">
        <div>
          <p className={`text-xs font-medium uppercase tracking-wider ${dark ? 'text-neutral-300' : 'text-neutral-500'}`}>
            {title}
          </p>
          <p className="mt-2 text-2xl font-bold tracking-tight">{value}</p>
          {subtitle && (
            <p className={`mt-1 text-xs ${dark ? 'text-neutral-300' : 'text-neutral-500'}`}>{subtitle}</p>
          )}
        </div>
        {Icon && (
          <div className={`h-10 w-10 rounded-xl flex items-center justify-center shrink-0 ${dark ? 'bg-white/10 text-white' : accent}`}>
            <Icon className="h-5 w-5" />
          </div>
        )}
      </div>
    </div>
  );
}
