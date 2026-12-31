export default function EmptyState({ title, description, action }) {
  return (
    <div className="text-center py-12 px-4">
      <p className="text-lg font-semibold text-slate-800">{title}</p>
      {description && <p className="mt-2 text-sm text-slate-600 max-w-md mx-auto">{description}</p>}
      {action && <div className="mt-5">{action}</div>}
    </div>
  );
}
